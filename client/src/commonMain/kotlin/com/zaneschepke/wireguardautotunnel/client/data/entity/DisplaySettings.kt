package com.zaneschepke.wireguardautotunnel.client.data.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "display_settings")
data class DisplaySettings(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "theme", defaultValue = "SYSTEM") val theme: String = "SYSTEM",
    @ColumnInfo(name = "dark_background", defaultValue = "DEFAULT")
    val darkBackground: String = "DEFAULT",
    @ColumnInfo(name = "locale") val locale: String? = null,
    @ColumnInfo(name = "use_system_colors", defaultValue = "0")
    val useSystemColors: Boolean = false,
    @ColumnInfo(name = "custom_seed_color") val customSeedColor: Int? = null,
    @ColumnInfo(name = "tray_icon_appearance", defaultValue = "AUTOMATIC")
    val trayIconAppearance: String = "AUTOMATIC",
    @ColumnInfo(name = "title_bar", defaultValue = "AUTOMATIC") val titleBar: String = "AUTOMATIC",
    @ColumnInfo(name = "show_status", defaultValue = "1") val showStatus: Boolean = true,
    @ColumnInfo(name = "show_uptime", defaultValue = "1") val showUptime: Boolean = true,
    @ColumnInfo(name = "show_peer_details", defaultValue = "1") val showPeerDetails: Boolean = true,
    @ColumnInfo(name = "show_endpoint", defaultValue = "1") val showEndpoint: Boolean = true,
    @ColumnInfo(name = "show_proxy", defaultValue = "1") val showProxy: Boolean = true,
    @ColumnInfo(name = "show_restore_count", defaultValue = "0")
    val showRestoreCount: Boolean = false,
    @ColumnInfo(name = "already_donated", defaultValue = "0") val alreadyDonated: Boolean = false,
)
