package com.zaneschepke.wireguardautotunnel.client.orchestration

import co.touchlab.kermit.Logger
import com.zaneschepke.wireguardautotunnel.client.data.backup.DatabaseRestore
import com.zaneschepke.wireguardautotunnel.client.domain.repository.LockdownSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelRepository
import com.zaneschepke.wireguardautotunnel.client.service.BackendService
import com.zaneschepke.wireguardautotunnel.client.service.DaemonService
import com.zaneschepke.wireguardautotunnel.client.service.TunnelService
import java.io.File

/**
 * After a restore, we need to resync the daemon with settings that aren't already handled
 * elsewhere.
 *
 * Auto-tunnel, local networks, bootstrap DNS and local logging are pushed by their own coordinators
 * whenever the daemon connects.
 */
class RestoreResync(
    private val dbFile: File,
    private val backendService: BackendService,
    private val daemonService: DaemonService,
    private val tunnelService: TunnelService,
    private val lockdownRepository: LockdownSettingsRepository,
    private val tunnelRepository: TunnelRepository,
) {
    private val log = Logger.withTag("RestoreResync")

    val pending: Boolean
        get() = DatabaseRestore.resyncMarker(dbFile).exists()

    suspend fun run(): Result<Unit> = runCatching {
        // Tunnels were stopped before the restore. Anything still running came from the old
        // database, and its id can now name a different tunnel or none at all.
        val known = tunnelRepository.getAll().map { it.id }.toSet()
        val active = backendService.getStatus().getOrThrow().activeTunnels.map { it.id }
        active.filterNot(known::contains).forEach { id ->
            log.w { "Stopping tunnel $id, it isn't in the restored database" }
            tunnelService.stopTunnel(id).getOrThrow()
        }

        val lockdown = lockdownRepository.get()
        backendService
            .setKillSwitch(lockdown.enabled, lockdown.toDto().takeIf { lockdown.enabled })
            .getOrThrow()
        daemonService.setRestoreKillSwitch(lockdown.restoreOnBoot).getOrThrow()

        DatabaseRestore.resyncMarker(dbFile).delete()
        log.i {
            "Daemon matched to the restored settings, kill switch " +
                if (lockdown.enabled) "on" else "off"
        }
    }
}
