package com.zaneschepke.wireguardautotunnel.client.data.backup

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.zaneschepke.wireguardautotunnel.client.data.AppDatabase
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private const val CURRENT_SCHEMA = 11

class AppRulesRestoreTest {
    private val dir = createTempDirectory("apprules").toFile()

    @AfterTest fun cleanup() = dir.deleteRecursively().let {}

    private fun open(name: String): SQLiteConnection =
        BundledSQLiteDriver().open(File(dir, name).absolutePath)

    private fun SQLiteConnection.rows(sql: String): List<List<String>> =
        prepare(sql).use { statement ->
            buildList {
                while (statement.step()) {
                    add((0 until statement.getColumnCount()).map { statement.getText(it) })
                }
            }
        }

    @Test
    fun `app rules are cleared so every app uses the tunnel`() {
        open("current.db").use { db ->
            db.execSQL(
                "CREATE TABLE tunnel_config (id INTEGER PRIMARY KEY, name TEXT, " +
                    "app_split_mode INTEGER NOT NULL DEFAULT 0, " +
                    "app_split_apps TEXT NOT NULL DEFAULT '[]')",
            )
            db.execSQL(
                "CREATE TABLE general_settings (id INTEGER PRIMARY KEY, blocked_apps TEXT NOT NULL DEFAULT '')",
            )
            val apps = """[{"kind":"exe","value":"C:\\Program Files\\App\\app.exe"}]"""
            db.execSQL("INSERT INTO tunnel_config VALUES (1, 'include', 1, '$apps')")
            db.execSQL("INSERT INTO tunnel_config VALUES (2, 'exclude', 2, '$apps')")
            db.execSQL("INSERT INTO tunnel_config VALUES (3, 'off', 0, '[]')")
            db.execSQL("INSERT INTO general_settings VALUES (1, '$apps')")

            db.clearAppRules()

            assertEquals(
                listOf(
                    listOf("include", "0", "[]"),
                    listOf("exclude", "0", "[]"),
                    listOf("off", "0", "[]"),
                ),
                db.rows(
                    "SELECT name, app_split_mode, app_split_apps FROM tunnel_config ORDER BY id",
                ),
            )
            assertEquals(listOf(listOf("")), db.rows("SELECT blocked_apps FROM general_settings"))
        }
    }

    /** Catches a renamed column, which would otherwise skip the reset without a word. */
    @Test
    fun `the current schema has the columns that are cleared`() {
        val schema =
            Json.parseToJsonElement(
                    File("schemas/${AppDatabase::class.qualifiedName}/$CURRENT_SCHEMA.json")
                        .readText(),
                )
                .jsonObject
                .getValue("database")
                .jsonObject
        open("schema.db").use { db ->
            schema.getValue("entities").jsonArray.forEach { entity ->
                val table = entity.jsonObject.getValue("tableName").jsonPrimitive.content
                db.execSQL(
                    entity.jsonObject
                        .getValue("createSql")
                        .jsonPrimitive
                        .content
                        .replace("\${TABLE_NAME}", table),
                )
            }
            fun columns(table: String) =
                db.rows("SELECT name FROM pragma_table_info('$table')").map { it.single() }
            assertTrue("app_split_mode" in columns("tunnel_config"))
            assertTrue("app_split_apps" in columns("tunnel_config"))
            assertTrue("blocked_apps" in columns("general_settings"))
            db.clearAppRules()
        }
    }

    @Test
    fun `older schemas without app rules are left alone`() {
        open("old.db").use { db ->
            db.execSQL("CREATE TABLE tunnel_config (id INTEGER PRIMARY KEY, name TEXT)")
            db.execSQL("CREATE TABLE general_settings (id INTEGER PRIMARY KEY)")
            db.execSQL("INSERT INTO tunnel_config VALUES (1, 'old')")
            db.clearAppRules()
            assertEquals(listOf(listOf("old")), db.rows("SELECT name FROM tunnel_config"))
        }
    }
}
