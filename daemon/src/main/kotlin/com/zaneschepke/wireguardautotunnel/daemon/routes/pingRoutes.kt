package com.zaneschepke.wireguardautotunnel.daemon.routes

import com.wgtunnel.backend.ping.Pinger
import com.zaneschepke.wireguardautotunnel.core.ipc.Routes
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.PingResultsDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.PingRequest
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

// Enough for a provider's full server list, and bounds what one request can make the daemon send
private const val MAX_HOSTS = 1_000
private const val MAX_CONCURRENT_PINGS = 64

// Three echoes, so one dropped packet doesn't mark a reachable server unreachable
private const val ECHO_COUNT = 3

fun Route.pingRoutes() {
    // The daemon pings, as it runs the native backend and can always open an ICMP socket
    post(Routes.BACKEND_PING) {
        val hosts =
            call
                .receive<PingRequest>()
                .hosts
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
        if (hosts.size > MAX_HOSTS) {
            return@post call.respond(HttpStatusCode.BadRequest, "Too many hosts")
        }
        val permits = Semaphore(MAX_CONCURRENT_PINGS)
        val latencies = coroutineScope {
            hosts
                .map { host ->
                    async {
                        val stats = permits.withPermit { Pinger.ping(host, ECHO_COUNT) }
                        host to stats.rttAvg.takeIf { stats.isReachable }
                    }
                }
                .awaitAll()
                .toMap()
        }
        call.respond(PingResultsDto(latencies))
    }
}
