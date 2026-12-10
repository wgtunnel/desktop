package com.zaneschepke.wireguardautotunnel.daemon.dto

import com.wgtunnel.backend.Backend
import com.wgtunnel.backend.Tunnel
import com.wgtunnel.backend.event.TunnelEvent
import com.wgtunnel.backend.model.BackendMode as CoreBackendMode
import com.wgtunnel.backend.model.KillSwitchConfig
import com.wgtunnel.backend.model.ProxyConfig
import com.wgtunnel.backend.model.dns.DnsBoostrapConfig
import com.wgtunnel.backend.model.dns.DnsBoostrapMode
import com.wgtunnel.backend.model.dns.ForeignDnsPolicy
import com.wgtunnel.backend.model.dns.TunnelDnsConfig
import com.wgtunnel.backend.state.ActiveTunnel
import com.wgtunnel.backend.state.BackendStatus as CoreBackendStatus
import com.wgtunnel.backend.state.BootstrapState
import com.wgtunnel.parser.ActiveConfig
import com.wgtunnel.parser.Config
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.BackendMode
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.BackendStatus
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.KillSwitchConfigDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.ProxyConfigDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelDnsConfigDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelEventDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelModeDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelState
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelStatus
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.BootstrapDnsModeRequest
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.StartTunnelRequest
import com.zaneschepke.wireguardautotunnel.daemon.data.DaemonCacheRepository

fun Tunnel.State.toDto(bootstrap: BootstrapState = BootstrapState.None): TunnelState {
    if (bootstrap is BootstrapState.ResolvingDns) return TunnelState.RESOLVING_DNS
    return when (this) {
        Tunnel.State.Down -> TunnelState.DOWN
        Tunnel.State.Starting -> TunnelState.STARTING
        Tunnel.State.Stopping -> TunnelState.STOPPING
        is Tunnel.State.Up.Healthy -> TunnelState.HEALTHY
        is Tunnel.State.Up.HandshakeFailure -> TunnelState.HANDSHAKE_FAILURE
    }
}

fun CoreBackendMode?.toDto(): BackendMode =
    when (this) {
        is CoreBackendMode.Vpn -> BackendMode.VPN
        is CoreBackendMode.Proxy.Standard -> BackendMode.PROXY
        is CoreBackendMode.Proxy.KillSwitchPrimary -> BackendMode.LOCK_DOWN
        null -> BackendMode.UNKNOWN
    }

fun KillSwitchConfigDto.toCore(): KillSwitchConfig =
    KillSwitchConfig(allowedIps = allowedIps, metered = false, dualStack = dualStack)

// Applies the global peer resolution mode and caches it before tunnel bootstrap reads it
/** Applies the backend-wide settings this start carries. They are read when the tunnel starts. */
suspend fun StartTunnelRequest.applyStartSettings(backend: Backend, cache: DaemonCacheRepository) {
    bootstrapDns?.applyForBootstrap(backend, cache)
    backend.setPacketTtl(packetTtl)
}

suspend fun BootstrapDnsModeRequest.applyForBootstrap(
    backend: Backend,
    cache: DaemonCacheRepository,
) {
    backend.setBootstrapDnsMode(toCore())
    cache.updateBootstrapDnsMode(this)
}

fun BootstrapDnsModeRequest.toCore(): DnsBoostrapMode =
    when (protocol.trim().lowercase()) {
        "doh" -> DnsBoostrapMode.Custom(DnsBoostrapConfig.DoH(endpoint))
        "dot" -> DnsBoostrapMode.Custom(DnsBoostrapConfig.DoT(endpoint))
        "plain" -> DnsBoostrapMode.Custom(DnsBoostrapConfig.Plain(endpoint))
        else -> DnsBoostrapMode.System
    }

fun ProxyConfigDto.toCore(): ProxyConfig =
    ProxyConfig(
        socks5 =
            socks5?.let {
                ProxyConfig.Socks5(
                    host = it.host,
                    port = it.port,
                    username = it.username,
                    password = it.password,
                    allowSocks4 = it.allowSocks4,
                )
            },
        http =
            http?.let {
                ProxyConfig.Http(
                    host = it.host,
                    port = it.port,
                    username = it.username,
                    password = it.password,
                )
            },
    )

fun ProxyConfig.toDto(): ProxyConfigDto =
    ProxyConfigDto(
        socks5 =
            socks5?.let {
                ProxyConfigDto.Socks5(
                    host = it.host,
                    port = it.port,
                    username = it.username,
                    password = it.password,
                    allowSocks4 = it.allowSocks4,
                )
            },
        http =
            http?.let {
                ProxyConfigDto.Http(
                    host = it.host,
                    port = it.port,
                    username = it.username,
                    password = it.password,
                )
            },
    )

