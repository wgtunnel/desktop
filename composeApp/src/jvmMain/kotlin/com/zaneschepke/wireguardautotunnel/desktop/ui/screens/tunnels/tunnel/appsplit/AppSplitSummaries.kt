package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.appsplit

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppSplitRules
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.all_apps_tunneled
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.apps_blocked_count
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.apps_bypassed_count
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.apps_tunneled_count
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.managed_globally
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.no_apps_blocked
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun appSplitSummary(rules: AppSplitRules, globalSplitEnabled: Boolean): String =
    when {
        globalSplitEnabled -> stringResource(Res.string.managed_globally)
        !rules.isActive -> stringResource(Res.string.all_apps_tunneled)
        rules.mode == AppSplitRules.Mode.INCLUDE ->
            pluralStringResource(Res.plurals.apps_tunneled_count, rules.appCount, rules.appCount)
        else ->
            pluralStringResource(Res.plurals.apps_bypassed_count, rules.appCount, rules.appCount)
    }

@Composable
fun blockedAppsSummary(apps: List<AppIdentity>): String {
    val count = apps.distinctBy { it.app ?: "${it.kind}:${it.value}" }.size
    return if (count == 0) stringResource(Res.string.no_apps_blocked)
    else pluralStringResource(Res.plurals.apps_blocked_count, count, count)
}
