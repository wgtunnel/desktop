package com.zaneschepke.wireguardautotunnel.client.data.repository

import com.zaneschepke.wireguardautotunnel.client.data.dao.GeneralSettingsDao
import com.zaneschepke.wireguardautotunnel.client.data.entity.GeneralSettings as Entity
import com.zaneschepke.wireguardautotunnel.client.data.mapper.toDomain
import com.zaneschepke.wireguardautotunnel.client.domain.enums.TunnelMode
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import com.zaneschepke.wireguardautotunnel.client.domain.model.GeneralSettings as Domain
import com.zaneschepke.wireguardautotunnel.client.domain.repository.GeneralSettingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomSettingsRepository(private val dao: GeneralSettingsDao) : GeneralSettingRepository {

    override val flow: Flow<Domain> = dao.getFlow().map { (it ?: Entity(id = 1)).toDomain() }

    override suspend fun get(): Domain = (dao.get() ?: Entity(id = 1)).toDomain()

    override suspend fun updateRestoreTunnelOnBoot(enabled: Boolean) =
        dao.updateRestoreTunnelOnBoot(enabled)

    override suspend fun updateLaunchAtLogin(enabled: Boolean) = dao.updateLaunchAtLogin(enabled)

    override suspend fun updateTunnelMode(mode: TunnelMode) = dao.updateTunnelMode(mode.value)

    override suspend fun updateGlobalAmneziaEnabled(enabled: Boolean) =
        dao.updateGlobalAmneziaEnabled(enabled)

    override suspend fun updateGlobalSplitTunnelEnabled(enabled: Boolean) =
        dao.updateGlobalSplitTunnelEnabled(enabled)

    override suspend fun updateBlockedApps(apps: List<AppIdentity>) = dao.updateBlockedApps(apps)

    override suspend fun updateLastNotifiedUpdateVersion(version: String?) =
        dao.updateLastNotifiedUpdateVersion(version)

    override suspend fun updatePacketTtl(ttl: Int?) = dao.updatePacketTtl(ttl)
}
