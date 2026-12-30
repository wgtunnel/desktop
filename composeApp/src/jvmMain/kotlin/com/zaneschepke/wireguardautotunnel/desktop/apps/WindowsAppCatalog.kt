package com.zaneschepke.wireguardautotunnel.desktop.apps

import co.touchlab.kermit.Logger
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import java.io.File
import java.util.Locale

/**
 * The programs in Apps & Features, from the uninstall entries, and Store apps. An app with its own
 * folder is matched as that folder, so an updater's versioned subfolders keep matching. A Store app
 * is matched as its package folder, which the daemon reads as the package family, so it keeps
 * matching when an update changes the folder's version.
 */
class WindowsAppCatalog(
    private val query: (String) -> List<RegistryValues>? = WinRegistry::subkeyValues,
    private val storeQuery: () -> List<StoreApp>? = WinStoreApps::list,
    private val locale: Locale = Locale.getDefault(),
    private val prepareIcons: (List<String>) -> Unit = IconFiles::prepare,
) : AppCatalog {
    override fun load(): List<InstalledApp> {
        val apps = mutableMapOf<String, InstalledApp>()
        // Once by name, and once by id as entries with different names can share a folder (an
        // app's language packs), and the list keys its rows by id
        val ids = mutableSetOf<String>()
        fun add(app: InstalledApp) {
            if (app.name.lowercase(locale) !in apps && ids.add(app.id)) {
                apps[app.name.lowercase(locale)] = app
            }
        }
        for (key in UNINSTALL_KEYS) {
            val entries = query(key) ?: continue
            for (entry in entries) toApp(entry)?.let(::add)
        }
        storeQuery()?.let { storeApps(it, locale).forEach(::add) }
        // Programs' icons in one go, before the list asks for them row by row
        runCatching { prepareIcons(apps.values.mapNotNull { it.iconPath }) }
            .onFailure { Logger.withTag("WindowsAppCatalog").w(it) { "Icons not prepared" } }
        return apps.values.sortedBy { it.name.lowercase(locale) }
    }

    private fun toApp(entry: RegistryValues): InstalledApp? {
        val name = entry.string("DisplayName")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        // Windows components and updates of another entry aren't apps of their own
        if (entry.dword("SystemComponent") == 1 || "ParentKeyName" in entry) return null
        val icon = entry.string("DisplayIcon")?.let(::iconPath)
        val folder =
            entry.string("InstallLocation")?.let(::cleanPath)?.takeIf(::isAppFolder)
                ?: icon?.let { programFolder(it) }?.takeIf(::isAppFolder)
        val value = folder ?: icon?.takeIf { it.endsWith(".exe", ignoreCase = true) } ?: return null
        if (isSystemPath(value)) return null
        return InstalledApp(
            id = value.lowercase(locale),
            name = name,
            identities =
                listOf(AppIdentity(AppIdentity.EXECUTABLE, value, value.lowercase(locale))),
            // An .ico is read as it is, a program's embedded icon converted when shown (IconFiles)
            iconPath =
                entry.string("DisplayIcon")?.let(::iconFile)
                    ?: value.takeIf { it.endsWith(".exe", ignoreCase = true) },
        )
    }

    override fun classify(file: File): ProgramKind {
        if (file.isDirectory) return ProgramKind.NotAProgram
        val name = file.name.lowercase(Locale.ROOT)
        return when {
            !file.isFile -> ProgramKind.NotAProgram
            name.substringAfterLast('.') in SCRIPT_EXTENSIONS -> ProgramKind.Script
            !name.endsWith(".exe") -> ProgramKind.NotAProgram
            name.removeSuffix(".exe") in WINDOWS_INTERPRETERS -> ProgramKind.Interpreter
            else -> ProgramKind.Native
        }
    }

    companion object {
        /**
         * The package family (Name_PublisherId) of a Store package folder rule, lowercased. The
         * same app whatever version the folder names, as the daemon matches it. Null for anything
         * else, a file inside a package included.
         */
        fun storeFamily(identity: AppIdentity): String? {
            if (identity.kind != AppIdentity.EXECUTABLE) return null
            val marker = "\\WindowsApps\\"
            val i = identity.value.indexOf(marker, ignoreCase = true)
            if (i < 0) return null
            val folder = identity.value.substring(i + marker.length).trimEnd('\\')
            if (folder.isEmpty() || folder.contains('\\')) return null
            // Name_Version_Arch_ResourceId_PublisherId; a name has no underscore
            val parts = folder.split('_')
            if (parts.size != 5) return null
            return "${parts.first()}_${parts.last()}".lowercase(Locale.ROOT)
        }

        private val UNINSTALL_KEYS =
            listOf(
                """HKLM\SOFTWARE\Microsoft\Windows\CurrentVersion\Uninstall""",
                """HKLM\SOFTWARE\WOW6432Node\Microsoft\Windows\CurrentVersion\Uninstall""",
                """HKCU\SOFTWARE\Microsoft\Windows\CurrentVersion\Uninstall""",
            )

        private val SCRIPT_EXTENSIONS =
            setOf("bat", "cmd", "ps1", "vbs", "vbe", "js", "jse", "wsf", "py", "pyw", "lnk")

        // Programs that run other programs: matching one would match everything it runs
        private val WINDOWS_INTERPRETERS =
            setOf(
                "python",
                "pythonw",
                "py",
                "pyw",
                "java",
                "javaw",
                "node",
                "powershell",
                "pwsh",
                "cmd",
                "wscript",
                "cscript",
                "mshta",
                "rundll32",
                "svchost",
                "dllhost",
                "conhost",
                "msiexec",
                "msedgewebview2",
                "electron",
                "wsl",
                "bash",
            )

        /**
         * Folders too broad to stand for one app as matching one would match everything in it.
         * Compared case-insensitively, with environment folders expanded.
         */
        private val broadFolders: Set<String> by lazy {
            val env = System.getenv()
            listOfNotNull(
                    env["SystemRoot"],
                    env["ProgramFiles"],
                    env["ProgramFiles(x86)"],
                    env["ProgramW6432"],
                    env["ProgramData"],
                    env["LOCALAPPDATA"],
                    env["APPDATA"],
                    env["USERPROFILE"],
                    env["LOCALAPPDATA"]?.let { "$it\\Programs" },
                    env["ProgramFiles"]?.let { "$it\\Common Files" },
                    env["ProgramFiles(x86)"]?.let { "$it\\Common Files" },
                    env["ProgramFiles"]?.let { "$it\\WindowsApps" },
                    "C:\\Users",
                )
                .map { it.trimEnd('\\').lowercase(Locale.ROOT) }
                .toSet()
        }

        internal fun isAppFolder(path: String): Boolean {
            val p = path.trimEnd('\\').lowercase(Locale.ROOT)
            // A drive root, or one of the shared folders, is never one app's
            if (p.length <= 3 || p in broadFolders) return false
            return !isSystemPath(p) && File(path).isDirectory
        }

        internal fun isSystemPath(path: String): Boolean {
            val windows = (System.getenv("SystemRoot") ?: "C:\\Windows").lowercase(Locale.ROOT)
            val p = path.lowercase(Locale.ROOT)
            return p == windows || p.startsWith("$windows\\")
        }

        /**
         * The picker's rows for [apps], each matched as its package folder. A package with several
         * Start entries is listed once, under its first name.
         */
        internal fun storeApps(apps: List<StoreApp>, locale: Locale): List<InstalledApp> {
            val seen = mutableSetOf<String>()
            return apps.mapNotNull { (val name1 = name, val folder1 = folder, val logo) ->
                val name = name1.trim()
                val folder = cleanPath(folder1)
                if (name.isEmpty() || folder == null) return@mapNotNull null
                // Only a folder under WindowsApps is matched by its package family
                if (!folder.contains("\\WindowsApps\\", ignoreCase = true)) return@mapNotNull null
                if (!seen.add(folder.lowercase(locale))) return@mapNotNull null
                InstalledApp(
                    id = folder.lowercase(locale),
                    name = name,
                    identities =
                        listOf(
                            AppIdentity(AppIdentity.EXECUTABLE, folder, folder.lowercase(locale)),
                        ),
                    iconPath = logo?.let(::cleanPath),
                )
            }
        }

        private val VERSION = Regex("""^v?\d+(\.\d+)+$""")

        /** The folder an app's program sits in, above a version folder an updater replaces */
        internal fun programFolder(exe: String): String? {
            val parent = File(exe).parentFile ?: return null
            return if (VERSION.matches(parent.name)) parent.parent else parent.path
        }

        /** The icon DisplayIcon names, for the picker: an .ico or a program holding one. */
        internal fun iconFile(raw: String): String? {
            val path = cleanPath(raw.trim().replace(Regex(""",\s*-?\d+$"""), ""))
            // A file that isn't there just shows no icon
            return path?.takeIf {
                it.endsWith(".ico", ignoreCase = true) || it.endsWith(".exe", ignoreCase = true)
            }
        }

        /** DisplayIcon is a path, maybe quoted, maybe with ",index": the file it names. */
        internal fun iconPath(raw: String): String? {
            val path = cleanPath(raw.trim().replace(Regex(""",\s*-?\d+$"""), ""))
            return path?.takeIf { it.endsWith(".exe", ignoreCase = true) }
        }

        internal fun cleanPath(raw: String): String? =
            raw.trim().trim('"').trimEnd('\\').takeIf { it.length > 3 && it[1] == ':' }
    }
}
