package com.zaneschepke.wireguardautotunnel.client.data.repository

import com.zaneschepke.wireguardautotunnel.client.domain.model.AppSettings
import com.zaneschepke.wireguardautotunnel.client.domain.repository.AutoTunnelSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.DisplaySettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.DnsSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.GeneralSettingRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.LockdownSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.MonitoringSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.ProxySettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.shareIn

class RoomSettingsStore(
    general: GeneralSettingRepository,
    display: DisplaySettingsRepository,
    monitoring: MonitoringSettingsRepository,
    dns: DnsSettingsRepository,
    lockdown: LockdownSettingsRepository,
    autoTunnel: AutoTunnelSettingsRepository,
    proxy: ProxySettingsRepository,
    scope: CoroutineScope,
) : SettingsStore {

    private val app =
        combine(general.flow, display.flow, monitoring.flow) { g, d, m ->
            AppSettings(general = g, display = d, monitoring = m)
        }

    private val features =
        combine(dns.flow, lockdown.flow, autoTunnel.flow, proxy.flow) { d, l, a, p ->
            AppSettings(dns = d, lockdown = l, autoTunnel = a, proxy = p)
        }

    // Replay without an initial value, so collectors get real data rather than defaults first.
    override val flow: Flow<AppSettings> =
        combine(app, features) { a, f ->
                a.copy(
                    dns = f.dns,
                    lockdown = f.lockdown,
                    autoTunnel = f.autoTunnel,
                    proxy = f.proxy,
                )
            }
            .distinctUntilChanged()
            .shareIn(scope, SharingStarted.WhileSubscribed(5_000), replay = 1)
}
