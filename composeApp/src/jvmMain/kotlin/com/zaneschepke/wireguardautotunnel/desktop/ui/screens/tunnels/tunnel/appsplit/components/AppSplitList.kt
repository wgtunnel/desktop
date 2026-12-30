package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.appsplit.components

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppSplitRules
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.app_split_applies_now
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.app_split_installed_apps
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.app_split_loading_apps
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.app_split_no_apps_match
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.app_split_not_installed
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.app_split_programs
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.select_apps_to_block
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.select_apps_to_exclude
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.select_apps_to_include
import com.zaneschepke.wireguardautotunnel.desktop.apps.InstalledApp
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.label.GroupLabel
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scroll.ScrollbarThickness
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scroll.appScrollbarStyle
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.AppSplitUiState
import org.jetbrains.compose.resources.stringResource

@Composable
fun AppSplitList(
    uiState: AppSplitUiState,
    onMode: (AppSplitRules.Mode) -> Unit,
    onToggle: (InstalledApp) -> Unit,
    onRemove: (AppIdentity) -> Unit,
    onRemoveMissing: (List<AppIdentity>) -> Unit,
    onAddProgram: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val searching = query.isNotBlank()
    val listing =
        (uiState.isBlockList || uiState.mode != AppSplitRules.Mode.OFF) && !uiState.unsupported

    val extras =
        remember(uiState.apps, uiState.catalog, uiState.catalogLoaded, uiState.missingFiles) {
            uiState.extras()
        }
    val programs =
        remember(extras, query) {
            extras.programs.filter {
                !searching || it.value.contains(query.trim(), ignoreCase = true)
            }
        }
    val missing =
        remember(extras, query) {
            extras.missing.filter {
                !searching || it.name.contains(query.trim(), ignoreCase = true)
            }
        }
    val apps =
        remember(uiState.catalog, query) {
            uiState.catalog.filter {
                !searching || it.name.contains(query.trim(), ignoreCase = true)
            }
        }

    val notice = notice(uiState)
    val listState = rememberLazyListState()
    val labelModifier = Modifier.padding(horizontal = 16.dp).padding(top = 8.dp)
    val textModifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    Box(modifier = modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(end = ScrollbarThickness),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            notice?.let { [icon, text] -> item(key = "notice") { Notice(icon, text) } }
            if (!uiState.unsupported && !uiState.isBlockList) {
                item(key = "mode") { SplitModeRow(uiState.mode, onMode) }
            }
            if (!uiState.unsupported && uiState.appliesNow && uiState.isDirty) {
                item(key = "applies") {
                    DescriptionText(
                        stringResource(Res.string.app_split_applies_now),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            }
            if (!listing) return@LazyColumn
            item(key = "search") {
                AppSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    label =
                        stringResource(
                            when {
                                uiState.isBlockList -> Res.string.select_apps_to_block
                                uiState.mode == AppSplitRules.Mode.INCLUDE ->
                                    Res.string.select_apps_to_include
                                else -> Res.string.select_apps_to_exclude
                            },
                        ),
                )
            }
            if (missing.isNotEmpty()) {
                item(key = "missing-label") {
                    GroupLabel(stringResource(Res.string.app_split_not_installed), labelModifier)
                }
                items(missing, key = { "missing-${it.key}" }) { app ->
                    MissingAppRow(app, onRemove = { onRemoveMissing(app.identities) })
                }
            }
            item(key = "programs-label") {
                GroupLabel(stringResource(Res.string.app_split_programs), labelModifier)
            }
            items(programs, key = { (val kind, val value) -> "program-$kind-$value" }) { identity ->
                ProgramRow(identity, onRemove = { onRemove(identity) })
            }
            if (!searching) {
                item(key = "add-program") { AddProgramRow(onAddProgram) }
            }
            item(key = "apps-label") {
                GroupLabel(stringResource(Res.string.app_split_installed_apps), labelModifier)
            }
            when {
                !uiState.catalogLoaded ->
                    item(key = "loading") {
                        DescriptionText(
                            stringResource(Res.string.app_split_loading_apps),
                            modifier = textModifier,
                        )
                    }
                searching && apps.isEmpty() && programs.isEmpty() && missing.isEmpty() ->
                    item(key = "empty") {
                        DescriptionText(
                            stringResource(Res.string.app_split_no_apps_match),
                            modifier = textModifier,
                        )
                    }
            }
            items(apps, key = { "app-${it.id}" }) { app ->
                InstalledAppRow(
                    app = app,
                    selected = uiState.isSelected(app),
                    onToggle = { onToggle(app) },
                )
            }
        }
        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(listState),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            style = appScrollbarStyle(),
        )
    }
}
