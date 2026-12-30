package com.zaneschepke.wireguardautotunnel.desktop.apps

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class MacAppCatalogTest {
    @Test
    fun `mac bundles are listed and matched as folders`() {
        val root = Files.createTempDirectory("apps").toFile()
        File(root, "Firefox.app/Contents/MacOS").mkdirs()
        File(root, "Utilities/Terminal.app/Contents/MacOS").mkdirs()
        // Nested bundles inside an app aren't apps of their own
        File(root, "Firefox.app/Contents/Helpers/Plugin.app").mkdirs()
        var prepared = emptyList<String>()
        val apps = MacAppCatalog(roots = listOf(root), prepareIcons = { prepared = it }).load()
        assertEquals(listOf("Firefox", "Terminal"), apps.map { it.name })
        // Every listed bundle's icon is rendered in one batch
        assertEquals(apps.map { it.iconPath }.toSet(), prepared.toSet())
        assertEquals(File(root, "Firefox.app").path, apps[0].identities.single().value)
        // The bundle is the icon source, converted when shown
        assertEquals(File(root, "Firefox.app").path, apps[0].iconPath)
    }

    @Test
    fun `mac programs are classified by their header`() {
        val dir = Files.createTempDirectory("bin").toFile()
        val catalog = MacAppCatalog(roots = emptyList())
        fun exe(name: String, bytes: ByteArray) =
            File(dir, name).apply {
                writeBytes(bytes)
                setExecutable(true)
            }
        val machO = byteArrayOf(0xcf.toByte(), 0xfa.toByte(), 0xed.toByte(), 0xfe.toByte())
        assertEquals(ProgramKind.Native, catalog.classify(exe("tool", machO)))
        assertEquals(ProgramKind.Interpreter, catalog.classify(exe("python3", machO)))
        assertEquals(ProgramKind.Script, catalog.classify(exe("run", "#!/bin/sh".toByteArray())))
        assertEquals(ProgramKind.Native, catalog.classify(File(dir, "X.app").apply { mkdirs() }))
        assertEquals(
            ProgramKind.NotAProgram,
            catalog.classify(File(dir, "docs").apply { mkdirs() }),
        )
    }
}
