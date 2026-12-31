package com.zaneschepke.wireguardautotunnel.client.domain.repository

import com.zaneschepke.wireguardautotunnel.client.data.model.DarkBackground
import com.zaneschepke.wireguardautotunnel.client.data.model.Theme
import com.zaneschepke.wireguardautotunnel.client.data.model.TitleBarMode
import com.zaneschepke.wireguardautotunnel.client.data.model.TrayIconAppearance
import com.zaneschepke.wireguardautotunnel.client.domain.enums.MainScreenItem
import com.zaneschepke.wireguardautotunnel.client.domain.model.DisplaySettings
import kotlinx.coroutines.flow.Flow

interface DisplaySettingsRepository {
    val flow: Flow<DisplaySettings>

    suspend fun get(): DisplaySettings

    suspend fun updateTheme(theme: Theme)

    suspend fun updateLocale(locale: String?)

    suspend fun updateSystemColors(enabled: Boolean)

    suspend fun updateCustomSeedColor(color: Int?)

    suspend fun updateDarkBackground(background: DarkBackground)

    suspend fun updateTrayIconAppearance(appearance: TrayIconAppearance)

    suspend fun updateTitleBar(mode: TitleBarMode)

    suspend fun updateMainScreenItem(item: MainScreenItem, visible: Boolean)

    suspend fun updateAlreadyDonated(donated: Boolean)
}
