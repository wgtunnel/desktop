package com.zaneschepke.wireguardautotunnel.desktop.apps

import co.touchlab.kermit.Logger
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.WString
import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

internal object WinStoreApps {
    private val log = Logger.withTag("WinStoreApps")

    private const val PACKAGES_KEY =
        """Software\Classes\Local Settings\Software\Microsoft\Windows\CurrentVersion\AppModel\Repository\Packages"""

    /**
     * The packaged apps that show in Start. Frameworks, resource packages and system packages are
     * left out, and only the newest version of a package is listed. Null when the repository can't
     * be read.
     */
    fun list(): List<StoreApp>? = runCatching {
        val root = WinReg.HKEY_CURRENT_USER
        if (!Advapi32Util.registryKeyExists(root, PACKAGES_KEY)) return emptyList()
        val newest = mutableMapOf<String, StorePackage>()
        for (fullName in Advapi32Util.registryGetKeys(root, PACKAGES_KEY)) {
            // One package that can't be read (mid-update, access denied) leaves out only itself
            val pkg =
                runCatching { packageFolder(fullName)?.let { readManifest(fullName, it) } }
                    .onFailure { log.d(it) { "Skipping package $fullName" } }
                    .getOrNull() ?: continue
            val current = newest[pkg.family]
            if (current == null || compareVersions(pkg.version, current.version) > 0) {
                newest[pkg.family] = pkg
            }
        }
        newest.values.mapNotNull {
            (val fullName, val identity, val folder, val appName, val appLogo, val logo1 = logo) ->
            val name =
                runCatching { resolve(fullName, identity, appName) }.getOrNull()
                    ?: return@mapNotNull null
            // A sparse package keeps its images in the app's own folder
            val folders = listOfNotNull(folder, rootFolder(fullName)).distinct()
            val logo =
                listOfNotNull(appLogo, logo1).firstNotNullOfOrNull { rel ->
                    folders.firstNotNullOfOrNull { logoFile(it, rel) }
                }
            StoreApp(name = name, folder = folder.path, logo = logo?.path)
        }
    }
        .onFailure { log.w(it) { "Store app read failed" } }
        .getOrNull()

    /**
     * The folder holding a package's manifest, Get-AppxPackage's InstallLocation. The registry's
     * PackageRootFolder is the same folder, except for a sparse package (like Copilot, OneDrive's
     * Photos), where it's the app's own folder outside WindowsApps.
     */
    private fun packageFolder(fullName: String): File? {
        val buf = CharArray(1024)
        val len = IntByReference(buf.size)
        if (
            runCatching { kernel32.GetPackagePathByFullName(WString(fullName), len, buf) }
                .getOrNull() == 0
        ) {
            return File(Native.toString(buf))
        }
        return rootFolder(fullName)
    }

    private fun rootFolder(fullName: String): File? = runCatching {
        Advapi32Util.registryGetStringValue(
            WinReg.HKEY_CURRENT_USER,
            "$PACKAGES_KEY\\$fullName",
            "PackageRootFolder",
        )
    }
        .getOrNull()
        ?.let(::File)

    private data class StorePackage(
        val fullName: String,
        val family: String,
        val identity: String,
        val version: String,
        val folder: File,
        val appName: String,
        val appLogo: String?,
        val logo: String?,
    )

    // PackageFullName is Name_Version_Arch_ResourceId_PublisherId, the family Name_PublisherId
    private fun readManifest(fullName: String, folder: File): StorePackage? {
        val manifest = File(folder, "AppxManifest.xml")
        if (!manifest.isFile) return null
        val doc =
            DocumentBuilderFactory.newInstance()
                .apply {
                    isNamespaceAware = false
                    setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                }
                .newDocumentBuilder()
                .parse(manifest)
        val props = doc.byLocalName("Properties").firstOrNull()
        val flag = { tag: String ->
            props?.byLocalName(tag)?.firstOrNull()?.textContent?.trim().equals("true", true)
        }
        if (flag("Framework") || flag("ResourcePackage")) return null
        // System packages (Settings, the shell) live under the Windows folder
        if (WindowsAppCatalog.isSystemPath(folder.path)) return null
        val identity = doc.byLocalName("Identity").firstOrNull() ?: return null
        // The first app Start lists: AppListEntry="none" keeps one out of Start
        val visual =
            doc.byLocalName("Application").firstNotNullOfOrNull { a ->
                a.byLocalName("VisualElements").firstOrNull()?.takeIf {
                    !it.getAttribute("AppListEntry").equals("none", true) &&
                        it.getAttribute("DisplayName").isNotBlank()
                }
            } ?: return null
        val parts = fullName.split('_')
        return StorePackage(
            fullName = fullName,
            family = "${parts.first()}_${parts.last()}",
            identity = identity.getAttribute("Name"),
            version = identity.getAttribute("Version"),
            folder = folder,
            appName = visual.getAttribute("DisplayName"),
            // The icon Start lists the app with. The package logo is the Store's, which some
            // packages make their splash screen (like Windows Security).
            appLogo = visual.getAttribute("Square44x44Logo").takeIf { it.isNotBlank() },
            logo = props?.byLocalName("Logo")?.firstOrNull()?.textContent?.trim(),
        )
    }

