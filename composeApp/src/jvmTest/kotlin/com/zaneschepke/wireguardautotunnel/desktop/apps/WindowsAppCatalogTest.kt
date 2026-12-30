package com.zaneschepke.wireguardautotunnel.desktop.apps

import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WindowsAppCatalogTest {
    private fun values(vararg pairs: Pair<String, Any>) = RegistryValues(mapOf(*pairs))

    @Test
    fun `display icons name their program`() {
        assertEquals(
            "C:\\Program Files\\App\\app.exe",
            WindowsAppCatalog.iconPath("\"C:\\Program Files\\App\\app.exe\",-101"),
        )
        assertEquals("C:\\Apps\\x.exe", WindowsAppCatalog.iconPath("C:\\Apps\\x.exe"))
        assertNull(WindowsAppCatalog.iconPath("C:\\Apps\\x.ico"))
        assertNull(WindowsAppCatalog.iconPath("%SystemRoot%\\x.exe"))
    }

    @Test
    fun `version folders give way to the app's own`() {
        val sep = File.separator
        assertEquals(
            listOf("C:", "Users", "me", "OneDrive").joinToString(sep),
            WindowsAppCatalog.programFolder(
                listOf("C:", "Users", "me", "OneDrive", "26.228.1122.0005", "x.exe")
                    .joinToString(sep),
            ),
        )
        assertEquals(
            listOf("C:", "Apps", "Tool").joinToString(sep),
            WindowsAppCatalog.programFolder(
                listOf("C:", "Apps", "Tool", "tool.exe").joinToString(sep),
            ),
        )
    }

    @Test
    fun `drive roots are never one app's folder`() {
        assertFalse(WindowsAppCatalog.isAppFolder("C:\\"))
        assertFalse(WindowsAppCatalog.isAppFolder("D:"))
    }

    @Test
    fun `windows programs are classified by name`() {
        val dir = Files.createTempDirectory("catalog").toFile()
        fun file(name: String) = File(dir, name).apply { writeText("x") }
        val catalog = WindowsAppCatalog(query = { null }, storeQuery = { null })
        assertEquals(ProgramKind.Native, catalog.classify(file("Discord.exe")))
        assertEquals(ProgramKind.Interpreter, catalog.classify(file("python.exe")))
        assertEquals(ProgramKind.Interpreter, catalog.classify(file("SVCHOST.EXE")))
        assertEquals(ProgramKind.Script, catalog.classify(file("run.ps1")))
        assertEquals(ProgramKind.NotAProgram, catalog.classify(file("notes.txt")))
        assertTrue(catalog.load().isEmpty())
    }

    @Test
    fun `store apps are listed once by package folder`() {
        val spotify =
            "C:\\Program Files\\WindowsApps\\SpotifyAB.SpotifyMusic_1.250.0.0_x64__zpdnekdrzrea0"
        val store =
            listOf(
                StoreApp("Spotify", spotify, null),
                // A second Start entry of the same package
                StoreApp("Spotify Widget", spotify, null),
                // Not a Store package folder
                StoreApp("Tool", "C:\\Apps\\Tool", null),
                StoreApp("", spotify, null),
            )
        val apps = WindowsAppCatalog(query = { null }, storeQuery = { store }).load()
        assertEquals(listOf("Spotify"), apps.map { it.name })
        assertEquals(spotify, apps.single().identities.single().value)
        // No logo, no icon
        assertNull(apps.single().iconPath)
    }

    @Test
    fun `a Store package folder's family stays the same across versions`() {
        val wa = "C:\\Program Files\\WindowsApps\\"
        val family = { v: String ->
            WindowsAppCatalog.storeFamily(AppIdentity(AppIdentity.EXECUTABLE, v))
        }
        assertEquals(
            "microsoft.windowsterminal_8wekyb3d8bbwe",
            family(wa + "Microsoft.WindowsTerminal_1.21.0.0_x64__8wekyb3d8bbwe"),
        )
        assertEquals(
            family(wa + "Microsoft.WindowsTerminal_1.21.0.0_x64__8wekyb3d8bbwe"),
            family(wa.lowercase() + "microsoft.windowsterminal_1.22.1.0_x64__8wekyb3d8bbwe\\"),
        )
        assertEquals(
            null,
            family(wa + "Microsoft.WindowsTerminal_1.21.0.0_x64__8wekyb3d8bbwe\\wt.exe"),
        )
        assertEquals(null, family("C:\\Program Files\\Tool\\tool.exe"))
        assertEquals(
            null,
            WindowsAppCatalog.storeFamily(AppIdentity(AppIdentity.DESKTOP, wa + "X_1_x64__p")),
        )
    }
}
