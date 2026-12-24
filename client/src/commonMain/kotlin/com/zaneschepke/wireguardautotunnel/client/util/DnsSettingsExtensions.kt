package com.zaneschepke.wireguardautotunnel.client.util

import com.wgtunnel.backend.model.dns.TunnelDnsConfig
import com.wgtunnel.backend.model.dns.TunnelDnsSettings
import com.wgtunnel.backend.model.dns.toTunnelDnsConfig
import com.wgtunnel.parser.Config
import com.zaneschepke.wireguardautotunnel.client.domain.enums.BootstrapDnsProtocol
import com.zaneschepke.wireguardautotunnel.client.domain.model.DnsSettings
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelDnsConfigDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.BootstrapDnsModeRequest

fun DnsSettings.toTunnelDnsConfigOrNull(config: Config): TunnelDnsConfig? =
    TunnelDnsSettings(
            mode = tunnelDnsMode.toCore(),
            protocol = tunnelDnsProtocol.toCore(),
            endpoint = tunnelDnsEndpoint,
            useTunnelDnsServersInSplit = useTunnelDnsServersInSplit,
            localSuffixes = localSuffixes,
            foreignDnsPolicy = transitDnsPolicy.toCore(),
            splitMode = splitSuffixTarget.toCore(),
        )
        .toTunnelDnsConfig(config)

fun DnsSettings.toBootstrapDnsModeRequest(): BootstrapDnsModeRequest =
    BootstrapDnsModeRequest(
        protocol =
            when (bootstrapDnsProtocol) {
                BootstrapDnsProtocol.SYSTEM -> "system"
                BootstrapDnsProtocol.DOH -> "doh"
                BootstrapDnsProtocol.DOT -> "dot"
                BootstrapDnsProtocol.UDP -> "plain"
            },
        endpoint = bootstrapDnsEndpoint,
    )

fun TunnelDnsConfig.toDto(): TunnelDnsConfigDto =
    TunnelDnsConfigDto(
        defaultTransport = defaultTransport,
        localSuffixes = localSuffixes,
        upstream = upstream,
        serverName = serverName,
        foreignDnsPolicy = foreignDnsPolicy.name,
        splitMode = splitMode.name,
    )
