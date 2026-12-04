package com.zaneschepke.wireguardautotunnel.client.domain.model

/** Every settings table at one point in time. */
data class AppSettings(
    val general: GeneralSettings = GeneralSettings(),
    val display: DisplaySettings = DisplaySettings(),
    val monitoring: MonitoringSettings = MonitoringSettings(),
    val dns: DnsSettings = DnsSettings(),
    val lockdown: LockdownSettings = LockdownSettings(),
    val autoTunnel: AutoTunnelSettings = AutoTunnelSettings(),
    val proxy: ProxySettings = ProxySettings(),
)
