package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.appsplit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.zaneschepke.wireguardautotunnel.desktop.apps.IconFiles
import java.util.Collections
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.decodeToSvgPainter

private object AppIconCache {
    private const val MAX = 400

    // Icons that failed to load are kept as null, so they aren't retried on every scroll
    private val painters =
        Collections.synchronizedMap(
            object : LinkedHashMap<String, Painter?>(64, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Painter?>) =
                    size > MAX
            },
        )

    fun cached(path: String): Painter? = painters[path]

    fun has(path: String): Boolean = painters.containsKey(path)

    fun load(path: String, density: Density): Painter? {
        if (painters.containsKey(path)) return painters[path]
        val painter = runCatching {
            // A bundle or a program becomes a PNG first and other icons are read as they are
            val file = IconFiles.decodable(path) ?: return@runCatching null
            // An icon is small, so a huge file is not one
            if (file.length() > 2 * 1024 * 1024) return@runCatching null
            val bytes = file.readBytes()
            if (file.extension.equals("svg", ignoreCase = true)) {
                IconFiles.svgForSkia(bytes.decodeToString())
                    .encodeToByteArray()
                    .decodeToSvgPainter(density)
            } else {
                BitmapPainter(bytes.decodeToImageBitmap())
            }
        }
            .getOrNull()
        painters[path] = painter
        return painter
    }
}

@Composable
fun rememberAppIcon(path: String?): Painter? {
    if (path == null) return null
    val density = LocalDensity.current
    val painter by
        produceState(AppIconCache.cached(path), path) {
            if (!AppIconCache.has(path)) {
                value = withContext(Dispatchers.IO) { AppIconCache.load(path, density) }
            }
        }
    return painter
}
