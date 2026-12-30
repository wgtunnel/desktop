package com.zaneschepke.wireguardautotunnel.desktop.apps

import co.touchlab.kermit.Logger
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import java.io.File
import java.util.Locale

/**
 * The bundles in the Applications folders. A bundle is matched as a folder, so its helpers and XPC
 * services count as the app too.
 */
class MacAppCatalog(
    private val roots: List<File> =
        listOf(
            File("/Applications"),
            File(System.getProperty("user.home"), "Applications"),
            File("/System/Applications"),
        ),
    private val locale: Locale = Locale.getDefault(),
    private val prepareIcons: (List<String>) -> Unit = IconFiles::prepare,
) : AppCatalog {

    override fun load(): List<InstalledApp> {
        val seen = mutableSetOf<String>()
        val apps = mutableListOf<InstalledApp>()
        for (root in roots) {
            for (bundle in bundles(root)) {
                val name = bundle.name.removeSuffix(".app")
                // The first root wins as an app in /Applications hides a system copy
                if (!seen.add(name.lowercase(locale))) continue
                apps +=
                    InstalledApp(
                        id = bundle.path,
                        name = name,
                        identities =
                            listOf(AppIdentity(AppIdentity.EXECUTABLE, bundle.path, bundle.path)),
                        // The bundle's .icns, converted when shown
                        iconPath = bundle.path,
                    )
            }
        }
        // All the icons in one go, so the list doesn't start a converter per row
        runCatching { prepareIcons(apps.mapNotNull { it.iconPath }) }
            .onFailure { Logger.withTag("MacAppCatalog").w(it) { "Icons not prepared" } }
        return apps.sortedBy { it.name.lowercase(locale) }
    }

    // Apps sit in the folder itself or one level down (Utilities, a vendor folder)
    private fun bundles(root: File): List<File> =
        root
            .listFiles()
            .orEmpty()
            .sortedBy { it.name }
            .flatMap { child ->
                when {
                    !child.isDirectory -> emptyList()
                    child.name.endsWith(".app") -> listOf(child)
                    else ->
                        child
                            .listFiles()
                            .orEmpty()
                            .sortedBy { it.name }
                            .filter {
                                it.isDirectory && it.name.endsWith(".app")
                            }
                }
            }

    override fun classify(file: File): ProgramKind {
        if (file.isDirectory) {
            return if (file.name.endsWith(".app")) ProgramKind.Native else ProgramKind.NotAProgram
        }
        if (!file.isFile || !file.canExecute()) return ProgramKind.NotAProgram
        val head =
            runCatching { file.inputStream().use { it.readNBytes(4) } }.getOrNull()
                ?: return ProgramKind.NotAProgram
        if (head.size >= 2 && head[0] == '#'.code.toByte() && head[1] == '!'.code.toByte()) {
            return ProgramKind.Script
        }
        if (head.size < 4) return ProgramKind.NotAProgram
        val magic = head.fold(0L) { acc, b -> (acc shl 8) or (b.toLong() and 0xff) }
        // Mach-O, either byte order, 32 or 64 bit, and universal binaries
        val machO =
            magic in
                setOf(0xfeedfaceL, 0xfeedfacfL, 0xcefaedfeL, 0xcffaedfeL, 0xcafebabeL, 0xbebafecaL)
        return when {
            !machO -> ProgramKind.NotAProgram
            UNIX_INTERPRETERS.matches(file.name) -> ProgramKind.Interpreter
            else -> ProgramKind.Native
        }
    }

    private companion object {
        val UNIX_INTERPRETERS =
            Regex(
                "^(python[0-9.]*|perl[0-9.]*|ruby[0-9.]*|node|deno|bun|java|bash|sh|zsh|dash|" +
                    "ksh|tcsh|csh|fish|env|osascript|php[0-9.]*|lua[0-9.]*|wine|wine64|electron)$",
            )
    }
}