    private fun org.w3c.dom.Node.byLocalName(name: String): List<Element> {
        val out = mutableListOf<Element>()
        val nodes =
            (this as? org.w3c.dom.Document)?.getElementsByTagName("*")
                ?: (this as Element).getElementsByTagName("*")
        for (i in 0 until nodes.length) {
            val e = nodes.item(i) as? Element ?: continue
            if (e.tagName.substringAfter(':') == name) out += e
        }
        return out
    }

    internal fun compareVersions(a: String, b: String): Int {
        val x = a.split('.').map { it.toIntOrNull() ?: 0 }
        val y = b.split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(x.size, y.size)) {
            val c = x.getOrElse(i) { 0 }.compareTo(y.getOrElse(i) { 0 })
            if (c != 0) return c
        }
        return 0
    }

    // The manifest names the logo, the folder holds it at several scales
    private fun logoFile(folder: File, rel: String): File? {
        val file = File(folder, rel.replace('/', '\\'))
        val dir = file.parentFile ?: return null
        val pick = pickLogo(file.name, dir.list()?.toList().orEmpty()) { File(dir, it).length() }
        return pick?.let { File(dir, it) }
    }

    private val LOGO_VARIANT = Regex("""^\.(?:targetsize-(\d+)|scale-(\d+))(_altform-unplated)?$""")

    private class LogoVariant(
        val file: String,
        val target: Int?,
        val scale: Int?,
        val unplated: Boolean,
    )

    internal fun pickLogo(name: String, names: List<String>, size: (String) -> Long): String? {
        val base = name.substringBeforeLast('.')
        val ext = name.substringAfterLast('.', "")
        val variants = names.mapNotNull { f ->
            if (f.length <= base.length + ext.length + 1) return@mapNotNull null
            if (!f.startsWith(base, true) || !f.endsWith(".$ext", true)) return@mapNotNull null
            val q = f.substring(base.length, f.length - ext.length - 1).lowercase(Locale.ROOT)
            val m = LOGO_VARIANT.matchEntire(q) ?: return@mapNotNull null
            LogoVariant(
                f,
                m.groupValues[1].toIntOrNull(),
                m.groupValues[2].toIntOrNull(),
                m.groupValues[3].isNotEmpty(),
            )
        }
        val targets = variants.filter { it.target != null }
        return bestTarget(targets.filter { it.unplated })
            ?: bestTarget(targets.filter { !it.unplated })
            ?: variants.filter { it.scale != null }.maxByOrNull { it.scale!! }?.file
            ?: names.firstOrNull { it.equals(name, true) }
            ?: names
                .filter {
                    it.startsWith("$base.", true) &&
                        it.endsWith(".$ext", true) &&
                        !it.contains("contrast-", true)
                }
                .maxByOrNull(size)
    }

    private fun bestTarget(list: List<LogoVariant>): String? =
        (list.filter { it.target!! >= 64 }.minByOrNull { it.target!! }
                ?: list.maxByOrNull { it.target!! })
            ?.file

    @Suppress("FunctionName")
    internal interface ShlwapiExt : StdCallLibrary {
        fun SHLoadIndirectString(
            pszSource: WString,
            pszOutBuf: CharArray,
            cchOutBuf: Int,
            ppvReserved: Pointer?,
        ): Int
    }

    @Suppress("FunctionName")
    internal interface Kernel32Ext : StdCallLibrary {
        fun GetPackagePathByFullName(
            packageFullName: WString,
            pathLength: IntByReference,
            path: CharArray,
        ): Int
    }

    private val shlwapi: ShlwapiExt by lazy { Native.load("shlwapi", ShlwapiExt::class.java) }

    private val kernel32: Kernel32Ext by lazy { Native.load("kernel32", Kernel32Ext::class.java) }

    /** A manifest's display name, `ms-resource:` ones looked up in the package's resources. */
    private fun resolve(fullName: String, identity: String, raw: String): String? {
        if (!raw.startsWith("ms-resource:", ignoreCase = true)) return raw.trim()
        val key = raw.substringAfter(':')
        val uris =
            when {
                key.startsWith("//") -> listOf("ms-resource:$key")
                key.startsWith("/") -> listOf("ms-resource://$identity$key")
                key.contains('/') ->
                    listOf("ms-resource://$identity/$key", "ms-resource://$identity/resources/$key")
                else ->
                    listOf("ms-resource://$identity/resources/$key", "ms-resource://$identity/$key")
            }
        for (uri in uris) {
            val buf = CharArray(512)
            val hr = shlwapi.SHLoadIndirectString(WString("@{$fullName?$uri}"), buf, buf.size, null)
            if (hr == 0)
                Native.toString(buf)
                    .trim()
                    .takeIf { it.isNotEmpty() }
                    ?.let {
                        return it
                    }
        }
        return null
    }
}
