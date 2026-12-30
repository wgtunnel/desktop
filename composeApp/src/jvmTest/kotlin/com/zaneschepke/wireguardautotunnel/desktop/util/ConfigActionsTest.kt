package com.zaneschepke.wireguardautotunnel.desktop.util

import com.wgtunnel.parser.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ConfigActionsTest {

    private val key = "yAnz5TF+lXXJte14tji3zlMNq+hd2rYUIgJBgB3fBmk="
    private val peerKey = "xTIBA5rboUvnH4htodjb6e697QjLERt1NAB4mZqp8Dg="

    private fun config(dns: String?, allowed: String, disallowed: String? = null) = buildString {
        appendLine("[Interface]")
        appendLine("PrivateKey = $key")
        appendLine("Address = 10.64.0.2/32")
        if (dns != null) appendLine("DNS = $dns")
        appendLine()
        appendLine("[Peer]")
        appendLine("PublicKey = $peerKey")
        appendLine("AllowedIPs = $allowed")
        if (disallowed != null) appendLine("DisallowedIPs = $disallowed")
        appendLine("Endpoint = 203.0.113.1:51820")
    }

    private fun disallowed(text: String): List<String> =
        Config.parseQuickString(text)
            .peers
            .single()
            .disallowedIPs
            .orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    @Test
    fun `full tunnel gets every local range`() {
        val out = disallowed(ConfigActions.excludeLan(config("1.1.1.1", "0.0.0.0/0, ::/0")))
        listOf("10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16", "169.254.0.0/16", "fe80::/10")
            .forEach { assertTrue(it in out, "$it missing from $out") }
    }

    @Test
    fun `private DNS server stays in the tunnel`() {
        val out = disallowed(ConfigActions.excludeLan(config("192.168.1.53", "0.0.0.0/0")))
        assertFalse("192.168.0.0/16" in out)
        assertTrue("192.168.1.52/32" in out)
        assertTrue("192.168.1.54/31" in out)
    }

    @Test
    fun `only families the peer tunnels whole`() {
        val out = disallowed(ConfigActions.excludeLan(config(null, "0.0.0.0/0")))
        assertTrue(out.none { it.contains(':') }, "$out")
    }

    @Test
    fun `existing DisallowedIPs are kept and not repeated`() {
        val text = config(null, "0.0.0.0/0", disallowed = "203.0.113.0/24, 10.0.0.0/8")
        val out = disallowed(ConfigActions.excludeLan(text))
        assertEquals("203.0.113.0/24", out.first())
        assertEquals(1, out.count { it == "10.0.0.0/8" })
    }
}
