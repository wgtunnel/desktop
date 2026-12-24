package com.zaneschepke.wireguardautotunnel.client.domain.model

import com.wgtunnel.parser.util.AllowedIpsCalculator
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.KillSwitchConfigDto
import kotlinx.serialization.Serializable

@Serializable
data class LockdownSettings(
    val id: Long = 1L,
    val enabled: Boolean = false,
    val restoreOnBoot: Boolean = false,
    // Local network sharing, applies whenever the firewall blocks, not only for the kill switch
    val bypassLan: Boolean = false,
) {
    fun localNetworks(): Set<String> =
        if (bypassLan) AllowedIpsCalculator.LOCAL_NETWORKS else emptySet()

    fun toDto(): KillSwitchConfigDto = KillSwitchConfigDto(allowedIps = localNetworks())
}
