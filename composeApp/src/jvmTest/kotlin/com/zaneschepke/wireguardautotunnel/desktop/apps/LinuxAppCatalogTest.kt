package com.zaneschepke.wireguardautotunnel.desktop.apps

import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import java.io.File
import java.util.Locale
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LinuxAppCatalogTest {

    private val root = createTempDirectory("catalog").toFile()
    private val user = File(root, "home/share")
    private val system = File(root, "usr/share")
    private val bin = File(root, "bin").apply { mkdirs() }
    private val snapDir = File(root, "snapd/desktop/applications")

    private val catalog =
        LinuxAppCatalog(
            dataDirs = listOf(user, system),
            path = listOf(bin),
            snapDesktopDir = snapDir,
            locale = Locale.GERMANY,
        )

    @AfterTest fun cleanup() = root.deleteRecursively().let {}

    /** A real ELF program, copied so its name and place are the test's. */
    private fun native(name: String, dir: File = bin): File =
        File(dir, name).also {
            dir.mkdirs()
            File("/usr/bin/true").copyTo(it, overwrite = true)
            it.setExecutable(true)
        }

    private fun script(name: String, body: String): File =
        File(bin, name).also {
            it.writeText("#!/bin/sh\n$body\n")
            it.setExecutable(true)
        }

    private fun entry(dir: File, id: String, vararg lines: String) {
        val file = File(dir, "applications/$id.desktop")
        file.parentFile.mkdirs()
        val type =
            if (lines.none { it.startsWith("Type=") }) listOf("Type=Application") else emptyList()
        file.writeText((listOf("[Desktop Entry]") + type + lines).joinToString("\n"))
    }

    @Test
    fun `native apps match by entry and program`() {
        val program = native("editor")
        entry(system, "org.example.Editor", "Name=Editor", "Exec=editor %F")
        val app = catalog.load().single()
        assertEquals("org.example.Editor", app.id)
        assertEquals(
            listOf(
                AppIdentity(AppIdentity.DESKTOP, "org.example.Editor"),
                AppIdentity(AppIdentity.EXECUTABLE, program.toPath().toRealPath().toString()),
            ),
            app.identities,
        )
    }

    @Test
    fun `a launcher script is looked through to the program it execs`() {
        val real = native("browser", File(root, "opt/browser"))
        script("browser", "export X=1\nexec ${real.path} \"\$@\"")
        entry(system, "browser", "Name=Browser", "Exec=env GDK_BACKEND=x11 browser %U")
        assertEquals(
            AppIdentity(AppIdentity.EXECUTABLE, real.toPath().toRealPath().toString()),
            catalog.load().single().identities[1],
        )
    }

    @Test
    fun `interpreters and scripts without a native target match by entry only`() {
        native("python3")
        script("tool", "python3 -m tool")
        entry(system, "a", "Name=A", "Exec=python3 -m a")
        entry(system, "b", "Name=B", "Exec=tool")
        catalog.load().forEach {
            assertEquals(listOf(AppIdentity(AppIdentity.DESKTOP, it.id)), it.identities)
        }
    }

    @Test
    fun `flatpak and snap apps match by their ids`() {
        entry(
            system,
            "io.mpv.Mpv",
            "Name=mpv",
            "Exec=/usr/bin/flatpak run io.mpv.Mpv",
            "X-Flatpak=io.mpv.Mpv",
        )
        entry(snapDir.parentFile, "httpie_httpie", "Name=HTTPie", "Exec=/snap/bin/httpie")
        val apps = catalog.load().associateBy { it.name }
        assertEquals(
            listOf(AppIdentity(AppIdentity.FLATPAK, "io.mpv.Mpv")),
            apps.getValue("mpv").identities,
        )
        assertEquals(InstalledApp.Source.FLATPAK, apps.getValue("mpv").source)
        assertEquals(
            listOf(AppIdentity(AppIdentity.SNAP, "httpie")),
            apps.getValue("HTTPie").identities,
        )
    }

    @Test
    fun `classify tells programs, interpreters and scripts apart`() {
        assertEquals(ProgramKind.Native, LinuxAppCatalog.classify(native("app")))
        assertEquals(ProgramKind.Interpreter, LinuxAppCatalog.classify(native("python3.12")))
        assertEquals(ProgramKind.Interpreter, LinuxAppCatalog.classify(native("electron33")))
        assertEquals(ProgramKind.Script, LinuxAppCatalog.classify(script("run", "true")))
        val data = File(bin, "data").apply { writeText("hello") }
        assertEquals(ProgramKind.NotAProgram, LinuxAppCatalog.classify(data))
    }

    @Test
    fun `exec lines are split as the spec quotes them`() {
        assertEquals(
            listOf("/opt/My App/app", "--name=a b", "%U"),
            LinuxAppCatalog.splitExec("\"/opt/My App/app\" \"--name=a b\" %U"),
        )
        assertEquals("/opt/My App/app", LinuxAppCatalog.execProgram("\"/opt/My App/app\" %U"))
        assertEquals("app", LinuxAppCatalog.execProgram("env -u X A=1 app"))
        assertNull(LinuxAppCatalog.execProgram("%U"))
    }

    @Test
    fun `apps in opt are matched by their folder too`() {
        // A launcher in bin that runs a program in libexec: the whole install folder
        assertEquals("/opt/ladybird", LinuxAppCatalog.appFolder("/opt/ladybird/bin/ladybird"))
        assertEquals("/opt/brave-bin", LinuxAppCatalog.appFolder("/opt/brave-bin/brave"))
        // A vendor folder holding several apps: only this app's
        assertEquals("/opt/google/chrome", LinuxAppCatalog.appFolder("/opt/google/chrome/chrome"))
        // Never /opt itself, and nothing outside it
        assertEquals(null, LinuxAppCatalog.appFolder("/opt/bin/tool"))
        assertEquals(null, LinuxAppCatalog.appFolder("/opt/tool"))
        assertEquals(null, LinuxAppCatalog.appFolder("/usr/bin/curl"))
        assertEquals(null, LinuxAppCatalog.appFolder("/usr/lib/firefox/firefox"))
    }

    @Test
    fun `browser web apps are left out, as they run in the browser`() {
        native("chromium")
        native("epiphany")
        entry(system, "chromium", "Name=Chromium", "Exec=chromium %U")
        entry(
            user,
            "chrome-agimnkijcaahngcdmfeangaknmldooml-Default",
            "Name=YouTube",
            "Exec=chromium --profile-directory=Default --app-id=agimnkijcaahngcdmfeangaknmldooml",
        )
        entry(user, "brave-music", "Name=Music", "Exec=chromium --app=https://music.example")
        entry(
            user,
            "org.gnome.Epiphany.WebApp_x",
            "Name=Mail",
            "Exec=epiphany --application-mode --profile=/x",
        )
        assertEquals(listOf("chromium"), catalog.load().map { it.id })
    }
}
