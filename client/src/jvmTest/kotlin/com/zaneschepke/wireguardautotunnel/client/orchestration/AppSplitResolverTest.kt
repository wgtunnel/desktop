package com.zaneschepke.wireguardautotunnel.client.orchestration

import com.zaneschepke.wireguardautotunnel.client.domain.enums.TunnelMode
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppSplitRules
import com.zaneschepke.wireguardautotunnel.client.domain.model.GeneralSettings
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelConfig
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppMatchDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppSplitDto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class AppSplitResolverTest {

    private val curl = AppIdentity(AppIdentity.EXECUTABLE, "/usr/bin/curl")
    private val firefox = AppIdentity(AppIdentity.DESKTOP, "org.mozilla.firefox")

    private val tunnel =
        TunnelConfig(
            id = 1,
            name = "home",
            quickConfig = "",
            appSplit = AppSplitRules(AppSplitRules.Mode.EXCLUDE, listOf(curl)),
        )
    private val global =
        TunnelConfig(
            id = 2,
            name = TunnelConfig.GLOBAL_CONFIG_NAME,
            quickConfig = "",
            appSplit = AppSplitRules(AppSplitRules.Mode.INCLUDE, listOf(firefox)),
        )

    @Test
    fun `uses the tunnel's own rules`() {
        assertEquals(
            AppSplitDto(AppSplitDto.Mode.EXCLUDE, listOf(AppMatchDto("exe", "/usr/bin/curl"))),
            AppSplitResolver.resolve(tunnel, global, GeneralSettings()),
        )
    }

    @Test
    fun `global split replaces the tunnel's rules`() {
        val general = GeneralSettings(isGlobalSplitTunnelEnabled = true)
        assertEquals(
            AppSplitDto(
                AppSplitDto.Mode.INCLUDE,
                listOf(AppMatchDto("desktop", "org.mozilla.firefox")),
            ),
            AppSplitResolver.resolve(tunnel, global, general),
        )
        assertNull(AppSplitResolver.resolve(tunnel, null, general))
    }

    @Test
    fun `nothing is split in proxy mode`() {
        assertNull(
            AppSplitResolver.resolve(
                tunnel,
                global,
                GeneralSettings(tunnelMode = TunnelMode.PROXY),
            ),
        )
    }

    @Test
    fun `an empty list or off splits nothing`() {
        listOf(AppSplitRules.Mode.OFF, AppSplitRules.Mode.INCLUDE, AppSplitRules.Mode.EXCLUDE)
            .forEach { mode ->
                val empty = tunnel.copy(appSplit = AppSplitRules(mode, emptyList()))
                assertNull(AppSplitResolver.resolve(empty, global, GeneralSettings()))
            }
        val off = tunnel.copy(appSplit = AppSplitRules(AppSplitRules.Mode.OFF, listOf(curl)))
        assertNull(AppSplitResolver.resolve(off, global, GeneralSettings()))
    }

    @Test
    fun `fingerprint changes with the rules`() {
        val a = AppSplitDto(AppSplitDto.Mode.EXCLUDE, listOf(AppMatchDto("exe", "/a")))
        assertEquals(a.fingerprint(), a.copy().fingerprint())
        assertNotEquals(a.fingerprint(), a.copy(mode = AppSplitDto.Mode.INCLUDE).fingerprint())
        assertNotEquals(a.fingerprint(), a.copy(apps = emptyList()).fingerprint())
        val blockOnly = AppSplitDto(block = listOf(AppMatchDto("exe", "/opt/vendor/telemetry")))
        assertEquals(blockOnly.fingerprint(), blockOnly.copy().fingerprint())
        assertNotEquals(blockOnly.fingerprint(), blockOnly.copy(block = emptyList()).fingerprint())
    }

    private val telemetry = AppIdentity(AppIdentity.EXECUTABLE, "/opt/vendor/telemetry")

    @Test
    fun `blocked apps ride along with the split`() {
        val general = GeneralSettings(blockedApps = listOf(telemetry))
        assertEquals(
            AppSplitDto(
                AppSplitDto.Mode.EXCLUDE,
                listOf(AppMatchDto("exe", "/usr/bin/curl")),
                block = listOf(AppMatchDto("exe", "/opt/vendor/telemetry")),
            ),
            AppSplitResolver.resolve(tunnel, global, general),
        )
    }

    @Test
    fun `blocked apps apply without a split`() {
        val unsplit = tunnel.copy(appSplit = AppSplitRules.Off)
        val general = GeneralSettings(blockedApps = listOf(telemetry, telemetry))
        assertEquals(
            AppSplitDto(block = listOf(AppMatchDto("exe", "/opt/vendor/telemetry"))),
            AppSplitResolver.resolve(unsplit, global, general),
        )
        // A list left behind in a mode that's off isn't sent as the daemon would refuse it
        val offWithApps =
            tunnel.copy(appSplit = AppSplitRules(AppSplitRules.Mode.OFF, listOf(curl)))
        assertEquals(
            AppSplitDto(block = listOf(AppMatchDto("exe", "/opt/vendor/telemetry"))),
            AppSplitResolver.resolve(offWithApps, global, general),
        )
    }

    @Test
    fun `blocked apps don't apply in proxy mode`() {
        val general =
            GeneralSettings(tunnelMode = TunnelMode.PROXY, blockedApps = listOf(telemetry))
        assertNull(AppSplitResolver.resolve(tunnel, global, general))
    }
}
