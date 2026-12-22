package com.zaneschepke.wireguardautotunnel.client.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.zaneschepke.wireguardautotunnel.client.data.converter.AppKeyringConverter
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class ThemeMigrationTest {

    private data class Migrated(
        val theme: String,
        val darkBackground: String,
        val useSystemColors: Boolean,
        val seedColor: Int?,
    )

    private val schemas = File("schemas/${AppDatabase::class.qualifiedName}")

    /** Creates a version 9 database from its exported schema */
    private fun createVersion9(file: File, theme: String, useSystemColors: Boolean, seed: Int?) {
        val database =
            Json.parseToJsonElement(File(schemas, "9.json").readText())
                .jsonObject
                .getValue("database")
                .jsonObject
        val connection = BundledSQLiteDriver().open(file.absolutePath)
        try {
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
            connection.execSQL(
                "INSERT INTO display_settings (theme, use_system_colors, custom_seed_color, " +
                    "accent_style) VALUES ('$theme', ${if (useSystemColors) 1 else 0}, " +
                    "${seed ?: "NULL"}, 'VIBRANT')",
            )
            connection.execSQL("INSERT INTO tunnel_group (name) VALUES ('kept')")
            connection.execSQL("PRAGMA user_version = 9")
        } finally {
            connection.close()
        }
    }

    private fun migrate(theme: String, useSystemColors: Boolean = false, seed: Int? = null) =
        runBlocking {
            val dir = createTempDirectory("theme-migration").toFile()
            try {
                val file = File(dir, "test.db")
                createVersion9(file, theme, useSystemColors, seed)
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
                    assertEquals(
                        listOf("kept"),
                        db.tunnelGroupDao().getAllFlow().first().map { it.name },
                    )
                    val display = db.displaySettingsDao().get()!!
                    Migrated(
                        display.theme,
                        display.darkBackground,
                        display.useSystemColors,
                        display.customSeedColor,
                    )
                } finally {
                    db.close()
                }
            } finally {
                dir.deleteRecursively()
            }
        }

    @Test
    fun `each old theme keeps its look`() {
        val expected =
            mapOf(
                "DEFAULT" to Migrated("DARK", "DEFAULT", false, null),
                "DARK" to Migrated("DARK", "DARKER", false, null),
                "AMOLED" to Migrated("DARK", "BLACK", false, null),
                "LIGHT" to Migrated("LIGHT", "DEFAULT", false, null),
                "SYSTEM" to Migrated("SYSTEM", "DARKER", false, null),
                "amoled" to Migrated("DARK", "BLACK", false, null),
                // Anything unknown falls back to the default
                "SOMETHING_ELSE" to Migrated("SYSTEM", "DEFAULT", false, null),
            )
        expected.forEach { (old, migrated) -> assertEquals(migrated, migrate(old), "theme $old") }
    }

    @Test
    fun `picked colors and system colors are kept`() {
        val purple = 0xFFB57EDC.toInt()
        assertEquals(Migrated("DARK", "BLACK", false, purple), migrate("AMOLED", seed = purple))
        assertEquals(
            Migrated("DARK", "DARKER", true, null),
            migrate("DARK", useSystemColors = true),
        )
    }
}
