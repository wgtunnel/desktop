package com.zaneschepke.wireguardautotunnel.desktop.apps

import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity

data class InstalledApp(
    val id: String,
    val name: String,
    val identities: List<AppIdentity>,
    val iconPath: String? = null,
    val source: Source = Source.SYSTEM,
) {
    enum class Source {
        SYSTEM,
        FLATPAK,
        SNAP,
    }
}
