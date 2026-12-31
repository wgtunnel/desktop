package com.zaneschepke.wireguardautotunnel.client.data.repository

import com.zaneschepke.wireguardautotunnel.client.data.dao.DisplaySettingsDao
import com.zaneschepke.wireguardautotunnel.client.data.entity.DisplaySettings as Entity
import com.zaneschepke.wireguardautotunnel.client.data.mapper.toDomain
import com.zaneschepke.wireguardautotunnel.client.data.model.DarkBackground
import com.zaneschepke.wireguardautotunnel.client.data.model.Theme
import com.zaneschepke.wireguardautotunnel.client.data.model.TitleBarMode
import com.zaneschepke.wireguardautotunnel.client.data.model.TrayIconAppearance
import com.zaneschepke.wireguardautotunnel.client.domain.enums.MainScreenItem
import com.zaneschepke.wireguardautotunnel.client.domain.model.DisplaySettings as Domain
import com.zaneschepke.wireguardautotunnel.client.domain.repository.DisplaySettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomDisplaySettingsRepository(private val dao: DisplaySettingsDao) :
    DisplaySettingsRepository {

    override val flow: Flow<Domain> = dao.getFlow().map { (it ?: Entity(id = 1)).toDomain() }

    override suspend fun get(): Domain = (dao.get() ?: Entity(id = 1)).toDomain()

    override suspend fun updateTheme(theme: Theme) = dao.updateTheme(theme.name)

    override suspend fun updateLocale(locale: String?) = dao.updateLocale(locale)

    override suspend fun updateSystemColors(enabled: Boolean) = dao.updateSystemColors(enabled)

    override suspend fun updateCustomSeedColor(color: Int?) = dao.updateCustomSeedColor(color)

    override suspend fun updateDarkBackground(background: DarkBackground) =
        dao.updateDarkBackground(background.name)

    override suspend fun updateTrayIconAppearance(appearance: TrayIconAppearance) =
        dao.updateTrayIconAppearance(appearance.name)

    override suspend fun updateTitleBar(mode: TitleBarMode) = dao.updateTitleBar(mode.name)

    override suspend fun updateMainScreenItem(item: MainScreenItem, visible: Boolean) =
        when (item) {
            MainScreenItem.STATUS -> dao.updateShowStatus(visible)
            MainScreenItem.UPTIME -> dao.updateShowUptime(visible)
            MainScreenItem.RESTORE_COUNT -> dao.updateShowRestoreCount(visible)
            MainScreenItem.PEER_DETAILS -> dao.updateShowPeerDetails(visible)
            MainScreenItem.ENDPOINT -> dao.updateShowEndpoint(visible)
            MainScreenItem.PROXY -> dao.updateShowProxy(visible)
        }

    override suspend fun updateAlreadyDonated(donated: Boolean) = dao.updateAlreadyDonated(donated)
}
