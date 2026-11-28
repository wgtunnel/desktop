package com.zaneschepke.wireguardautotunnel.core.ipc.dto.request

import kotlinx.serialization.Serializable

/** Local networks reachable outside the tunnel while the firewall blocks. Empty blocks them. */
@Serializable data class LocalNetworksRequest(val networks: Set<String> = emptySet())
