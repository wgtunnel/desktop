package com.zaneschepke.wireguardautotunnel.desktop.apps

import java.io.File

class IconIndex(dataDirs: List<File>) {
    private val byName: Map<String, File> by lazy {
        val home = System.getProperty("user.home")
        val roots = listOf(File(home, ".icons")) + dataDirs.map { File(it, "icons") }
        val found = mutableMapOf<String, File>()
        for (size in SIZES) {
            for (root in roots) {
                val dir = File(root, "hicolor/$size/apps")
                dir.listFiles()?.forEach { file ->
                    val ext = file.extension.lowercase()
                    if (ext == "png" || ext == "svg")
                        found.putIfAbsent(file.nameWithoutExtension, file)
                }
            }
        }
        dataDirs.forEach { dir ->
            File(dir, "pixmaps").listFiles()?.forEach { file ->
                val ext = file.extension.lowercase()
                if (ext == "png" || ext == "svg") found.putIfAbsent(file.nameWithoutExtension, file)
            }
        }
        found
    }

    fun find(icon: String): String? {
        val name = icon.trim()
        if (name.isEmpty()) return null
        if (name.startsWith("/")) {
            val file = File(name)
            return file.path.takeIf {
                file.isFile && file.extension.lowercase() in setOf("png", "svg")
            }
        }
        return byName[name.removeSuffix(".png").removeSuffix(".svg")]?.path
    }

    private companion object {
        // Sharp enough for a 32 dp icon at 2x first, then whatever there is
        val SIZES =
            listOf(
                "64x64",
                "128x128",
                "scalable",
                "96x96",
                "48x48",
                "256x256",
                "512x512",
                "32x32",
                "24x24",
                "16x16",
            )
    }
}
