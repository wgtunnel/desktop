package com.zaneschepke.wireguardautotunnel.client.data.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity

@Entity(tableName = "general_settings")
data class GeneralSettings(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "tunnel_mode", defaultValue = "0") val tunnelMode: Int = 0,
    @ColumnInfo(name = "restore_tunnel_on_boot", defaultValue = "0")
    val restoreTunnelOnBoot: Boolean = false,
    @ColumnInfo(name = "launch_at_login", defaultValue = "1") val launchAtLogin: Boolean = true,
    @ColumnInfo(name = "global_amnezia_enabled", defaultValue = "0")
    val isGlobalAmneziaEnabled: Boolean = false,
    @ColumnInfo(name = "packet_ttl") val packetTtl: Int? = null,
    @ColumnInfo(name = "last_notified_update_version")
    val lastNotifiedUpdateVersion: String? = null,
    @ColumnInfo(name = "global_split_tunnel_enabled", defaultValue = "0")
    val isGlobalSplitTunnelEnabled: Boolean = false,
    @ColumnInfo(name = "blocked_apps", defaultValue = "")
    val blockedApps: List<AppIdentity> = emptyList(),
)
