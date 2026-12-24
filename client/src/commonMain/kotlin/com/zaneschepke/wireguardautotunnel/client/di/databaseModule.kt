package com.zaneschepke.wireguardautotunnel.client.di

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.zaneschepke.wireguardautotunnel.client.data.AppDatabase
import com.zaneschepke.wireguardautotunnel.client.data.AppDatabaseConstructor
import com.zaneschepke.wireguardautotunnel.client.data.DatabaseCallback
import com.zaneschepke.wireguardautotunnel.client.data.EncryptedDataReset
import com.zaneschepke.wireguardautotunnel.client.data.MIGRATION_7_8
import com.zaneschepke.wireguardautotunnel.client.data.ResilientSecretStore
import com.zaneschepke.wireguardautotunnel.client.data.backup.DatabaseRestore
import com.zaneschepke.wireguardautotunnel.client.data.converter.AppKeyringConverter
import com.zaneschepke.wireguardautotunnel.client.data.dao.AutoTunnelSettingsDao
import com.zaneschepke.wireguardautotunnel.client.data.dao.DisplaySettingsDao
import com.zaneschepke.wireguardautotunnel.client.data.dao.DnsSettingsDao
import com.zaneschepke.wireguardautotunnel.client.data.dao.GeneralSettingsDao
import com.zaneschepke.wireguardautotunnel.client.data.dao.LockdownSettingsDao
import com.zaneschepke.wireguardautotunnel.client.data.dao.MonitoringSettingsDao
import com.zaneschepke.wireguardautotunnel.client.data.dao.ProxySettingsDao
import com.zaneschepke.wireguardautotunnel.client.data.dao.TunnelConfigDao
import com.zaneschepke.wireguardautotunnel.client.data.dao.TunnelGroupDao
import com.zaneschepke.wireguardautotunnel.client.data.databaseHasEncryptedData
import com.zaneschepke.wireguardautotunnel.client.data.repository.PropertiesClientCacheRepository
import com.zaneschepke.wireguardautotunnel.client.data.repository.RoomAutoTunnelSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.data.repository.RoomDisplaySettingsRepository
import com.zaneschepke.wireguardautotunnel.client.data.repository.RoomDnsSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.data.repository.RoomLockdownSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.data.repository.RoomMonitoringSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.data.repository.RoomProxySettingsRepository
import com.zaneschepke.wireguardautotunnel.client.data.repository.RoomSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.data.repository.RoomSettingsStore
import com.zaneschepke.wireguardautotunnel.client.data.repository.RoomTunnelGroupRepository
import com.zaneschepke.wireguardautotunnel.client.data.repository.RoomTunnelRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.AutoTunnelSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.ClientCacheRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.DisplaySettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.DnsSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.GeneralSettingRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.LockdownSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.MonitoringSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.ProxySettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.SettingsStore
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelGroupRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelRepository
import com.zaneschepke.wireguardautotunnel.core.crypto.Crypto
import com.zaneschepke.wireguardautotunnel.core.helper.FilePathsHelper
import com.zaneschepke.wireguardautotunnel.core.helper.PermissionsHelper
import com.zaneschepke.wireguardautotunnel.core.profile.AppVariant
import java.io.File
import javax.crypto.SecretKey
import kotlinx.coroutines.Dispatchers
import org.koin.dsl.module

val databaseModule = module {
    single<RoomDatabase.Callback> { DatabaseCallback(lazy { get<AppDatabase>() }) }
    single<SecretKey> {
        val dbKey = AppDatabase.DB_SECRET_KEY
        val keyring = ResilientSecretStore(AppVariant.current.keyringService)
        val dbFile = File(PermissionsHelper.secureClientDataDirectory(), AppDatabase.DB_FILE_NAME)
        // Before the probe below opens the database
        DatabaseRestore.applyPending(dbFile)
        val encodedSecret =
            keyring.get(dbKey)
                ?: run {
                    // A new key is only safe while nothing is encrypted with the old one. Not the
                    // same as the database file existing, that is created on the first launch,
                    // before the first tunnel is saved and the key is needed.
                    check(!databaseHasEncryptedData(dbFile)) {
                        "Database has encrypted data but its secret key could not be retrieved " +
                            "from either the OS keyring or the local fallback store. Check that " +
                            "your keyring daemon (if any) is running, or that " +
                            "${FilePathsHelper.getDatabaseDir()}/secrets is intact."
                    }
                    val secret = Crypto.generateRandomBase64EncodedAesKey()
                    keyring.put(dbKey, secret)
                    secret
                }
        Crypto.decodeKey(encodedSecret)
    }
    single<AppDatabase> {
        val dbFileName = AppDatabase.DB_FILE_NAME
        val dbFile = File(PermissionsHelper.secureClientDataDirectory(), dbFileName)
        DatabaseRestore.applyPending(dbFile)
        Room.databaseBuilder<AppDatabase>(
                name = dbFile.absolutePath,
                factory = { AppDatabaseConstructor.initialize() },
            )
            .setDriver(BundledSQLiteDriver())
            .addCallback(get())
            .addMigrations(MIGRATION_7_8)
            .fallbackToDestructiveMigration(true)
            .addColumnTypeConverter(AppKeyringConverter())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    }

    single { EncryptedDataReset(get()) }
    single<TunnelConfigDao> { get<AppDatabase>().tunnelConfigDao() }
    single<TunnelGroupDao> { get<AppDatabase>().tunnelGroupDao() }
    single<LockdownSettingsDao> { get<AppDatabase>().lockdownSettingsDao() }
    single<GeneralSettingsDao> { get<AppDatabase>().generalSettingsDao() }
    single<DisplaySettingsDao> { get<AppDatabase>().displaySettingsDao() }
    single<DnsSettingsDao> { get<AppDatabase>().dnsSettingsDao() }
    single<MonitoringSettingsDao> { get<AppDatabase>().monitoringSettingsDao() }
    single<ProxySettingsDao> { get<AppDatabase>().proxySettingsDao() }
    single<AutoTunnelSettingsDao> { get<AppDatabase>().autoTunnelSettingsDao() }

    single<TunnelRepository> { RoomTunnelRepository(get()) }
    single<TunnelGroupRepository> { RoomTunnelGroupRepository(get()) }
    single<LockdownSettingsRepository> { RoomLockdownSettingsRepository(get()) }
    single<GeneralSettingRepository> { RoomSettingsRepository(get()) }
    single<DisplaySettingsRepository> { RoomDisplaySettingsRepository(get()) }
    single<DnsSettingsRepository> { RoomDnsSettingsRepository(get()) }
    single<MonitoringSettingsRepository> { RoomMonitoringSettingsRepository(get()) }
    single<ProxySettingsRepository> { RoomProxySettingsRepository(get()) }
    single<AutoTunnelSettingsRepository> { RoomAutoTunnelSettingsRepository(get()) }
    single<ClientCacheRepository> { PropertiesClientCacheRepository() }
    single<SettingsStore> {
        RoomSettingsStore(
            general = get(),
            display = get(),
            monitoring = get(),
            dns = get(),
            lockdown = get(),
            autoTunnel = get(),
            proxy = get(),
            scope = get(),
        )
    }
}
