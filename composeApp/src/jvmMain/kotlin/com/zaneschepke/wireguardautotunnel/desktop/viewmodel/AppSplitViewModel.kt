package com.zaneschepke.wireguardautotunnel.desktop.viewmodel

import androidx.lifecycle.ViewModel
import co.touchlab.kermit.Logger
import com.dokar.sonner.ToastType
import com.zaneschepke.wireguardautotunnel.client.domain.enums.TunnelMode
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppSplitRules
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelConfig
import com.zaneschepke.wireguardautotunnel.client.domain.repository.GeneralSettingRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelRepository
import com.zaneschepke.wireguardautotunnel.client.service.BackendService
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.app_split_not_a_program
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.app_split_saved
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.app_split_saved_reconnect
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.app_split_script
import com.zaneschepke.wireguardautotunnel.desktop.apps.AppCatalog
import com.zaneschepke.wireguardautotunnel.desktop.apps.InstalledApp
import com.zaneschepke.wireguardautotunnel.desktop.apps.LinuxAppCatalog
import com.zaneschepke.wireguardautotunnel.desktop.apps.ProgramKind
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.AppSplitUiState
import com.zaneschepke.wireguardautotunnel.desktop.util.FileDialogs
import io.github.vinceglb.filekit.PlatformFile
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer

