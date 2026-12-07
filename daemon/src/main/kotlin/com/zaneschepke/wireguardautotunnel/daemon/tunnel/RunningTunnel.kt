package com.zaneschepke.wireguardautotunnel.daemon.tunnel

import co.touchlab.kermit.Logger
import com.wgtunnel.backend.Tunnel
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.EntryHopDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelFeaturesDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.StartTunnelRequest

private val log = Logger.withTag("RunningTunnel")

class RunningTunnel(
    private val tunnelId: Int,
    override val name: String,
    override val isMetered: Boolean,
    override val scriptsEnabled: Boolean,
    override val ipStrategy: Tunnel.IpStrategy,
    override val features: Set<Tunnel.Feature>,
    private val entryHop: EntryHopDto? = null,
) : Tunnel {

    override val entryIpStrategy: Tunnel.IpStrategy
        get() = entryHop?.let { ipStrategyOf(it.preferIpv6, it.ipv6RestoreEnabled) } ?: ipStrategy

    override val entryDynamicDnsRecovery: Boolean
        get() = entryHop?.dynamicDnsRecovery == true

    override val id: Int
        get() = tunnelId

    override fun updateState(state: Tunnel.State) {
        log.i { "Tunnel $id ($name) state changed → $state" }
    }

    companion object {
        fun fromRequest(id: Int, request: StartTunnelRequest): RunningTunnel {
            val features = buildSet {
                if (request.features.statisticsEnabled) {
                    add(
                        Tunnel.Feature.ActiveConfigMonitor(
                            request.features.statisticsPollIntervalSeconds,
                        ),
                    )
                }
                add(
                    Tunnel.Feature.Recovery(
                        seamlessRecovery = request.features.seamlessRecoveryEnabled,
                        dynamicDnsRecovery = request.features.dynamicDnsRecovery,
                        ipv4Fallback = request.preferIpv6,
                        ipv6Recovery = request.ipv6RestoreEnabled,
                        bounceDelaySeconds = request.features.seamlessRecoveryBounceDelaySec,
                    ),
                )
            }
            val strategy = ipStrategyOf(request.preferIpv6, request.ipv6RestoreEnabled)
            return RunningTunnel(
                tunnelId = id,
                name = request.name,
                // Android only
                isMetered = false,
                // Always allow scripts if they exist for desktop
                scriptsEnabled = true,
                ipStrategy = strategy,
                features = features,
                entryHop = request.entryHop,
            )
        }

        private fun ipStrategyOf(preferIpv6: Boolean, restore: Boolean): Tunnel.IpStrategy =
            if (preferIpv6) Tunnel.IpStrategy.PreferIpv6(recoveryEnabled = restore)
            else Tunnel.IpStrategy.Ipv4Only

        fun fromFeatures(
            id: Int,
            name: String,
            features: TunnelFeaturesDto = TunnelFeaturesDto(),
            preferIpv6: Boolean = false,
            ipv6RestoreEnabled: Boolean = false,
        ): RunningTunnel {
            return fromRequest(
                id,
                StartTunnelRequest(
                    name = name,
                    quickConfig = "",
                    features = features,
                    preferIpv6 = preferIpv6,
                    ipv6RestoreEnabled = ipv6RestoreEnabled,
                ),
            )
        }
    }
}
