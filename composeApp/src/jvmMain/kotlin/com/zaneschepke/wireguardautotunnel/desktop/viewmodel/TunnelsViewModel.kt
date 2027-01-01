package com.zaneschepke.wireguardautotunnel.desktop.viewmodel

import androidx.lifecycle.ViewModel
import co.touchlab.kermit.Logger
import com.dokar.sonner.ToastType
import com.wgtunnel.parser.Config
import com.wgtunnel.parser.InterfaceSection
import com.wgtunnel.parser.PeerSection
import com.wgtunnel.parser.archive.ConfigArchive
import com.wgtunnel.parser.crypto.Key
import com.zaneschepke.wireguardautotunnel.client.domain.error.ClientException
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelConfig
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelGroup
import com.zaneschepke.wireguardautotunnel.client.domain.repository.DisplaySettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelGroupRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelRepository
import com.zaneschepke.wireguardautotunnel.client.orchestration.TunnelCoordinator
import com.zaneschepke.wireguardautotunnel.client.service.BackendService
import com.zaneschepke.wireguardautotunnel.client.service.PingService
import com.zaneschepke.wireguardautotunnel.client.service.TunnelImportService
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.export_cancelled
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.export_failed
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.exported_to_template
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.import_failed_more
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.import_failed_summary
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.import_problem_empty
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.import_problem_unreadable
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.import_problem_unsupported
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.new_tunnel_created
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.new_tunnel_name
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.no_tunnels_in_group
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.no_tunnels_selected
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.pinging_servers
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tunnel_name_empty
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tunnel_name_taken
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tunnel_not_found
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.unknown_error
import com.zaneschepke.wireguardautotunnel.core.helper.PermissionsHelper
import com.zaneschepke.wireguardautotunnel.desktop.ui.navigation.Route
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.DeleteIntent
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.ExportIntent
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.TunnelUiItem
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.TunnelsUiState
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.moveDisplayedRows
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.nextChildPosition
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.nextRootPosition
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.ungroupKeepingOrder
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.uniqueDisplayName
import com.zaneschepke.wireguardautotunnel.desktop.util.FileDialogs
import com.zaneschepke.wireguardautotunnel.desktop.util.FileUtils
import com.zaneschepke.wireguardautotunnel.desktop.util.ImportEntry
import com.zaneschepke.wireguardautotunnel.desktop.util.ImportProblem
import com.zaneschepke.wireguardautotunnel.desktop.util.RenameResult
import com.zaneschepke.wireguardautotunnel.desktop.util.asUserMessage
import com.zaneschepke.wireguardautotunnel.desktop.util.rename
import com.zaneschepke.wireguardautotunnel.desktop.util.toConfigErrorMessage
import io.github.vinceglb.filekit.name
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer

