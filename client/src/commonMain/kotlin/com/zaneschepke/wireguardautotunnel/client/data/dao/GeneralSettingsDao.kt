package com.zaneschepke.wireguardautotunnel.client.data.dao

import androidx.room3.Dao
import androidx.room3.Query
import com.zaneschepke.wireguardautotunnel.client.data.entity.GeneralSettings
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import kotlinx.coroutines.flow.Flow

@Dao
interface GeneralSettingsDao {
    @Query("SELECT * FROM general_settings WHERE id = 1") suspend fun get(): GeneralSettings?

    @Query("SELECT * FROM general_settings WHERE id = 1") fun getFlow(): Flow<GeneralSettings?>

    @Query("UPDATE general_settings SET tunnel_mode = :mode WHERE id = 1")
    suspend fun updateTunnelMode(mode: Int)

    @Query("UPDATE general_settings SET restore_tunnel_on_boot = :enabled WHERE id = 1")
    suspend fun updateRestoreTunnelOnBoot(enabled: Boolean)

    @Query("UPDATE general_settings SET launch_at_login = :enabled WHERE id = 1")
    suspend fun updateLaunchAtLogin(enabled: Boolean)

    @Query("UPDATE general_settings SET global_amnezia_enabled = :enabled WHERE id = 1")
    suspend fun updateGlobalAmneziaEnabled(enabled: Boolean)

    @Query("UPDATE general_settings SET global_split_tunnel_enabled = :enabled WHERE id = 1")
    suspend fun updateGlobalSplitTunnelEnabled(enabled: Boolean)

    @Query("UPDATE general_settings SET blocked_apps = :apps WHERE id = 1")
    suspend fun updateBlockedApps(apps: List<AppIdentity>)

    @Query("UPDATE general_settings SET packet_ttl = :ttl WHERE id = 1")
    suspend fun updatePacketTtl(ttl: Int?)

    @Query("UPDATE general_settings SET last_notified_update_version = :version WHERE id = 1")
    suspend fun updateLastNotifiedUpdateVersion(version: String?)
}
