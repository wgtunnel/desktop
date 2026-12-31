package com.zaneschepke.wireguardautotunnel.client.domain.model

import com.zaneschepke.wireguardautotunnel.client.data.model.DarkBackground
import com.zaneschepke.wireguardautotunnel.client.data.model.Theme
import com.zaneschepke.wireguardautotunnel.client.data.model.TitleBarMode
import com.zaneschepke.wireguardautotunnel.client.data.model.TrayIconAppearance
import com.zaneschepke.wireguardautotunnel.client.domain.enums.MainScreenItem
import kotlinx.serialization.Serializable

@Serializable
data class DisplaySettings(
    val id: Long = 1L,
    val theme: Theme = Theme.SYSTEM,
    val darkBackground: DarkBackground = DarkBackground.DEFAULT,
    val locale: String? = null,
    val useSystemColors: Boolean = false,
    // ARGB of the chosen accent, null for the default Aqua
    val customSeedColor: Int? = null,
    val trayIconAppearance: TrayIconAppearance = TrayIconAppearance.AUTOMATIC,
    // Linux only, other platforms always show it
    val titleBar: TitleBarMode = TitleBarMode.AUTOMATIC,
    val showStatus: Boolean = true,
    val showUptime: Boolean = true,
    val showPeerDetails: Boolean = true,
    val showEndpoint: Boolean = true,
    val showProxy: Boolean = true,
    val showRestoreCount: Boolean = false,
    val alreadyDonated: Boolean = false,
) {
    fun shows(item: MainScreenItem): Boolean =
        when (item) {
            MainScreenItem.STATUS -> showStatus
            MainScreenItem.UPTIME -> showUptime
            MainScreenItem.RESTORE_COUNT -> showRestoreCount
            MainScreenItem.PEER_DETAILS -> showPeerDetails
            MainScreenItem.ENDPOINT -> showEndpoint
            MainScreenItem.PROXY -> showProxy
        }
}