class TunnelsViewModel(
    private val tunnelRepository: TunnelRepository,
    private val displayRepository: DisplaySettingsRepository,
    private val tunnelGroupRepository: TunnelGroupRepository,
    private val tunnelCoordinator: TunnelCoordinator,
    private val tunnelImportService: TunnelImportService,
    private val backendService: BackendService,
    private val pingService: PingService,
) : OrbitContainerHost<TunnelsUiState, TunnelsUiState, AppSideEffect>, ViewModel() {

    override val container =
        orbitContainer<TunnelsUiState, AppSideEffect>(TunnelsUiState()) {
            intent { displayRepository.flow.collect { reduce { state.copy(display = it) } } }
            intent {
                tunnelRepository.userTunnelsFlow.collect { configs ->
                    reduce {
                        val currentItems = state.tunnelItems
                        val updatedItems = configs.map { config ->
                            val existingStatus =
                                currentItems.firstOrNull { it.config.id == config.id }?.status
                            TunnelUiItem(config = config, status = existingStatus)
                        }
                        state.copy(tunnelItems = updatedItems, isLoaded = true)
                    }
                }
            }

            intent {
                tunnelGroupRepository.flow.collect { groups ->
                    reduce { state.copy(groups = groups) }
                }
            }

            intent {
                backendService.statusFlow().collect { backendStatus ->
                    reduce {
                        val updatedItems =
                            state.tunnelItems.map { item ->
                                val newStatus =
                                    backendStatus.activeTunnels.firstOrNull {
                                        it.id == item.config.id
                                    }
                                item.copy(status = newStatus)
                            }
                        val anyRunning = updatedItems.any { it.isRunning }
                        state.copy(
                            tunnelItems = updatedItems,
                            hasBackendStatus = true,
                            pingLatencies = if (anyRunning) emptyMap() else state.pingLatencies,
                        )
                    }
                }
            }
        }

    fun onItemsReordered(fromIndex: Int, toIndex: Int) = intent {
        (val groups = first, val tunnels = second) =
            moveDisplayedRows(
                state.groups,
                state.tunnelItems.map { it.config },
                fromIndex,
                toIndex,
                state.rows,
            ) ?: return@intent
        val statusById =
            state.tunnelItems.associate { (val config, val status) -> config.id to status }
        reduce {
            state.copy(
                groups = groups,
                tunnelItems = tunnels.map { config -> TunnelUiItem(config, statusById[config.id]) },
            )
        }
    }

    fun onPersistReorder() = intent {
        val persisted = tunnelRepository.getAll().associateBy { it.id }
        val changedTunnels =
            state.tunnelItems
                .map { it.config }
                .filter { (val id, val position, val groupId) ->
                    val existing = persisted[id]
                    existing == null || existing.position != position || existing.groupId != groupId
                }
        if (changedTunnels.isNotEmpty()) tunnelRepository.updateAll(changedTunnels)
        tunnelGroupRepository.saveAll(state.groups)
    }

    fun onStartTunnel(id: Long) = intent {
        val tunnel =
            tunnelRepository.getById(id)
                ?: run {
                    postSideEffect(
                        AppSideEffect.Toast(
                            getString(Res.string.tunnel_not_found),
                            ToastType.Error,
                        ),
                    )
                    return@intent
                }
        tunnelCoordinator.startTunnel(tunnel).onFailure {
            val message = (it as? ClientException).asUserMessage()
            postSideEffect(AppSideEffect.Toast(message, ToastType.Error))
        }
    }

    // Pings each tunnel's first server. Only while no tunnel runs, or pings would go through it
    fun onPingServers() = intent {
        if (state.isPinging || state.hasRunningTunnel) return@intent
        reduce { state.copy(isPinging = true) }
        postSideEffect(AppSideEffect.Toast(getString(Res.string.pinging_servers), ToastType.Info))
        val hostsById =
            withContext(Dispatchers.Default) {
                state.tunnelItems.associate { item ->
                    item.config.id to
                        runCatching { item.config.asConfig().peers.firstOrNull()?.host }.getOrNull()
                }
            }
        pingService
            .ping(hostsById.values.filterNotNull())
            .onSuccess { latencies ->
                reduce {
                    if (state.hasRunningTunnel) state.copy(isPinging = false)
                    else
                        state.copy(
                            isPinging = false,
                            pingLatencies = hostsById.mapValues { [_, host] -> latencies[host] },
                        )
                }
            }
            .onFailure {
                reduce { state.copy(isPinging = false) }
                val message = (it as? ClientException).asUserMessage()
                postSideEffect(AppSideEffect.Toast(message, ToastType.Error))
            }
    }

    fun onStopTunnel(id: Long) = intent {
        tunnelCoordinator.stopTunnel(id).onFailure {
            val message = (it as? ClientException).asUserMessage()
            postSideEffect(AppSideEffect.Toast(message, ToastType.Error))
        }
    }

    fun onSelectTunnel(tunnel: TunnelConfig) = intent {
        reduce {
            state.copy(selectedTunnels = state.selectedTunnels.plus(tunnel), isSelectionMode = true)
        }
    }

    fun onDeselectTunnel(tunnel: TunnelConfig) = intent {
        val selected = state.selectedTunnels.minus(tunnel)
        reduce { state.copy(selectedTunnels = selected, isSelectionMode = selected.isNotEmpty()) }
    }

    fun onClearSelectionMode() = intent {
        reduce { state.copy(selectedTunnels = emptyList(), isSelectionMode = false) }
    }

    // Each config is checked on its own so one bad file doesn't stop the rest
    fun onImport(entries: List<ImportEntry>) = intent {
        val configs = mutableMapOf<String, String?>()
        val failures = mutableListOf<String>()
        for (entry in entries) {
            when (entry) {
                is ImportEntry.Failed -> failures += "${entry.label}: ${entry.problem.message()}"
                is ImportEntry.Config ->
                    runCatching { TunnelConfig.fromQuickString(entry.content, entry.name) }
                        .onSuccess { configs[entry.content] = entry.name }
                        .onFailure {
                            Logger.w(it) { "Not importing ${entry.label}: invalid config" }
                            failures += "${entry.label}: ${it.toConfigErrorMessage()}"
                        }
            }
        }
        if (configs.isNotEmpty()) {
            tunnelImportService.import(configs).onFailure {
                postSideEffect(AppSideEffect.Toast(it.toConfigErrorMessage(), ToastType.Error))
                return@intent
            }
        }
        if (failures.isEmpty()) return@intent
        val shown = failures.take(MAX_LISTED_FAILURES)
        val more = failures.size - shown.size
        val message = buildString {
            append(getPluralString(Res.plurals.import_failed_summary, failures.size, failures.size))
            shown.forEach { append("\n").append(it) }
            if (more > 0) append("\n").append(getString(Res.string.import_failed_more, more))
        }
        val type = if (configs.isEmpty()) ToastType.Error else ToastType.Warning
        // Kept up until dismissed, as it's a list to read
        postSideEffect(AppSideEffect.Toast(message, type, id = IMPORT_FAILURES_TOAST_ID))
    }

    // Real keys, placeholder server details on a documentation address that can't connect
    fun onCreateFromScratch() = intent {
        val privateKey = Key.generatePrivateKey().toBase64()
        val config =
            Config(
                `interface` =
                    InterfaceSection(
                        privateKey = privateKey,
                        address = "10.0.0.2/32",
                        dns = "1.1.1.1",
                    ),
                peers =
                    listOf(
                        PeerSection(
                            publicKey = Key.generatePrivateKey().toBase64(),
                            endpoint = "192.0.2.1:51820",
                            allowedIPs = "0.0.0.0/0, ::/0",
                        ),
                    ),
            )
        val name =
            uniqueDisplayName(
                getString(Res.string.new_tunnel_name),
                tunnelRepository.getAll().map { it.name },
                TunnelConfig.DEFAULT_TUNNEL_NAME,
            )
        tunnelImportService.import(config.asQuickString(), name).onFailure {
            postSideEffect(AppSideEffect.Toast(it.toConfigErrorMessage(), ToastType.Error))
            return@intent
        }
        val tunnel = tunnelRepository.getTunnelByName(name) ?: return@intent
        postSideEffect(AppSideEffect.Navigate(Route.Tunnel(tunnel.id)))
        postSideEffect(AppSideEffect.Navigate(Route.Config(tunnel.id)))
        postSideEffect(
            AppSideEffect.Toast(
                getString(Res.string.new_tunnel_created),
                ToastType.Info,
                id = "new-tunnel-${tunnel.id}",
            ),
        )
    }

    private suspend fun ImportProblem.message(): String =
        getString(
            when (this) {
                ImportProblem.UNREADABLE -> Res.string.import_problem_unreadable
                ImportProblem.UNSUPPORTED_TYPE -> Res.string.import_problem_unsupported
                ImportProblem.EMPTY -> Res.string.import_problem_empty
            },
        )

    fun onExportIntent(intent: ExportIntent) = intent {
        val [fileResult, bytes] =
            when (intent) {
                ExportIntent.Selected -> {
                    if (state.selectedTunnels.isEmpty()) {
                        postSideEffect(
                            AppSideEffect.Toast(
                                getString(Res.string.no_tunnels_selected),
                                ToastType.Warning,
                            ),
                        )
                        return@intent
                    }
                    val zipBytes =
                        FileUtils.createZipArchive(
                            state.selectedTunnels.map {
                                ConfigArchive.Entry(it.name, it.exportQuickConfig())
                            },
                        )
                    FileDialogs.saveFile("tunnels", FileUtils.ZIP_FILE_EXTENSION) to zipBytes
                }
                is ExportIntent.Tunnel -> {
                    FileDialogs.saveFile(intent.tunnel.name, FileUtils.CONF_FILE_EXTENSION) to
                        ConfigArchive.withNameComment(
                                intent.tunnel.exportQuickConfig(),
                                intent.tunnel.name,
                            )
                            .toByteArray()
                }
                is ExportIntent.Group -> {
                    val children =
                        state.tunnelItems.map { it.config }.filter { it.groupId == intent.group.id }
                    if (children.isEmpty()) {
                        postSideEffect(
                            AppSideEffect.Toast(
                                getString(Res.string.no_tunnels_in_group),
                                ToastType.Warning,
                            ),
                        )
                        return@intent
                    }
                    FileDialogs.saveFile(intent.group.name, FileUtils.ZIP_FILE_EXTENSION) to
                        FileUtils.createZipArchive(
                            children.map { ConfigArchive.Entry(it.name, it.exportQuickConfig()) },
                        )
                }
            }

        val file = fileResult.getOrElse {
            postSideEffect(AppSideEffect.Toast(FileDialogs.failureMessage(), ToastType.Error))
            return@intent
        }
        try {
            if (file != null) {
                PermissionsHelper.writeOwnerOnly(file.file.toPath(), bytes)
                postSideEffect(
                    AppSideEffect.Toast(
                        getString(Res.string.exported_to_template, file.name),
                        ToastType.Success,
                    ),
                )
            } else {
                postSideEffect(
                    AppSideEffect.Toast(getString(Res.string.export_cancelled), ToastType.Info),
                )
            }
        } catch (e: Exception) {
            postSideEffect(
                AppSideEffect.Toast(
                    getString(
                        Res.string.export_failed,
                        e.message ?: getString(Res.string.unknown_error),
                    ),
                    ToastType.Error,
                ),
            )
        }
        reduce { state.copy(selectedTunnels = emptyList(), isSelectionMode = false) }
    }

    fun onSelectAll() = intent {
        reduce {
            state.copy(
                isSelectionMode = true,
                selectedTunnels = state.tunnelItems.map { it.config },
            )
        }
    }

    fun onDelete(intent: DeleteIntent) = intent {
        when (intent) {
            DeleteIntent.Selected -> {
                tunnelRepository.delete(state.selectedTunnels.map { it.id })
                reduce { state.copy(selectedTunnels = emptyList(), isSelectionMode = false) }
            }
            is DeleteIntent.Tunnel -> {
                tunnelRepository.delete(intent.tunnel.id)
            }
            is DeleteIntent.Group -> {
                val tunnels = state.tunnelItems.map { it.config }
                val [groups, updated] = ungroupKeepingOrder(state.groups, tunnels, intent.group.id)
                val before = tunnels.associateBy { it.id }
                val changedTunnels = updated.filter { (val id, val position, val groupId) ->
                    val existing = before[id]
                    existing == null || existing.position != position || existing.groupId != groupId
                }
                if (changedTunnels.isNotEmpty()) tunnelRepository.updateAll(changedTunnels)
                tunnelGroupRepository.saveAll(groups)
                tunnelGroupRepository.delete(intent.group.id)
            }
            is DeleteIntent.GroupAndTunnels -> {
                val childIds =
                    state.tunnelItems
                        .map { it.config }
                        .filter { it.groupId == intent.group.id }
                        .map { it.id }
                if (childIds.isNotEmpty()) tunnelRepository.delete(childIds)
                tunnelGroupRepository.delete(intent.group.id)
                val remaining = state.selectedTunnels.filter { it.id !in childIds }
                reduce {
                    state.copy(
                        selectedTunnels = remaining,
                        isSelectionMode = remaining.isNotEmpty(),
                    )
                }
            }
        }
    }

    fun onRenameTunnel(id: Long, name: String) = intent {
        val message =
            when (val result = tunnelRepository.rename(id, name)) {
                is RenameResult.Renamed -> return@intent
                RenameResult.Empty -> getString(Res.string.tunnel_name_empty)
                is RenameResult.Taken -> getString(Res.string.tunnel_name_taken, result.name)
            }
        postSideEffect(AppSideEffect.Toast(message, ToastType.Error))
    }

    fun onRenameGroup(group: TunnelGroup, name: String) = intent {
        val unique =
            uniqueDisplayName(
                name,
                state.groups.filter { it.id != group.id }.map { it.name },
                "Group",
            )
        tunnelGroupRepository.save(group.copy(name = unique))
    }

    fun onToggleGroupExpanded(group: TunnelGroup) = intent {
        tunnelGroupRepository.setExpanded(group.id, !group.expanded)
    }

    fun onCreateGroupAndMove(name: String, tunnels: List<TunnelConfig>) = intent {
        if (tunnels.isEmpty()) return@intent
        val unique = uniqueDisplayName(name, state.groups.map { it.name }, "Group")
        val groupId =
            tunnelGroupRepository.save(
                TunnelGroup(
                    name = unique,
                    position = nextRootPosition(state.groups, state.tunnelItems.map { it.config }),
                    expanded = true,
                ),
            )
        onMoveToGroup(groupId, tunnels)
    }

    fun onSelectTunnels(tunnels: List<TunnelConfig>) = intent {
        reduce { state.copy(selectedTunnels = tunnels, isSelectionMode = tunnels.isNotEmpty()) }
    }

    fun onMoveToGroup(groupId: Long, tunnels: List<TunnelConfig>) = intent {
        if (tunnels.isEmpty()) return@intent
        val all = state.tunnelItems.map { it.config }
        var next = nextChildPosition(all, groupId)
        val ids = tunnels.map { it.id }.toSet()
        tunnelRepository.updateAll(
            all.filter { it.id in ids }.map { it.copy(groupId = groupId, position = next++) },
        )
        reduce { state.copy(selectedTunnels = emptyList(), isSelectionMode = false) }
    }

    fun onUngroupTunnels(tunnels: List<TunnelConfig>) = intent {
        val grouped = tunnels.filter { it.groupId != null }
        if (grouped.isEmpty()) return@intent
        val all = state.tunnelItems.map { it.config }
        var next = nextRootPosition(state.groups, all)
        val ids = grouped.map { it.id }.toSet()
        tunnelRepository.updateAll(
            all.filter { it.id in ids }.map { it.copy(groupId = null, position = next++) },
        )
        reduce { state.copy(selectedTunnels = emptyList(), isSelectionMode = false) }
    }

    private companion object {
        const val MAX_LISTED_FAILURES = 5
        const val IMPORT_FAILURES_TOAST_ID = "import-failures"
    }
}
