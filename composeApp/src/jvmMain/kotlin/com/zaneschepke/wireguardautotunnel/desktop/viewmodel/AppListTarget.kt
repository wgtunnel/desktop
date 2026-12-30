package com.zaneschepke.wireguardautotunnel.desktop.viewmodel

sealed interface AppListTarget {
    data class Tunnel(val id: Long) : AppListTarget

    data object GlobalSplit : AppListTarget

    data object Blocked : AppListTarget
}
