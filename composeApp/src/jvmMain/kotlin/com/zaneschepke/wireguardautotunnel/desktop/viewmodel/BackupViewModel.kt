package com.zaneschepke.wireguardautotunnel.desktop.viewmodel

import androidx.lifecycle.ViewModel
import co.touchlab.kermit.Logger
import com.dokar.sonner.ToastType
import com.wgtunnel.backup.BackupArchive
import com.zaneschepke.wireguardautotunnel.client.data.backup.BackupOs
import com.zaneschepke.wireguardautotunnel.client.data.backup.DatabaseBackup
import com.zaneschepke.wireguardautotunnel.client.data.backup.RestoreStage
import com.zaneschepke.wireguardautotunnel.client.domain.repository.ClientCacheRepository
import com.zaneschepke.wireguardautotunnel.client.orchestration.AutoTunnelCoordinator
import com.zaneschepke.wireguardautotunnel.client.orchestration.TunnelCoordinator
import com.zaneschepke.wireguardautotunnel.client.service.BackendService
import com.zaneschepke.wireguardautotunnel.client.service.DaemonService
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.backup_failed
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.backup_saved_template
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.export_cancelled
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.restore_failed
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.restore_failed_daemon
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.restore_failed_invalid_file
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.restore_failed_newer_version
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.restore_failed_stop_tunnels
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.restore_failed_wrong_platform
import com.zaneschepke.wireguardautotunnel.core.helper.PermissionsHelper
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import com.zaneschepke.wireguardautotunnel.desktop.update.AppRelauncher
import com.zaneschepke.wireguardautotunnel.desktop.util.FileDialogs
import com.zaneschepke.wireguardautotunnel.desktop.util.FileUtils
import com.zaneschepke.wireguardautotunnel.desktop.util.runSuspendCatching
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.size
import java.io.ByteArrayOutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.coroutines.cancellation.CancellationException
import kotlin.system.exitProcess
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.syntax.Syntax
import org.orbitmvi.orbit.viewmodel.orbitContainer

sealed interface BackupDialog {
    data object None : BackupDialog

    data object Backup : BackupDialog

    class Restore(
        val bytes: ByteArray,
        val name: String,
        val encrypted: Boolean,
        val otherOs: String? = null,
    ) : BackupDialog

    data object RestoreReady : BackupDialog
}

data class BackupUiState(
    val dialog: BackupDialog = BackupDialog.None,
    val busy: Boolean = false,
    val wrongPassword: Boolean = false,
)

