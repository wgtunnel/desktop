package com.zaneschepke.wireguardautotunnel.desktop.apps

import co.touchlab.kermit.Logger
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import java.io.File
import java.util.Locale

/**
 * Finds installed apps from their desktop entries (system, user, Flatpak and snap), the way app
 * launchers do. Linux only.
 */
class LinuxAppCatalog(
    private val dataDirs: List<File> = defaultDataDirs(),
    private val path: List<File> = defaultPath(),
    private val snapDesktopDir: File = File("/var/lib/snapd/desktop/applications"),
    private val locale: Locale = Locale.getDefault(),
) : AppCatalog {
    private val log = Logger.withTag("LinuxAppCatalog")

    override fun classify(file: File): ProgramKind = Companion.classify(file)

    override fun load(): List<InstalledApp> {
        val icons = IconIndex(dataDirs)
        val seen = mutableSetOf<String>()
        val apps = mutableListOf<InstalledApp>()
        val appDirs = dataDirs.map { File(it, "applications") } + snapDesktopDir
        for (dir in appDirs.distinct()) {
            if (!dir.isDirectory) continue
            dir.walkTopDown()
                .maxDepth(4)
                .filter { it.isFile && it.name.endsWith(".desktop") }
                .forEach { file ->
                    val id =
                        file
                            .relativeTo(dir)
                            .path
                            .removeSuffix(".desktop")
                            .replace(File.separatorChar, '-')
                    // The first directory wins, so a user's own copy hides the system one
                    if (!seen.add(id)) return@forEach
                    runCatching { parse(file, id, dir == snapDesktopDir, icons) }
                        .onFailure { log.d(it) { "Skipping ${file.path}" } }
                        .getOrNull()
                        ?.let(apps::add)
                }
        }
        return apps.sortedBy { it.name.lowercase(locale) }
    }

    private fun parse(file: File, id: String, inSnapDir: Boolean, icons: IconIndex): InstalledApp? {
        val entry = readDesktopEntry(file) ?: return null
        if (entry["Type"] != "Application") return null
        if (entry["Hidden"] == "true" || entry["NoDisplay"] == "true") return null
        val name = localized(entry, "Name") ?: return null
        // A browser's web app runs in the browser's own process, so no rule can split it from
        // the browser. The browser itself is listed instead
        if (entry["Exec"]?.let(WEB_APP::containsMatchIn) == true) return null
        val icon = entry["Icon"]?.let(icons::find)

        val flatpak = entry["X-Flatpak"]?.trim()?.takeIf { it.isNotEmpty() }
        if (flatpak != null) {
            return InstalledApp(
                id,
                name,
                listOf(AppIdentity(AppIdentity.FLATPAK, flatpak, id)),
                icon,
                InstalledApp.Source.FLATPAK,
            )
        }
        val snap =
            entry["X-SnapInstanceName"]?.trim()?.takeIf { it.isNotEmpty() }
                ?: if (inSnapDir) id.substringBefore('_') else null
        if (snap != null) {
            return InstalledApp(
                id,
                name,
                listOf(AppIdentity(AppIdentity.SNAP, snap, id)),
                icon,
                InstalledApp.Source.SNAP,
            )
        }
        // Launchers start apps in a scope named after the entry. The program's own file also
        // matches it when started another way, as from a terminal.
        val identities = buildList {
            add(AppIdentity(AppIdentity.DESKTOP, id, id))
            entry["Exec"]?.let(::nativeProgramOf)?.let { program ->
                add(AppIdentity(AppIdentity.EXECUTABLE, program, id))
                appFolder(program)?.let { add(AppIdentity(AppIdentity.EXECUTABLE, it, id)) }
            }
        }
        return InstalledApp(id, name, identities, icon)
    }

    /** The native program an Exec line runs, looking through launcher script exec line. */
    private fun nativeProgramOf(exec: String): String? {
        val program = execProgram(exec) ?: return null
        val file = resolve(program) ?: return null
        return when (classify(file)) {
            ProgramKind.Native -> file.path
            ProgramKind.Script -> scriptTarget(file)
            else -> null
        }
    }

    private fun scriptTarget(script: File): String? {
        val text =
            runCatching { script.readText().take(MAX_SCRIPT_CHARS) }.getOrNull() ?: return null
        return SCRIPT_EXEC.findAll(text)
            .mapNotNull { resolve(it.groupValues[1]) }
            .firstOrNull { classify(it) == ProgramKind.Native }
            ?.path
    }

    fun resolve(program: String): File? {
        val candidate =
            if (program.startsWith("/")) File(program)
            else path.map { File(it, program) }.firstOrNull { it.isFile && it.canExecute() }
        return candidate
            ?.takeIf { it.isFile }
            ?.let { runCatching { it.toPath().toRealPath().toFile() }.getOrNull() }
    }

    private fun localized(entry: Map<String, String>, key: String): String? {
        val lang = locale.language
        val country = locale.country
        return listOfNotNull(
                if (country.isNotEmpty()) entry["$key[${lang}_$country]"] else null,
                entry["$key[$lang]"],
                entry[key],
            )
            .firstOrNull { it.isNotBlank() }
            ?.trim()
    }

    companion object {
        /**
         * The folder an app in /opt is installed in, which the daemon matches as a whole. Its
         * launcher may start another of its programs and its helpers sit beside it. The program's
         * own folder, or the one above a bin, sbin or libexec folder. Never /opt itself.
         */
        internal fun appFolder(program: String): String? {
            val parent = File(program).parentFile ?: return null
            val folder =
                if (parent.name in PROGRAM_DIRS) parent.parentFile ?: return null else parent
            val opt = File("/opt")
            return folder.path.takeIf { folder.parentFile?.let { isUnder(it, opt) } == true }
        }

        private fun isUnder(dir: File, root: File): Boolean =
            generateSequence(dir) { it.parentFile }.any { it == root }

        private val PROGRAM_DIRS = setOf("bin", "sbin", "libexec")

        private const val MAX_SCRIPT_CHARS = 64 * 1024

        // Chromium, Chrome, Brave and Edge web apps (--app-id, --app=), GNOME Web's
        // (--application-mode)

        private val WEB_APP = Regex("""(^|\s)(--app-id=|--app=|--application-mode)""")

        // exec /opt/app/app "$@", also with exec's -a name option
        private val SCRIPT_EXEC = Regex("""(?m)^\s*exec\s+(?:-a\s+\S+\s+)?["']?(/[^\s"';|&]+)""")

        private val ENV_OPTIONS_WITH_VALUE = setOf("-u", "--unset", "-C", "--chdir")

        // Programs that run other programs
        private val INTERPRETERS =
            Regex(
                "^(python[0-9.]*|pypy[0-9.]*|perl[0-9.]*|ruby[0-9.]*|node|nodejs|deno|bun|java|" +
                    "bash|sh|dash|zsh|fish|ksh|env|electron[0-9]*|wine|wine64|wine64-preloader|" +
                    "wine-preloader|mono|dotnet|php[0-9.]*|lua[0-9.]*|luajit|tclsh[0-9.]*|wish[0-9.]*|" +
                    "flatpak|snap|bwrap|qemu-.*|steam|gjs|gjs-console)$",
            )

        fun classify(file: File): ProgramKind {
            if (!file.isFile || !file.canExecute()) return ProgramKind.NotAProgram
            val head =
                runCatching { file.inputStream().use { it.readNBytes(4) } }.getOrNull()
                    ?: return ProgramKind.NotAProgram
            return when {
                head.size >= 2 && head[0] == '#'.code.toByte() && head[1] == '!'.code.toByte() ->
                    ProgramKind.Script
                head.size == 4 &&
                    head[0] == 0x7f.toByte() &&
                    head[1] == 'E'.code.toByte() &&
                    head[2] == 'L'.code.toByte() &&
                    head[3] == 'F'.code.toByte() ->
                    if (INTERPRETERS.matches(file.name)) ProgramKind.Interpreter
                    else ProgramKind.Native
                else -> ProgramKind.NotAProgram
            }
        }

        /** The program an Exec line starts: field codes, env and its assignments skipped. */
        fun execProgram(exec: String): String? {
            val tokens = splitExec(exec)
            var i = 0
            if (tokens.getOrNull(i)?.substringAfterLast('/') == "env") {
                i++
                while (i < tokens.size && (tokens[i].startsWith("-") || '=' in tokens[i])) {
                    // Options that take the next word as their value
                    if (tokens[i] in ENV_OPTIONS_WITH_VALUE) i++
                    i++
                }
            }
            return tokens.getOrNull(i)?.takeIf { it.isNotEmpty() && !it.startsWith("%") }
        }

        fun splitExec(exec: String): List<String> {
            val tokens = mutableListOf<String>()
            val current = StringBuilder()
            var quoted = false
            var inToken = false
            var i = 0
            while (i < exec.length) {
                val c = exec[i]
                when {
                    quoted && c == '\\' && i + 1 < exec.length -> {
                        current.append(exec[++i])
                    }
                    c == '"' -> {
                        quoted = !quoted
                        inToken = true
                    }
                    !quoted && c.isWhitespace() -> {
                        if (inToken) tokens += current.toString()
                        current.clear()
                        inToken = false
                    }
                    else -> {
                        current.append(c)
                        inToken = true
                    }
                }
                i++
            }
            if (inToken) tokens += current.toString()
            return tokens
        }

        /** The [Desktop Entry] group's keys. Null when the file has none. */
        fun readDesktopEntry(file: File): Map<String, String>? {
            // Set at the [Desktop Entry] header, and the read stops at the next group
            var inGroup = false
            val values = mutableMapOf<String, String>()
            file.useLines { lines ->
                for (raw in lines) {
                    val line = raw.trim()
                    if (line.isEmpty() || line.startsWith("#")) continue
                    if (line.startsWith("[")) {
                        if (inGroup) break
                        inGroup = line == "[Desktop Entry]"
                        continue
                    }
                    if (!inGroup) continue
                    val eq = line.indexOf('=')
                    if (eq <= 0) continue
                    values.putIfAbsent(line.substring(0, eq).trim(), line.substring(eq + 1).trim())
                }
            }
            return if (inGroup) values else null
        }

        fun defaultDataDirs(): List<File> {
            val home = System.getProperty("user.home")
            val dataHome =
                System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() } ?: "$home/.local/share"
            val dataDirs =
                System.getenv("XDG_DATA_DIRS")?.takeIf { it.isNotBlank() }?.split(':')
                    ?: listOf("/usr/local/share", "/usr/share")
            // Flatpak's exports are usually in XDG_DATA_DIRS already, but not for a daemon-started
            // or minimal session
            val flatpak =
                listOf("$home/.local/share/flatpak/exports/share", "/var/lib/flatpak/exports/share")
            return buildList {
                addAll(listOf(dataHome))
                addAll(dataDirs)
                addAll(flatpak)
            }
                .filter { it.isNotBlank() }
                .map { File(it) }
                .distinctBy { it.absolutePath.trimEnd('/') }
        }

        fun defaultPath(): List<File> =
            ((System.getenv("PATH")?.split(':') ?: emptyList()) +
                    listOf("/usr/local/bin", "/usr/bin", "/bin", "/usr/local/sbin", "/usr/sbin"))
                .filter { it.isNotBlank() }
                .distinct()
                .map { File(it) }
    }
}
