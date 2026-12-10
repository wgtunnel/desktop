package com.zaneschepke.wireguardautotunnel.daemon.routes

import co.touchlab.kermit.Logger
import com.wgtunnel.backend.Backend
import com.wgtunnel.backend.system.DesktopFirewall
import com.zaneschepke.wireguardautotunnel.core.ipc.Routes
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AutoTunnelConfigDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.DaemonInfoDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.FlagRequest
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.WifiSsidReport
import com.zaneschepke.wireguardautotunnel.core.wifi.WifiAuthorization
import com.zaneschepke.wireguardautotunnel.daemon.BuildConfig
import com.zaneschepke.wireguardautotunnel.daemon.autotunnel.AutoTunnelSupervisor
import com.zaneschepke.wireguardautotunnel.daemon.data.DaemonCacheRepository
import com.zaneschepke.wireguardautotunnel.daemon.data.DaemonSessionStore
import com.zaneschepke.wireguardautotunnel.daemon.log.DaemonLogService
import com.zaneschepke.wireguardautotunnel.daemon.tunnel.DesktopNetworkMonitor
import io.ktor.http.*
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondFile
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.Frame
import java.io.File
import kotlinx.coroutines.awaitCancellation

private val log = Logger.withTag("DaemonRoutes")

fun Route.daemonRoutes(
    daemonCacheRepository: DaemonCacheRepository,
    autoTunnelSupervisor: AutoTunnelSupervisor,
    daemonLogService: DaemonLogService,
    sessionStore: DaemonSessionStore,
    backend: Backend,
    networkMonitor: DesktopNetworkMonitor? = null,
    restart: (() -> Unit)? = null,
) {
    get(Routes.DAEMON_STATUS) { call.response.status(HttpStatusCode.OK) }
    webSocket(Routes.DAEMON_STATUS_WS) {
        // Lets the client detect a stale daemon still running after a binary swap it didn't
        // restart for
        sendSerialized(
            DaemonInfoDto(version = BuildConfig.APP_VERSION, canRestart = restart != null),
        )
        try {
            awaitCancellation()
        } finally {}
    }

    // Before the app unregisters the daemon, so nothing outlives it like tunnels, kill switch,
    // rules, and the saved session with its keys.
    post(Routes.DAEMON_RESET) {
        autoTunnelSupervisor.updatePlan(AutoTunnelConfigDto())
        backend.stopAllActiveTunnels()
        backend.disableKillSwitch()
        daemonCacheRepository.updateKillSwitchEnabled(false)
        val purged = DesktopFirewall.purge()
        sessionStore.clear()
        log.i { "Daemon state reset (firewall purged=$purged)" }
        call.respond(
            if (purged) HttpStatusCode.OK else HttpStatusCode.InternalServerError,
            "Daemon state reset",
        )
    }

    post(Routes.DAEMON_RESTART) {
        if (restart == null) {
            call.respond(HttpStatusCode.Conflict, "No service manager to relaunch the daemon")
            return@post
        }
        call.respond(HttpStatusCode.Accepted, "Restarting")
        restart()
    }

    put(Routes.DAEMON_RESTORE_KILL_SWITCH) {
        val request = call.receive<FlagRequest>()
        log.d { "Updating restore kill switch to ${request.value}" }
        daemonCacheRepository.updateKillSwitchRestore(request.value)
        if (!DesktopFirewall.setAcrossReboot(request.value)) {
            log.w { "Couldn't update kill switch rules for restore on boot" }
        }
        log.d { "Successfully updated restore kill switch to ${request.value}" }
        call.respond(HttpStatusCode.OK, "Kill switch restore updated to ${request.value}")
    }

    put(Routes.DAEMON_AUTO_TUNNEL_PLAN) {
        val plan = call.receive<AutoTunnelConfigDto>()
        log.d { "Updating auto-tunnel plan enabled=${plan.enabled} tunnels=${plan.tunnels.size}" }
        autoTunnelSupervisor.updatePlan(plan)
        sessionStore.setAutoTunnelPlan(plan)
        call.respond(HttpStatusCode.OK, "Auto-tunnel plan updated")
    }

    get(Routes.DAEMON_AUTO_TUNNEL_STATUS) {
        call.respond(HttpStatusCode.OK, autoTunnelSupervisor.status)
    }

    webSocket(Routes.DAEMON_AUTO_TUNNEL_STATUS_WS) {
        try {
            autoTunnelSupervisor.statusFlow.collect { sendSerialized(it) }
        } finally {}
    }

    post(Routes.DAEMON_AUTO_TUNNEL_OVERRIDE) {
        autoTunnelSupervisor.notifyUserOverride()
        call.respond(HttpStatusCode.OK, "Auto-tunnel user override recorded")
    }

    post(Routes.DAEMON_WIFI_SSID) {
        val report = call.receive<WifiSsidReport>()
        val ssid = report.ssid
        val authorization = WifiAuthorization.fromCode(report.authorization)
        log.d {
            when {
                !authorization.granted -> "Wi-Fi helper is not authorized (${authorization.code})"
                ssid == null -> "Recorded Wi-Fi helper authorization"
                ssid.isBlank() -> "Cleared observed Wi-Fi name"
                else -> "Recorded observed Wi-Fi name"
            }
        }
        networkMonitor?.setHelperAuthorization(authorization.code)
        when {
            !authorization.granted -> networkMonitor?.setObservedSsid("")
            ssid != null -> networkMonitor?.setObservedSsid(ssid)
        }
        call.respond(HttpStatusCode.OK, "Wi-Fi name recorded")
    }

    webSocket(Routes.DAEMON_WIFI_UNDERLAY_WS) {
        val requests = networkMonitor?.wifiReadRequests
        try {
            if (requests == null) {
                awaitCancellation()
            } else {
                requests.collect { send(Frame.Text(Routes.WIFI_UNDERLAY_READ)) }
            }
        } finally {}
    }

    put(Routes.DAEMON_LOGS_ENABLED) {
        val request = call.receive<FlagRequest>()
        daemonLogService.setEnabled(request.value)
        call.respond(HttpStatusCode.OK, "Local logging ${request.value}")
    }

    webSocket(Routes.DAEMON_LOGS_WS) {
        try {
            daemonLogService.messages.collect { sendSerialized(it) }
        } finally {}
    }

    post(Routes.DAEMON_LOGS_CLEAR) {
        daemonLogService.clear()
        call.respond(HttpStatusCode.OK, "Logs cleared")
    }

    get(Routes.DAEMON_LOGS_ZIP) {
        val zip = File.createTempFile("wgtunnel-daemon-logs", ".zip")
        try {
            daemonLogService.zipTo(zip)
            call.respondFile(zip)
        } finally {
            zip.delete()
        }
    }
}
