package com.zaneschepke.wireguardautotunnel.desktop.update

import com.zaneschepke.wireguardautotunnel.composeApp.BuildConfig
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.update_check_failed
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.update_download_failed
import com.zaneschepke.wireguardautotunnel.core.profile.AppVariant
import dev.nucleusframework.core.runtime.ExecutableRuntime
import dev.nucleusframework.updater.NucleusUpdater
import dev.nucleusframework.updater.UpdateInfo
import dev.nucleusframework.updater.UpdateResult
import dev.nucleusframework.updater.provider.GitHubProvider
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.jetbrains.compose.resources.getString

class AppUpdater(
    private val updater: NucleusUpdater = NucleusUpdater {
        currentVersion = BuildConfig.APP_VERSION
        provider = GitHubProvider(owner = "wgtunnel", repo = "desktop")
        channel = AppVariant.current.updateChannel
        allowPrerelease = AppVariant.current == AppVariant.BETA
        // Installed debug and update-testing builds accept a feed or simulation at launch
        allowLaunchOverrides = AppVariant.current == AppVariant.DEBUG || BuildConfig.UPDATE_TESTING
    },
) {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    fun isSupported(): Boolean =
        updater.isUpdateSupported() && (updater.simulation != null || !ExecutableRuntime.isPacman())

    // silent is for the automatic background check at app startup
    suspend fun check(silent: Boolean = false): UpdateResult {
        if (!isSupported()) return UpdateResult.NotAvailable
        _state.value = UpdateState.Checking
        val result = updater.checkForUpdates()
        _state.value =
            when (result) {
                is UpdateResult.Available -> UpdateState.Available(result.info, result.level)
                UpdateResult.NotAvailable -> UpdateState.Idle
                is UpdateResult.Error ->
                    if (silent) UpdateState.Idle
                    else
                        UpdateState.Failed(
                            result.exception.message ?: getString(Res.string.update_check_failed),
                        )
            }
        return result
    }

    suspend fun download(info: UpdateInfo) {
        _state.value = UpdateState.Downloading(0L, info.currentFile.size, 0.0, false)
        var lastEmitMs = 0L
        runCatching {
            updater.downloadUpdate(info).collect { progress ->
                val file = progress.file
                if (file != null) {
                    _state.value = UpdateState.ReadyToInstall(info.version, file)
                    return@collect
                }
                val now = System.currentTimeMillis()
                if (now - lastEmitMs < PROGRESS_SAMPLE_MS) return@collect
                lastEmitMs = now
                _state.value =
                    UpdateState.Downloading(
                        progress.bytesDownloaded,
                        progress.totalBytes,
                        progress.percent,
                        progress.isDifferential,
                    )
            }
        }
            .onFailure {
                _state.value = UpdateState.Failed(getString(Res.string.update_download_failed))
            }
    }

    fun install(file: File) {
        _state.value = UpdateState.Installing
        updater.installAndRestart(file)
    }

    private companion object {
        const val PROGRESS_SAMPLE_MS = 150L
    }
}
