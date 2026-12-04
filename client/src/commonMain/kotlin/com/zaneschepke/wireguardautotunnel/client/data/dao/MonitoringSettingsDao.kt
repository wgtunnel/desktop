package com.zaneschepke.wireguardautotunnel.client.data.dao

import androidx.room3.Dao
import androidx.room3.Query
import com.zaneschepke.wireguardautotunnel.client.data.entity.MonitoringSettings
import kotlinx.coroutines.flow.Flow

@Dao
interface MonitoringSettingsDao {
    @Query("SELECT * FROM monitoring_settings WHERE id = 1") suspend fun get(): MonitoringSettings?

    @Query("SELECT * FROM monitoring_settings WHERE id = 1")
    fun getFlow(): Flow<MonitoringSettings?>

    @Query("UPDATE monitoring_settings SET is_local_logs_enabled = :enabled WHERE id = 1")
    suspend fun updateLocalLogs(enabled: Boolean)

    @Query("UPDATE monitoring_settings SET tunnel_statistics_enabled = :enabled WHERE id = 1")
    suspend fun updateStatisticsEnabled(enabled: Boolean)

    @Query("UPDATE monitoring_settings SET tunnel_statistics_poll_interval = :seconds WHERE id = 1")
    suspend fun updateStatisticsInterval(seconds: Int)

    @Query("UPDATE monitoring_settings SET seamless_recovery = :enabled WHERE id = 1")
    suspend fun updateSeamlessRecovery(enabled: Boolean)

    @Query(
        "UPDATE monitoring_settings SET seamless_recovery_bounce_delay_sec = :seconds WHERE id = 1",
    )
    suspend fun updateSeamlessRecoveryBounceDelay(seconds: Int)
}
