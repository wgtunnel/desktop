package com.zaneschepke.wireguardautotunnel.desktop.apps

import co.touchlab.kermit.Logger
import com.zaneschepke.wireguardautotunnel.core.helper.FilePathsHelper
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

/**
 * Turns an app's icon source into a file the icon loader can decode (PNG, JPEG, SVG, ICO). A macOS
 * bundle's icon and a Windows program's embedded icon are converted to PNG once, by the system (a
 * script for osascript on macOS, the shell's icon calls in process on Windows), and kept in the
 * client cache, keyed by the source's path and modification time.
 *
 * A macOS bundle's icon is the one Finder shows. Many of Apple's apps keep their icons in an asset
 * catalog and ship a blank .icns, and an app with no icon gets the system's generic icon. A Windows
 * program's icon is the icon Explorer shows for it, at 32 px.
 *
 * The catalogs hand their whole list to [prepare] when they load, so macOS doesn't start a tool per
 * row.
 */
object IconFiles {
    private val log = Logger.withTag("IconFiles")

    private val dir: File by lazy { File(FilePathsHelper.getClientCacheDir(), "icons") }

    // A few at a time as the list asks for every visible row at once
    private val gate = Semaphore(3)

    private const val SIZE = 128

    // Asked for in points, twice the pixels, so a Retina icon comes back at SIZE
    private const val BUNDLE_SCRIPT =
        $$"""
        ObjC.import('AppKit');
        function run(argv) {
          const ws = $.NSWorkspace.sharedWorkspace;
          const rect = $.NSMakeRect(0, 0, $${SIZE * 2}, $${SIZE * 2});
          for (let i = 0; i + 1 < argv.length; i += 2) {
            try {
              const cg = ws.iconForFile(argv[i]).CGImageForProposedRectContextHints(rect, $(), $());
              const rep = $.NSBitmapImageRep.alloc.initWithCGImage(cg);
              rep.representationUsingTypeProperties($.NSBitmapImageFileTypePNG, $())
                .writeToFileAtomically(argv[i + 1], true);
            } catch (e) {}
          }
          return '';
        }
        """
            .trimIndent()

    /**
     * Renders the icons not cached yet, macOS bundles and Windows programs. A macOS batch is one
     * run of osascript as starting it costs more than rendering.
     */
    fun prepare(paths: List<String>) {
        val todo =
            paths
                .map(::File)
                .filter { isBundle(it) || isProgram(it) }
                .map { it to cacheKey(it) }
                .filter { [_, key] -> File(dir, "$key.png").length() == 0L }
        if (todo.isEmpty()) return
        dir.mkdirs()
        todo.chunked(200).forEach { chunk ->
            val pairs = chunk.map { [src, key] -> src to File(dir, "$key.tmp.png") }
            runCatching { render(pairs) }.onFailure { log.w(it) { "Icon batch failed" } }
            for ([_, tmp] in pairs) {
                if (
                    tmp.length() == 0L ||
                        !tmp.renameTo(File(tmp.path.removeSuffix(".tmp.png") + ".png"))
                ) {
                    tmp.delete()
                }
            }
        }
    }

    private fun isBundle(f: File) = f.name.endsWith(".app") && f.isDirectory

    private fun isProgram(f: File) = f.name.endsWith(".exe", ignoreCase = true) && f.isFile

    // A batch is one kind: a catalog lists one platform's apps
    private fun render(pairs: List<Pair<File, File>>) {
        val [bundles, programs] = pairs.partition { isBundle(it.first) }
        if (bundles.isNotEmpty()) {
            val args = bundles.flatMap { [src, out] -> listOf(src.path, out.path) }
            run("osascript", "-l", "JavaScript", "-e", BUNDLE_SCRIPT, *args.toTypedArray())
        }
        for ([src, out] in programs) {
            runCatching { WinIcons.render(src, out) }
                .onFailure { log.d(it) { "Icon render failed for ${src.path}" } }
        }
    }

    fun decodable(path: String): File? {
        val src = File(path)
        return if (isBundle(src) || isProgram(src)) converted(src) else src.takeIf { it.isFile }
    }

    // An icon the catalog didn't prepare (an app added later), rendered on its own
    private fun converted(src: File): File? {
        val key = cacheKey(src)
        val out = File(dir, "$key.png")
        if (out.length() > 0) return out
        // A source that can't be converted isn't tried again until it changes
        val none = File(dir, "$key.none")
        if (none.exists()) return null
        gate.acquire()
        try {
            if (out.length() > 0) return out
            dir.mkdirs()
            val tmp = File(dir, "$key.tmp.png")
            runCatching { render(listOf(src to tmp)) }
                .onFailure { log.d(it) { "Icon render failed for ${src.path}" } }
            if (tmp.length() > 0 && tmp.renameTo(out)) return out
            tmp.delete()
            runCatching { none.createNewFile() }
                .onFailure { log.d(it) { "No marker for ${src.path}" } }
            log.d { "No icon for ${src.path}" }
            return null
        } finally {
            gate.release()
        }
    }

    private val PLAIN_HREF = Regex("""(?<![\w:-])href=""")
    private val SVG_TAG = Regex("""<svg\b""")

    /**
     * An SVG the icon decoder can draw. Skia follows only xlink:href, so an icon that uses SVG 2's
     * plain href (omarchy's themed icons: `<use href="#logo">`) draws nothing. Plain href becomes
     * xlink:href, with the namespace declared if it isn't.
     */
    fun svgForSkia(svg: String): String {
        if (!PLAIN_HREF.containsMatchIn(svg)) return svg
        val linked = svg.replace(PLAIN_HREF, "xlink:href=")
        return if (linked.contains("xmlns:xlink")) linked
        else linked.replaceFirst(SVG_TAG, """<svg xmlns:xlink="http://www.w3.org/1999/xlink"""")
    }

    private fun run(vararg cmd: String): String? {
        // Output to a file, so a tool that hangs can't block the read past the timeout
        val output = File.createTempFile("icon", ".out")
        try {
            val process =
                ProcessBuilder(*cmd)
                    .redirectOutput(output)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start()
            if (!process.waitFor(15, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                return null
            }
            return output.readText().takeIf { process.exitValue() == 0 }
        } finally {
            output.delete()
        }
    }

    // The version changes when the way icons are made does, so old renders aren't reused
    private fun cacheKey(src: File) = sha1("2:${src.path}:${src.lastModified()}")

    private fun sha1(s: String): String =
        MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") {
            "%02x".format(it)
        }
}
