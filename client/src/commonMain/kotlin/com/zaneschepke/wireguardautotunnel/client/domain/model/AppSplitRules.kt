package com.zaneschepke.wireguardautotunnel.client.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class AppSplitRules(val mode: Mode = Mode.OFF, val apps: List<AppIdentity> = emptyList()) {

    enum class Mode {
        OFF,
        INCLUDE,
        EXCLUDE,
    }

    val isActive: Boolean
        get() = mode != Mode.OFF && apps.isNotEmpty()

    val appCount: Int
        get() = apps.distinctBy { it.app ?: "${it.kind}:${it.value}" }.size

    companion object {
        val Off = AppSplitRules()
    }
}
