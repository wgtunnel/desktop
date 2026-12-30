package com.zaneschepke.wireguardautotunnel.client.data.entity

import androidx.room3.ColumnInfo
import androidx.room3.ColumnTypeConverters
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.zaneschepke.wireguardautotunnel.client.data.converter.AppKeyringConverter
import com.zaneschepke.wireguardautotunnel.client.data.converter.StringListConverter
import com.zaneschepke.wireguardautotunnel.client.data.model.EncryptedField
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity

@Entity(
    tableName = "tunnel_config",
    foreignKeys =
        [
            ForeignKey(
                entity = TunnelConfig::class,
                parentColumns = ["id"],
                childColumns = ["entry_tunnel_id"],
                onDelete = ForeignKey.SET_NULL,
            ),
        ],
    indices =
        [
            Index(value = ["name"], unique = true),
            Index(value = ["group_id"]),
            Index(value = ["entry_tunnel_id"]),
        ],
)
data class TunnelConfig(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "name") val name: String,
    @field:ColumnTypeConverters(AppKeyringConverter::class)
    @ColumnInfo(name = "quick_config")
    val quickConfig: EncryptedField,
    @ColumnInfo(name = "is_primary_tunnel", defaultValue = "0")
    val isPrimaryTunnel: Boolean = false,
    @ColumnInfo(name = "prefer_ipv6", defaultValue = "0") val preferIpv6: Boolean = false,
    @ColumnInfo(name = "ipv6_restore_enabled", defaultValue = "0")
    val ipv6RestoreEnabled: Boolean = false,
    @ColumnInfo(name = "is_ddns_tunnel", defaultValue = "0") val isDdnsTunnel: Boolean = false,
    @ColumnInfo(name = "position", defaultValue = "0") val position: Int = 0,
    @field:ColumnTypeConverters(StringListConverter::class)
    @ColumnInfo(name = "tunnel_networks", defaultValue = "[]")
    val tunnelNetworks: List<String> = emptyList(),
    @ColumnInfo(name = "is_ethernet_tunnel", defaultValue = "0")
    val isEthernetTunnel: Boolean = false,
    @field:ColumnTypeConverters(StringListConverter::class)
    @ColumnInfo(name = "tunnel_bssids", defaultValue = "[]")
    val tunnelBssids: List<String> = emptyList(),
    @ColumnInfo(name = "group_id", defaultValue = "NULL") val groupId: Long? = null,
    @ColumnInfo(name = "entry_tunnel_id", defaultValue = "NULL") val entryTunnelId: Long? = null,
    @ColumnInfo(name = "on_unreachable", defaultValue = "0") val onUnreachable: Int = 0,
    @ColumnInfo(name = "failover_timing", defaultValue = "0") val failoverTiming: Int = 0,
    @ColumnInfo(name = "fallback_tunnel_ids", defaultValue = "") val fallbackTunnelIds: String = "",
    @ColumnInfo(name = "fallback_group_id", defaultValue = "NULL")
    val fallbackGroupId: Long? = null,
    @ColumnInfo(name = "app_split_mode", defaultValue = "0") val appSplitMode: Int = 0,
    @ColumnInfo(name = "app_split_apps", defaultValue = "[]")
    val appSplitApps: List<AppIdentity> = emptyList(),
)