class AppSplitViewModel(
    private val tunnelRepository: TunnelRepository,
    private val settingsRepository: GeneralSettingRepository,
    private val backendService: BackendService,
    private val target: AppListTarget,
    private val catalogSource: AppCatalog? = AppCatalog.forCurrentPlatform(),
) : OrbitContainerHost<AppSplitUiState, AppSplitUiState, AppSideEffect>, ViewModel() {

    private val tunnelId: Long? = (target as? AppListTarget.Tunnel)?.id

    private val log = Logger.withTag("AppSplitViewModel")

    override val container =
        orbitContainer<AppSplitUiState, AppSideEffect>(
            AppSplitUiState(
                isGlobal = target == AppListTarget.GlobalSplit,
                isBlockList = target == AppListTarget.Blocked,
            ),
            buildSettings = { repeatOnSubscribedStopTimeout = 5000L },
        ) {
            intent {
                if (tunnelId == null) tunnelRepository.ensureGlobalConfigExists()
                val tunnel: Flow<TunnelConfig> =
                    if (tunnelId == null) tunnelRepository.globalTunnelFlow.filterNotNull()
                    else
                        tunnelRepository.flow.mapNotNull { all ->
                            all.firstOrNull { it.id == tunnelId }
                        }
                combine(
                        tunnel,
                        settingsRepository.flow,
                        // Without a daemon no tunnel runs, and its status never arrives
                        backendService
                            .statusFlow()
                            .map { s -> s.activeTunnels.map { it.id }.toSet() }
                            .onStart { emit(emptySet()) },
                    ) { config, settings, running ->
                        Triple(config, settings, running)
                    }
                    .collect { [config, settings, running] ->
                        // The block list is kept as excluded apps, so the picker works the same
                        val saved =
                            if (target == AppListTarget.Blocked)
                                AppSplitRules(AppSplitRules.Mode.EXCLUDE, settings.blockedApps)
                            else config.appSplit
                        reduce {
                            val keepEdits = state.isLoaded && state.isDirty
                            state.copy(
                                isLoaded = true,
                                tunnelId = config.id,
                                tunnelName = config.name,
                                saved = saved,
                                mode = if (keepEdits) state.mode else saved.mode,
                                apps =
                                    if (keepEdits) state.apps
                                    else attached(saved.apps, state.catalog),
                                globalSplitEnabled = settings.isGlobalSplitTunnelEnabled,
                                proxyMode = settings.selectableTunnelMode == TunnelMode.PROXY,
                                appliesNow =
                                    when (target) {
                                        AppListTarget.Blocked -> running.isNotEmpty()
                                        AppListTarget.GlobalSplit ->
                                            settings.isGlobalSplitTunnelEnabled &&
                                                running.isNotEmpty()
                                        is AppListTarget.Tunnel ->
                                            !settings.isGlobalSplitTunnelEnabled &&
                                                target.id in running
                                    },
                            )
                        }
                        val gone = missingFiles(state.apps)
                        reduce { state.copy(missingFiles = gone) }
                    }
            }
            intent {
                // Asked again once the daemon is up, if it wasn't when the screen opened
                val support =
                    backendService.getAppSplitSupport().getOrNull()
                        ?: run {
                            backendService.statusFlow().first()
                            backendService
                                .getAppSplitSupport()
                                .onFailure {
                                    log.w(it) { "Couldn't ask the daemon about app split support" }
                                }
                                .getOrNull()
                        }
                reduce { state.copy(support = support) }
            }
            intent {
                val catalog =
                    withContext(Dispatchers.IO) {
                        val source = catalogSource ?: return@withContext emptyList()
                        runCatching { source.load() }
                            .onFailure { log.e(it) { "Failed to list installed apps" } }
                            .getOrDefault(emptyList())
                    }
                reduce {
                    state.copy(
                        catalog = catalog,
                        catalogLoaded = true,
                        apps = attached(state.apps, catalog),
                    )
                }
            }
        }

    // A program added by file that a listed app also has becomes that app's, so it's counted and
    // shown as part of the app.
    private fun attached(apps: List<AppIdentity>, catalog: List<InstalledApp>): List<AppIdentity> {
        if (catalog.isEmpty()) return apps
        val byIdentity = catalog.flatMap { it.identities }.associateBy { it }
        return apps.map { byIdentity[it] ?: it }
    }

    private suspend fun missingFiles(apps: List<AppIdentity>): Set<String> =
        withContext(Dispatchers.IO) {
            apps
                .filter { it.app == null && it.kind == AppIdentity.EXECUTABLE }
                .map { it.value }
                .filterTo(mutableSetOf()) { !File(it).exists() }
        }

    fun onMode(mode: AppSplitRules.Mode) = intent { reduce { state.copy(mode = mode) } }

    fun onToggle(app: InstalledApp) = intent {
        reduce {
            val apps =
                if (state.isSelected(app)) state.apps - state.selectedOf(app).toSet()
                else state.apps + app.identities.filter { it !in state.apps }
            state.copy(apps = apps)
        }
    }

    fun onRemove(identity: AppIdentity) = intent {
        reduce { state.copy(apps = state.apps - identity) }
    }

    fun onRemoveMissing(identities: List<AppIdentity>) = intent {
        reduce { state.copy(apps = state.apps - identities.toSet()) }
    }

    fun onAddProgram() = intent {
        val picked: PlatformFile =
            FileDialogs.pickFile().getOrElse {
                postSideEffect(AppSideEffect.Toast(FileDialogs.failureMessage(), ToastType.Error))
                return@intent
            } ?: return@intent
        // Resolving links and reading the file's header both touch the disk
        val [file, kind] =
            withContext(Dispatchers.IO) {
                val file =
                    picked.file.let {
                        runCatching { it.toPath().toRealPath().toFile() }.getOrDefault(it)
                    }
                file to (catalogSource?.classify(file) ?: LinuxAppCatalog.classify(file))
            }
        when (kind) {
            ProgramKind.Native -> addProgram(file.path)
            ProgramKind.Interpreter -> reduce { state.copy(pendingInterpreter = file.path) }
            ProgramKind.Script ->
                postSideEffect(
                    AppSideEffect.Toast(
                        getString(Res.string.app_split_script, file.name),
                        ToastType.Error,
                    ),
                )
            ProgramKind.NotAProgram ->
                postSideEffect(
                    AppSideEffect.Toast(
                        getString(Res.string.app_split_not_a_program, file.name),
                        ToastType.Error,
                    ),
                )
        }
    }

    fun onConfirmInterpreter() = intent {
        val path = state.pendingInterpreter ?: return@intent
        reduce { state.copy(pendingInterpreter = null) }
        addProgram(path)
    }

    fun onDismissInterpreter() = intent { reduce { state.copy(pendingInterpreter = null) } }

    private fun addProgram(path: String) = intent {
        val identity = AppIdentity(AppIdentity.EXECUTABLE, path)
        reduce { if (identity in state.apps) state else state.copy(apps = state.apps + identity) }
    }

    fun save() = intent {
        val rules = AppSplitRules(state.mode, state.apps)
        if (target == AppListTarget.Blocked) settingsRepository.updateBlockedApps(state.apps)
        else tunnelRepository.updateAppSplit(state.tunnelId, rules)
        reduce { state.copy(saved = rules) }
        val message =
            if (state.appliesNow) Res.string.app_split_saved_reconnect
            else Res.string.app_split_saved
        postSideEffect(AppSideEffect.Toast(getString(message), ToastType.Success))
    }
}
