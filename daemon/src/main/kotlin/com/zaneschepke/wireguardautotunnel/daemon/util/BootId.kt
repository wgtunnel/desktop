package com.zaneschepke.wireguardautotunnel.daemon.util

import co.touchlab.kermit.Logger
import com.wgtunnel.backend.system.WindowsSecurity
import java.io.File
import java.util.concurrent.TimeUnit

/** Identifies the current boot, so state saved before a reboot is never reused after one. */
object BootId {
    private val log = Logger.withTag("BootId")
    private val os = System.getProperty("os.name").orEmpty().lowercase()

    /** Null when it can't be read, which callers treat as a different boot. */
    val current: String? by lazy {
        runCatching {
            when {
                os.contains("win") -> windows()
                os.contains("mac") -> mac()
                else -> File("/proc/sys/kernel/random/boot_id").readText().trim()
            }
        }
            .onFailure { log.w(it) { "Failed to read the boot id" } }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    // "{ sec = 1700000000, usec = 123456 } Mon ..."
    private fun mac(): String? =
        Regex("sec = (\\d+), usec = (\\d+)").find(run("sysctl", "-n", "kern.boottime"))?.let {
            "${it.groupValues[1]}.${it.groupValues[2]}"
        }

    // Windows counts boots in BootId, a DWORD the kernel increments on every start. Formatted
    // as reg.exe prints it, as earlier releases saved it, so their sessions still match.
    private fun windows(): String? = WindowsSecurity.bootId()?.let { "0x${it.toString(16)}" }

    private fun run(vararg cmd: String): String {
        val process = ProcessBuilder(*cmd).redirectErrorStream(true).start()
        val out = process.inputStream.bufferedReader().readText()
        if (!process.waitFor(5, TimeUnit.SECONDS)) process.destroyForcibly()
        return out
    }
}