class BackupViewModel(
    private val databaseBackup: DatabaseBackup,
    private val tunnelCoordinator: TunnelCoordinator,
    private val autoTunnelCoordinator: AutoTunnelCoordinator,
    private val daemonService: DaemonService,
    private val backendService: BackendService,
    private val clientCacheRepository: ClientCacheRepository,
) : OrbitContainerHost<BackupUiState, BackupUiState, AppSideEffect>, ViewModel() {
    private val log = Logger.withTag("BackupViewModel")

    override val container = orbitContainer<BackupUiState, AppSideEffect>(BackupUiState())

    fun showBackup() = intent { reduce { state.copy(dialog = BackupDialog.Backup) } }

    fun dismiss() = intent {
        // Using the app now would change a database that is about to be replaced
        if (state.busy || state.dialog == BackupDialog.RestoreReady) return@intent
        reduce { BackupUiState() }
    }

    fun backup(password: String?) = intent {
        reduce { state.copy(busy = true) }
        val stamp = LocalDateTime.now().format(FILE_TIME)
        val handle =
            FileDialogs.saveFile("wgtunnel_backup_$stamp", FileUtils.ZIP_FILE_EXTENSION).getOrElse {
                reduce { BackupUiState() }
                postSideEffect(AppSideEffect.Toast(FileDialogs.failureMessage(), ToastType.Error))
                return@intent
            }
        if (handle == null) {
            reduce { state.copy(busy = false) }
            postSideEffect(
                AppSideEffect.Toast(getString(Res.string.export_cancelled), ToastType.Info),
            )
            return@intent
        }
        runSuspendCatching {
            val out = ByteArrayOutputStream()
            databaseBackup.write(out, password)
            PermissionsHelper.writeOwnerOnly(handle.file.toPath(), out.toByteArray())
        }
            .onSuccess {
                reduce { BackupUiState() }
                postSideEffect(
                    AppSideEffect.Toast(
                        getString(Res.string.backup_saved_template, handle.name),
                        ToastType.Success,
                    ),
                )
            }
            .onFailure {
                log.e(it) { "Backup failed" }
                reduce { state.copy(busy = false) }
                postSideEffect(
                    AppSideEffect.Toast(getString(Res.string.backup_failed), ToastType.Error),
                )
            }
    }

    fun pickRestoreFile() = intent {
        val file =
            FileDialogs.pickFile(
                    FileKitType.File(extensions = listOf(FileUtils.ZIP_FILE_EXTENSION)),
                )
                .getOrElse {
                    postSideEffect(
                        AppSideEffect.Toast(FileDialogs.failureMessage(), ToastType.Error),
                    )
                    return@intent
                } ?: return@intent
        if (file.size() > BackupArchive.MAX_BACKUP_BYTES) {
            fail(Res.string.restore_failed_invalid_file)
            return@intent
        }
        val bytes = runSuspendCatching { file.readBytes() }.getOrNull()
        if (bytes == null) {
            fail(Res.string.restore_failed)
            return@intent
        }
        reduce {
            BackupUiState(
                dialog =
                    BackupDialog.Restore(
                        bytes,
                        file.name,
                        BackupArchive.isEncrypted(bytes, file.name),
                        // Read without the password, only to warn; the restore decides again
                        // from the authenticated manifest
                        BackupArchive.peekManifest(bytes, file.name)
                            ?.takeIf {
                                it.platform == BackupArchive.PLATFORM_DESKTOP &&
                                    !BackupOs.appRulesApply(it.os)
                            }
                            ?.let { it.os.orEmpty() },
                    ),
            )
        }
    }

    fun restore(password: String?) = intent {
        val dialog = state.dialog as? BackupDialog.Restore ?: return@intent
        // Without the daemon there is no way to stop its tunnels or know they're stopped
        if (!daemonService.alive()) return@intent fail(Res.string.restore_failed_daemon)
        reduce { state.copy(busy = true, wrongPassword = false) }
        when (databaseBackup.stage(dialog.bytes, dialog.name, password)) {
            RestoreStage.Staged -> Unit
            RestoreStage.WrongPassword -> {
                reduce { state.copy(busy = false, wrongPassword = true) }
                return@intent
            }
            RestoreStage.InvalidFile -> return@intent fail(Res.string.restore_failed_invalid_file)
            RestoreStage.NewerVersion -> return@intent fail(Res.string.restore_failed_newer_version)
            RestoreStage.WrongPlatform ->
                return@intent fail(Res.string.restore_failed_wrong_platform)
            RestoreStage.Failed -> return@intent fail(Res.string.restore_failed)
        }
        // Auto-tunnel would start a tunnel from the old settings before the restart
        val stopped =
            try {
                runSuspendCatching {
                    autoTunnelCoordinator.pause().getOrThrow()
                    tunnelCoordinator.stopActiveTunnels().getOrThrow()
                    // Stopping reports success even when a stop failed, so we check what is still
                    // running
                    val running = backendService.getStatus().getOrThrow().activeTunnels
                    check(running.isEmpty()) { "${running.size} tunnels still running" }
                }
            } catch (e: CancellationException) {
                // Leaving the screen mid-stop would otherwise leave auto-tunnel paused
                withContext(NonCancellable) { cancelRestore() }
                throw e
            }
        if (stopped.isFailure) {
            log.e(stopped.exceptionOrNull()) { "Stopping tunnels for the restore failed" }
            cancelRestore()
            fail(Res.string.restore_failed_stop_tunnels)
            return@intent
        }
        // The id would name a different tunnel, or none, in the restored database
        runSuspendCatching { clientCacheRepository.clearLastStartedTunnelId() }
            .onFailure { log.w(it) { "Could not clear the last started tunnel" } }
        if (AppRelauncher.canRelaunch()) AppRelauncher.relaunch()
        // Only reached when the relaunch couldn't start, the restore applies on the next start
        reduce { BackupUiState(dialog = BackupDialog.RestoreReady) }
    }

    fun quitToFinishRestore() {
        exitProcess(0)
    }

    private suspend fun cancelRestore() {
        databaseBackup.cancelStaged()
        autoTunnelCoordinator.resume()
    }

    private suspend fun Syntax<BackupUiState, AppSideEffect>.fail(
        message: StringResource,
    ) {
        reduce { BackupUiState() }
        postSideEffect(AppSideEffect.Toast(getString(message), ToastType.Error))
    }

    private companion object {
        val FILE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm")
    }
}
