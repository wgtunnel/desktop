package com.zaneschepke.wireguardautotunnel.client.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.zaneschepke.wireguardautotunnel.client.data.converter.AppKeyringConverter
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class AppRulesMigrationTest {

    private val schemas = File("schemas/${AppDatabase::class.qualifiedName}")

    private fun createVersion10(file: File) {
        val database =
            Json.parseToJsonElement(File(schemas, "10.json").readText())
                .jsonObject
                .getValue("database")
                .jsonObject
        val connection = BundledSQLiteDriver().open(file.absolutePath)
        connection.use { connection ->
            database.getValue("entities").jsonArray.forEach { entity ->
                val table = entity.jsonObject.getValue("tableName").jsonPrimitive.content
                val statements =
                    listOf(entity.jsonObject.getValue("createSql")) +
                        (entity.jsonObject["indices"]?.jsonArray?.map {
                            it.jsonObject.getValue("createSql")
                        } ?: emptyList())
                statements.forEach {
                    connection.execSQL(it.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                }
            }
            database.getValue("setupQueries").jsonArray.forEach {
                connection.execSQL(it.jsonPrimitive.content)
            }
            connection.execSQL("INSERT INTO general_settings (id, packet_ttl) VALUES (1, 64)")
            connection.execSQL(
                "INSERT INTO tunnel_config (id, name, quick_config) VALUES (1, 'kept', '')",
            )
            connection.execSQL("PRAGMA user_version = 10")
        }
    }

    @Test
    fun `tunnels and settings are kept with no app rules`() = runBlocking {
        val dir = createTempDirectory("app-rules-migration").toFile()
        try {
            val file = File(dir, "test.db")
            createVersion10(file)
            // No destructive fallback, so a broken migration fails instead of wiping data
            val db =
                Room.databaseBuilder<AppDatabase>(
                        name = file.absolutePath,
                        factory = { AppDatabaseConstructor.initialize() },
                    )
                    .setDriver(BundledSQLiteDriver())
                    .addColumnTypeConverter(AppKeyringConverter())
                    .build()
            try {
                val settings = db.generalSettingsDao().get()!!
                assertEquals(64, settings.packetTtl)
                assertEquals(false, settings.isGlobalSplitTunnelEnabled)
                assertEquals(emptyList(), settings.blockedApps)
            } finally {
                db.close()
            }
            // The tunnel's config is encrypted, so its row is read as stored
            val connection = BundledSQLiteDriver().open(file.absolutePath)
            connection.use { connection ->
                connection
                    .prepare("SELECT name, app_split_mode, app_split_apps FROM tunnel_config")
                    .use {
                        it.step()
                        assertEquals(
                            Triple("kept", 0L, "[]"),
                            Triple(it.getText(0), it.getLong(1), it.getText(2)),
                        )
                    }
            }
        } finally {
            dir.deleteRecursively()
        }
    }
}
