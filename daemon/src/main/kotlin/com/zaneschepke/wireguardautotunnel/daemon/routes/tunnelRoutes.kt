package com.zaneschepke.wireguardautotunnel.daemon.routes

import co.touchlab.kermit.Logger
import com.wgtunnel.backend.Backend
import com.wgtunnel.backend.exception.BackendException
import com.wgtunnel.parser.Config
import com.zaneschepke.wireguardautotunnel.core.ipc.Routes
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.AppSplitRequest
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.StartTunnelRequest
import com.zaneschepke.wireguardautotunnel.daemon.autotunnel.AutoTunnelSupervisor
import com.zaneschepke.wireguardautotunnel.daemon.data.DaemonCacheRepository
import com.zaneschepke.wireguardautotunnel.daemon.data.DaemonSessionStore
import com.zaneschepke.wireguardautotunnel.daemon.dto.applyStartSettings
import com.zaneschepke.wireguardautotunnel.daemon.dto.outerConfigOrNull
import com.zaneschepke.wireguardautotunnel.daemon.dto.toBackendMode
import com.zaneschepke.wireguardautotunnel.daemon.dto.toCore
import com.zaneschepke.wireguardautotunnel.daemon.dto.toPortUnavailableDto
import com.zaneschepke.wireguardautotunnel.daemon.tunnel.RunningTunnel
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.sync.withLock

private val log = Logger.withTag("TunnelRoutes")

fun Route.tunnelRoutes(
    backend: Backend,
    autoTunnelSupervisor: AutoTunnelSupervisor,
    cacheRepository: DaemonCacheRepository,
    sessionStore: DaemonSessionStore,
) {
    post(Routes.Tunnels.START_TEMPLATE) {
        autoTunnelSupervisor.tunnelActionMutex.withLock {
            val id =
                call.parameters["id"]?.toIntOrNull()
                    ?: return@post call.respond(HttpStatusCode.BadRequest, "Missing or invalid id")
            autoTunnelSupervisor.notifyUserOverride()
            val request = call.receive<StartTunnelRequest>()

            log.i { "Starting tunnel ${request.name} (id=$id, mode=${request.mode})" }

            val config =
                try {
                    Config.parseQuickString(request.quickConfig)
                } catch (e: Exception) {
                    log.e(e) { "Failed to parse tunnel config" }
                    return@post call.respond(
                        HttpStatusCode.BadRequest,
                        e.message ?: "Invalid tunnel configuration",
                    )
                }

            val tunnel = RunningTunnel.fromRequest(id, request)
            val mode = request.toBackendMode(config)
            val dns = request.tunnelDns?.toCore()
            val outerConfig =
                try {
                    request.outerConfigOrNull()
                } catch (e: Exception) {
                    log.e(e) { "Failed to parse entry tunnel config" }
                    return@post call.respond(
                        HttpStatusCode.BadRequest,
                        e.message ?: "Invalid entry tunnel configuration",
                    )
                }

            request.applyStartSettings(backend, cacheRepository)

            backend
                .start(
                    tunnel = tunnel,
                    mode = mode,
                    tunnelDnsConfig = dns,
                    outerConfig = outerConfig,
                )
                .onSuccess {
                    sessionStore.putTunnel(id, request)
                    call.respond(HttpStatusCode.OK, "Tunnel ${request.name} started")
                }
                .onFailure { error ->
                    log.e(error) { "Failed to start tunnel ${request.name}" }
                    val portUnavailable = error.toPortUnavailableDto()
                    when {
                        portUnavailable != null ->
                            call.respond(HttpStatusCode.BadRequest, portUnavailable)
                        error is BackendException ->
                            call.respond(
                                HttpStatusCode.BadRequest,
                                error.message ?: "Backend error starting tunnel",
                            )
                        else ->
                            call.respond(
                                HttpStatusCode.InternalServerError,
                                error.message
                                    ?: "Failed to start tunnel ${request.name} due to internal error.",
                            )
                    }
                }
        }
    }

    post(Routes.Tunnels.STOP_TEMPLATE) {
        autoTunnelSupervisor.tunnelActionMutex.withLock {
            val id =
                call.parameters["id"]?.toIntOrNull()
                    ?: return@post call.respond(HttpStatusCode.BadRequest, "Missing or invalid id")
            autoTunnelSupervisor.notifyUserOverride()

            backend
                .stop(id)
                .onSuccess {
                    sessionStore.removeTunnel(id)
                    call.respond(HttpStatusCode.OK, "Tunnel $id stopped")
                }
                .onFailure { error ->
                    log.e(error) { "Failed to stop tunnel $id" }
                    call.respond(
                        HttpStatusCode.InternalServerError,
                        error.message ?: "Failed to stop tunnel $id due to internal error.",
                    )
                }
        }
    }

    // Applies new app rules to a running tunnel in place with no restart, so its connections stay
    // up except those of the apps that moved, which native enforcement closes
    post(Routes.Tunnels.APP_SPLIT_TEMPLATE) {
        autoTunnelSupervisor.tunnelActionMutex.withLock {
            val id =
                call.parameters["id"]?.toIntOrNull()
                    ?: return@post call.respond(HttpStatusCode.BadRequest, "Missing or invalid id")
            val request = call.receive<AppSplitRequest>()
            val running =
                backend.status.value.activeTunnels[id]?.tunnel as? RunningTunnel
                    ?: // Not running, so the next start carries the rules
                    return@post call.respond(HttpStatusCode.OK, "Tunnel $id is not running")
            log.i { "Updating app split for tunnel $id: ${request.appSplit?.mode ?: "off"}" }
            backend
                .updateTunnel(running.withAppSplit(request.appSplit?.toCore()))
                .onSuccess {
                    sessionStore.tunnel(id)?.let {
                        sessionStore.putTunnel(id, it.copy(appSplit = request.appSplit))
                    }
                    call.respond(HttpStatusCode.OK, "Tunnel $id app split updated")
                }
                .onFailure { error ->
                    log.e(error) { "Failed to update app split for tunnel $id" }
                    call.respond(
                        HttpStatusCode.InternalServerError,
                        error.message ?: "Failed to update app split for tunnel $id",
                    )
                }
        }
    }
}