fun TunnelDnsConfigDto.toCore(): TunnelDnsConfig =
    TunnelDnsConfig(
        defaultTransport = defaultTransport,
        localSuffixes = localSuffixes,
        upstream = upstream,
        serverName = serverName,
        foreignDnsPolicy =
            when (foreignDnsPolicy.trim().uppercase()) {
                "BLOCK",
                "DROP" -> ForeignDnsPolicy.BLOCK
                "ALLOW" -> ForeignDnsPolicy.ALLOW
                else -> ForeignDnsPolicy.REDIRECT
            },
        splitMode =
            when (splitMode.trim().uppercase()) {
                "TUNNEL" -> com.wgtunnel.backend.model.dns.DnsSplitMode.TUNNEL
                else -> com.wgtunnel.backend.model.dns.DnsSplitMode.SYSTEM
            },
    )

fun StartTunnelRequest.outerConfigOrNull(): Config? {
    val quick = outerQuickConfig?.trim().orEmpty()
    if (quick.isEmpty()) return null
    return Config.parseQuickString(quick)
}

fun StartTunnelRequest.toBackendMode(config: Config): CoreBackendMode {
    return when (mode) {
        TunnelModeDto.VPN -> CoreBackendMode.Vpn(config)
        TunnelModeDto.PROXY ->
            CoreBackendMode.Proxy.Standard(
                config = config,
                proxyConfig = proxy?.toCore() ?: ProxyConfig(),
            )
        TunnelModeDto.LOCK_DOWN ->
            CoreBackendMode.Proxy.KillSwitchPrimary(
                config = config,
                killSwitchConfig =
                    killSwitch?.toCore() ?: KillSwitchConfig(emptySet(), false, false),
            )
    }
}

fun ActiveTunnel.toDto(id: Int): TunnelStatus {
    val name = tunnel?.name ?: "tunnel-$id"
    // Only Proxy.Standard actually runs a user-facing SOCKS5/HTTP listener - KillSwitchPrimary
    // (lockdown) has no equivalent to show here.
    val activeProxyConfig = (mode as? CoreBackendMode.Proxy.Standard)?.proxyConfig?.toDto()
    return TunnelStatus(
        id = id.toLong(),
        name = name,
        state = transportState.toDto(bootstrapState),
        mode = mode.toDto(),
        activeConfig = activeConfig?.withoutSecrets(),
        outerActiveConfig = outerActiveConfig?.withoutSecrets(),
        activeProxyConfig = activeProxyConfig?.withoutSecrets(),
        recoveryAttempts = recoveryAttempts,
        uptime = uptime,
    )
}

// Any local user running the app can read the status, so it should never carry sensitive info
private const val HIDDEN = "(hidden)"

private fun ActiveConfig.withoutSecrets(): ActiveConfig =
    copy(
        interfaceSection =
            interfaceSection.copy(
                privateKey = HIDDEN,
                headerProtectionKey = interfaceSection.headerProtectionKey?.let { HIDDEN },
            ),
        peers = peers.map { peer -> peer.copy(presharedKey = peer.presharedKey?.let { HIDDEN }) },
    )

private fun ProxyConfigDto.withoutSecrets(): ProxyConfigDto =
    copy(
        socks5 =
            socks5?.let {
                it.copy(password = it.password?.takeIf(String::isNotEmpty)?.let { HIDDEN })
            },
        http =
            http?.let {
                it.copy(password = it.password?.takeIf(String::isNotEmpty)?.let { HIDDEN })
            },
    )

fun CoreBackendStatus.toDto(): BackendStatus {
    val activeList = activeTunnels.map { (id, tunnel) -> tunnel.toDto(id) }
    return BackendStatus(killSwitchEnabled = killSwitch.enabled, activeTunnels = activeList)
}

// NoRootShellAccess is only raised by Android tunnel scripting
fun TunnelEvent.toDto(): TunnelEventDto? =
    when (this) {
        is TunnelEvent.SeamlessRecoveryAttempted ->
            TunnelEventDto(tunnelId.toLong(), TunnelEventDto.Type.SEAMLESS_RECOVERY)
        is TunnelEvent.FallbackToIpv4 ->
            TunnelEventDto(tunnelId.toLong(), TunnelEventDto.Type.FALLBACK_TO_IPV4)
        is TunnelEvent.RecoveredToIpv6 ->
            TunnelEventDto(tunnelId.toLong(), TunnelEventDto.Type.RECOVERED_TO_IPV6)
        is TunnelEvent.DynamicDnsUpdate ->
            TunnelEventDto(tunnelId.toLong(), TunnelEventDto.Type.DYNAMIC_DNS_UPDATE)
        is TunnelEvent.NoRootShellAccess -> null
    }
