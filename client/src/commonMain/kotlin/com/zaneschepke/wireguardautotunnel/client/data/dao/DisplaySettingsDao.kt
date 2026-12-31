package com.zaneschepke.wireguardautotunnel.client.data.dao

import androidx.room3.Dao
import androidx.room3.Query
import com.zaneschepke.wireguardautotunnel.client.data.entity.DisplaySettings
import kotlinx.coroutines.flow.Flow

@Dao
interface DisplaySettingsDao {
    @Query("SELECT * FROM display_settings WHERE id = 1") suspend fun get(): DisplaySettings?

    @Query("SELECT * FROM display_settings WHERE id = 1") fun getFlow(): Flow<DisplaySettings?>

    @Query("UPDATE display_settings SET theme = :theme WHERE id = 1")
    suspend fun updateTheme(theme: String)

    @Query("UPDATE display_settings SET locale = :locale WHERE id = 1")
    suspend fun updateLocale(locale: String?)

    @Query("UPDATE display_settings SET use_system_colors = :enabled WHERE id = 1")
    suspend fun updateSystemColors(enabled: Boolean)

    @Query("UPDATE display_settings SET custom_seed_color = :color WHERE id = 1")
    suspend fun updateCustomSeedColor(color: Int?)

    @Query("UPDATE display_settings SET dark_background = :background WHERE id = 1")
    suspend fun updateDarkBackground(background: String)

    @Query("UPDATE display_settings SET tray_icon_appearance = :appearance WHERE id = 1")
    suspend fun updateTrayIconAppearance(appearance: String)

    @Query("UPDATE display_settings SET title_bar = :mode WHERE id = 1")
    suspend fun updateTitleBar(mode: String)

    @Query("UPDATE display_settings SET show_status = :visible WHERE id = 1")
    suspend fun updateShowStatus(visible: Boolean)

    @Query("UPDATE display_settings SET show_uptime = :visible WHERE id = 1")
    suspend fun updateShowUptime(visible: Boolean)

    @Query("UPDATE display_settings SET show_peer_details = :visible WHERE id = 1")
    suspend fun updateShowPeerDetails(visible: Boolean)

    @Query("UPDATE display_settings SET show_endpoint = :visible WHERE id = 1")
    suspend fun updateShowEndpoint(visible: Boolean)

    @Query("UPDATE display_settings SET show_proxy = :visible WHERE id = 1")
    suspend fun updateShowProxy(visible: Boolean)

    @Query("UPDATE display_settings SET show_restore_count = :visible WHERE id = 1")
    suspend fun updateShowRestoreCount(visible: Boolean)

    @Query("UPDATE display_settings SET already_donated = :donated WHERE id = 1")
    suspend fun updateAlreadyDonated(donated: Boolean)
}
