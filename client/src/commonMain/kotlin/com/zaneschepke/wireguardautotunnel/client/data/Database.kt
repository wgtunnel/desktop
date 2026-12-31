package com.zaneschepke.wireguardautotunnel.client.data

import androidx.room3.AutoMigration
import androidx.room3.ColumnTypeConverters
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.DeleteColumn
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.migration.AutoMigrationSpec
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.zaneschepke.wireguardautotunnel.client.data.converter.AppIdentityListConverter
import com.zaneschepke.wireguardautotunnel.client.data.converter.AppKeyringConverter
import com.zaneschepke.wireguardautotunnel.client.data.converter.StringListConverter
import com.zaneschepke.wireguardautotunnel.client.data.dao.AutoTunnelSettingsDao
import com.zaneschepke.wireguardautotunnel.client.data.dao.DisplaySettingsDao
import com.zaneschepke.wireguardautotunnel.client.data.dao.DnsSettingsDao
import com.zaneschepke.wireguardautotunnel.client.data.dao.GeneralSettingsDao
import com.zaneschepke.wireguardautotunnel.client.data.dao.LockdownSettingsDao
import com.zaneschepke.wireguardautotunnel.client.data.dao.MonitoringSettingsDao
import com.zaneschepke.wireguardautotunnel.client.data.dao.ProxySettingsDao
import com.zaneschepke.wireguardautotunnel.client.data.dao.TunnelConfigDao
import com.zaneschepke.wireguardautotunnel.client.data.dao.TunnelGroupDao
import com.zaneschepke.wireguardautotunnel.client.data.entity.AutoTunnelSettings
import com.zaneschepke.wireguardautotunnel.client.data.entity.DisplaySettings
import com.zaneschepke.wireguardautotunnel.client.data.entity.DnsSettings
import com.zaneschepke.wireguardautotunnel.client.data.entity.GeneralSettings
import com.zaneschepke.wireguardautotunnel.client.data.entity.LockdownSettings
import com.zaneschepke.wireguardautotunnel.client.data.entity.MonitoringSettings
import com.zaneschepke.wireguardautotunnel.client.data.entity.ProxySettings
import com.zaneschepke.wireguardautotunnel.client.data.entity.TunnelConfig
import com.zaneschepke.wireguardautotunnel.client.data.entity.TunnelGroup

@Database(
    entities =
        [
            TunnelConfig::class,
            TunnelGroup::class,
            LockdownSettings::class,
            GeneralSettings::class,
            DnsSettings::class,
            MonitoringSettings::class,
            ProxySettings::class,
            AutoTunnelSettings::class,
            DisplaySettings::class,
        ],
    version = 12,
    exportSchema = true,
    autoMigrations =
        [
            AutoMigration(from = 1, to = 2),
            AutoMigration(from = 2, to = 3, spec = AppDatabase.Migrate2To3::class),
            AutoMigration(from = 3, to = 4),
            AutoMigration(from = 4, to = 5),
            AutoMigration(from = 5, to = 6),
            AutoMigration(from = 6, to = 7),
            AutoMigration(from = 8, to = 9),
            AutoMigration(from = 9, to = 10, spec = AppDatabase.ThemeSplitMigration::class),
            AutoMigration(from = 10, to = 11),
            AutoMigration(from = 11, to = 12),
        ],
)
@ColumnTypeConverters(
    AppKeyringConverter::class,
    StringListConverter::class,
    AppIdentityListConverter::class,
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tunnelConfigDao(): TunnelConfigDao

    abstract fun tunnelGroupDao(): TunnelGroupDao

    abstract fun generalSettingsDao(): GeneralSettingsDao

    abstract fun lockdownSettingsDao(): LockdownSettingsDao

    abstract fun dnsSettingsDao(): DnsSettingsDao

    abstract fun monitoringSettingsDao(): MonitoringSettingsDao

    abstract fun proxySettingsDao(): ProxySettingsDao

    abstract fun autoTunnelSettingsDao(): AutoTunnelSettingsDao

    abstract fun displaySettingsDao(): DisplaySettingsDao

    companion object {
        const val DB_SECRET_KEY = "db_secret"
        const val DB_FILE_NAME = "wg_tunnel.db"
    }

    @DeleteColumn(tableName = "tunnel_config", columnName = "isIpv4Preferred")
    @DeleteColumn(tableName = "tunnel_config", columnName = "active")
    class Migrate2To3 : AutoMigrationSpec {
        override suspend fun onPostMigrate(connection: SQLiteConnection) {
            connection.execSQL("INSERT INTO dns_settings DEFAULT VALUES")
            connection.execSQL("INSERT INTO monitoring_settings DEFAULT VALUES")
            connection.execSQL("INSERT INTO proxy_settings DEFAULT VALUES")
            connection.execSQL("INSERT INTO auto_tunnel_settings DEFAULT VALUES")
        }
    }

    /**
     * Splits the old combined theme into light or dark mode and a dark background. Old themes
     * without a picked color used a teal accent, they now get the default Aqua.
     */
    @DeleteColumn(tableName = "display_settings", columnName = "accent_style")
    class ThemeSplitMigration : AutoMigrationSpec {
        override suspend fun onPostMigrate(connection: SQLiteConnection) {
            connection.execSQL(
                """
                UPDATE display_settings SET
                    dark_background = CASE UPPER(theme)
                        WHEN 'DARK' THEN 'DARKER'
                        WHEN 'SYSTEM' THEN 'DARKER'
                        WHEN 'AMOLED' THEN 'BLACK'
                        ELSE 'DEFAULT'
                    END,
                    theme = CASE UPPER(theme)
                        WHEN 'LIGHT' THEN 'LIGHT'
                        WHEN 'DEFAULT' THEN 'DARK'
                        WHEN 'DARK' THEN 'DARK'
                        WHEN 'AMOLED' THEN 'DARK'
                        ELSE 'SYSTEM'
                    END
                """,
            )
        }
    }
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
