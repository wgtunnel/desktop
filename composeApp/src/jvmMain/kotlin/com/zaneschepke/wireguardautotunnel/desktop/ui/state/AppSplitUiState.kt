package com.zaneschepke.wireguardautotunnel.desktop.ui.state

import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppSplitRules
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppSplitSupportDto
import com.zaneschepke.wireguardautotunnel.desktop.apps.InstalledApp
import com.zaneschepke.wireguardautotunnel.desktop.apps.WindowsAppCatalog

data class AppSplitUiState(
    val isLoaded: Boolean = false,
    val isGlobal: Boolean = false,
    val isBlockList: Boolean = false,
    val tunnelId: Long = 0,
    val tunnelName: String = "",
    val saved: AppSplitRules = AppSplitRules.Off,
    val mode: AppSplitRules.Mode = AppSplitRules.Mode.OFF,
    val apps: List<AppIdentity> = emptyList(),
    val catalog: List<InstalledApp> = emptyList(),
    val catalogLoaded: Boolean = false,
    // Null until the daemon answers, or when it can't be asked
    val support: AppSplitSupportDto? = null,
    val globalSplitEnabled: Boolean = false,
    val proxyMode: Boolean = false,
    // Whether saving changes what a running tunnel enforces right away
    val appliesNow: Boolean = false,
    val pendingInterpreter: String? = null,
    // Programs added by file whose file is gone, checked off the UI thread
    val missingFiles: Set<String> = emptySet(),
) {
    val isDirty: Boolean
        get() = mode != saved.mode || apps != saved.apps

    /** This tunnel's list is kept but unused while the global list applies. */
    val managedGlobally: Boolean
        get() = !isGlobal && !isBlockList && globalSplitEnabled

    val unsupported: Boolean
        get() = support?.supported == false

    fun selectedOf(app: InstalledApp): List<AppIdentity> {
        val families = app.identities.mapNotNullTo(mutableSetOf(), WindowsAppCatalog::storeFamily)
        return apps.filter { it in app.identities || WindowsAppCatalog.storeFamily(it) in families }
    }

    fun isSelected(app: InstalledApp): Boolean = selectedOf(app).isNotEmpty()

    /** Selected identities no listed app accounts for: programs added by file, removed apps. */
    val extraIdentities: List<AppIdentity>
        get() {
            val covered = catalog.flatMapTo(mutableSetOf()) { it.identities }
            val families = covered.mapNotNullTo(mutableSetOf(), WindowsAppCatalog::storeFamily)
            return apps.filter {
                it !in covered && WindowsAppCatalog.storeFamily(it)?.let(families::contains) != true
            }
        }

    /**
     * Splits [extraIdentities] into programs added by file that are still there, and rules for what
     * isn't installed anymore (apps picked from the list that it no longer has and added programs
     * whose file is gone). Rules are never removed on their own as an app mid-update or on an
     * unplugged drive only looks missing.
     */
    fun extras(): Extras {
        val extra = extraIdentities
        // Picked apps can't be told apart from missing ones until the list has loaded
        val programs = extra.filter { (val value, val app) ->
            app == null && value !in missingFiles
        }
        val missing =
            extra
                .filter { it !in programs && (catalogLoaded || it.app == null) }
                .groupBy { (val kind, val value, val app) -> app ?: "$kind:$value" }
                .map { [key, identities] -> MissingApp(key, displayName(identities), identities) }
        return Extras(programs, missing)
    }

    data class Extras(val programs: List<AppIdentity>, val missing: List<MissingApp>)

    data class MissingApp(val key: String, val name: String, val identities: List<AppIdentity>)

    private fun displayName(identities: List<AppIdentity>): String {
        (val kind, val value) =
            identities.firstOrNull { it.kind != AppIdentity.EXECUTABLE } ?: identities.first()
        return when (kind) {
            AppIdentity.EXECUTABLE ->
                value
                    .trimEnd('/', '\\')
                    .substringAfterLast('/')
                    .substringAfterLast('\\')
                    .removeSuffix(".app")
                    .let { if (it.endsWith(".exe", ignoreCase = true)) it.dropLast(4) else it }
            AppIdentity.DESKTOP -> value.removeSuffix(".desktop")
            else -> value
        }
    }
}
