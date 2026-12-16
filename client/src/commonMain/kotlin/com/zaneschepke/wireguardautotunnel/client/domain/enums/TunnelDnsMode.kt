package com.zaneschepke.wireguardautotunnel.client.domain.enums

import com.wgtunnel.backend.model.dns.TunnelDnsMode as CoreTunnelDnsMode

enum class TunnelDnsMode(val value: Int) {
    Off(0),
    Encrypted(1),
    Split(2),
    AllLocal(3);

    fun isSplitMode(): Boolean = this == Split

    fun toCore(): CoreTunnelDnsMode =
        when (this) {
            Off -> CoreTunnelDnsMode.OFF
            Encrypted -> CoreTunnelDnsMode.ENCRYPTED
            Split -> CoreTunnelDnsMode.SPLIT
            AllLocal -> CoreTunnelDnsMode.ALL_LOCAL
        }

    companion object {
        fun fromValue(value: Int): TunnelDnsMode =
            when (value) {
                4 -> Split // former SplitTunnel mode
                else -> entries.find { it.value == value } ?: Off
            }
    }
}
