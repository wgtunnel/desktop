package com.zaneschepke.wireguardautotunnel.client.data

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Moves the look and feel settings and the donation flag out of general_settings into
 * display_settings, and seamless recovery into monitoring_settings. general_settings is rebuilt to
 * drop the moved columns.
 */
val MIGRATION_7_8 =
    object : Migration(7, 8) {
        private val general = "(SELECT * FROM general_settings WHERE id = 1)"

        override suspend fun migrate(connection: SQLiteConnection) {
            listOf("general_settings", "dns_settings", "monitoring_settings", "proxy_settings")
                .forEach { connection.execSQL("DELETE FROM $it WHERE id <> 1") }
            listOf("auto_tunnel_settings", "lockdown_settings").forEach {
                connection.execSQL("DELETE FROM $it WHERE id <> (SELECT MIN(id) FROM $it)")
            }

            connection.execSQL(
                "CREATE TABLE IF NOT EXISTS `display_settings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `theme` TEXT NOT NULL DEFAULT 'DARK', `locale` TEXT, `use_system_colors` INTEGER NOT NULL DEFAULT 0, `custom_seed_color` INTEGER, `accent_style` TEXT NOT NULL DEFAULT 'TONAL_SPOT', `tray_icon_appearance` TEXT NOT NULL DEFAULT 'AUTOMATIC', `show_status` INTEGER NOT NULL DEFAULT 1, `show_uptime` INTEGER NOT NULL DEFAULT 1, `show_peer_details` INTEGER NOT NULL DEFAULT 1, `show_endpoint` INTEGER NOT NULL DEFAULT 1, `show_proxy` INTEGER NOT NULL DEFAULT 1, `show_restore_count` INTEGER NOT NULL DEFAULT 0, `already_donated` INTEGER NOT NULL DEFAULT 0)",
            )
            connection.execSQL(
                """
                INSERT INTO display_settings (id, theme, locale, use_system_colors,
                    custom_seed_color, accent_style, tray_icon_appearance, already_donated)
                SELECT 1, theme, locale, use_system_colors, custom_seed_color, accent_style,
                    tray_icon_appearance, already_donated
                FROM $general
                """,
            )

            connection.execSQL(
                "ALTER TABLE monitoring_settings ADD COLUMN `seamless_recovery` INTEGER NOT NULL DEFAULT 1",
            )
            connection.execSQL(
                "ALTER TABLE monitoring_settings ADD COLUMN `seamless_recovery_bounce_delay_sec` INTEGER NOT NULL DEFAULT 30",
            )
            ensureRow(connection, "monitoring_settings")
            connection.execSQL(
                """
                UPDATE monitoring_settings SET
                    seamless_recovery =
                        COALESCE((SELECT seamless_recovery FROM $general), seamless_recovery),
                    seamless_recovery_bounce_delay_sec =
                        COALESCE((SELECT seamless_recovery_bounce_delay_sec FROM $general),
                            seamless_recovery_bounce_delay_sec)
                WHERE id = 1
                """,
            )

            connection.execSQL(
                "CREATE TABLE IF NOT EXISTS `general_settings_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `tunnel_mode` INTEGER NOT NULL DEFAULT 0, `restore_tunnel_on_boot` INTEGER NOT NULL DEFAULT 0, `launch_at_login` INTEGER NOT NULL DEFAULT 1, `global_amnezia_enabled` INTEGER NOT NULL DEFAULT 0, `packet_ttl` INTEGER, `last_notified_update_version` TEXT)",
            )
            connection.execSQL(
                """
                INSERT INTO general_settings_new (id, tunnel_mode, restore_tunnel_on_boot,
                    launch_at_login, global_amnezia_enabled, last_notified_update_version)
                SELECT id, tunnel_mode, restore_tunnel_on_boot, launch_at_login,
                    global_amnezia_enabled, last_notified_update_version
                FROM general_settings
                """,
            )
            connection.execSQL("DROP TABLE general_settings")
            connection.execSQL("ALTER TABLE general_settings_new RENAME TO general_settings")

            listOf("general_settings", "display_settings", "dns_settings", "proxy_settings")
                .forEach { ensureRow(connection, it) }
            listOf("auto_tunnel_settings", "lockdown_settings").forEach {
                connection.execSQL(
                    "INSERT INTO $it (id) SELECT NULL WHERE NOT EXISTS (SELECT 1 FROM $it)",
                )
            }
        }

        // Settings are read and updated at id 1, so each table needs that row
        private fun ensureRow(connection: SQLiteConnection, table: String) {
            connection.execSQL("INSERT OR IGNORE INTO $table (id) VALUES (1)")
        }
    }
