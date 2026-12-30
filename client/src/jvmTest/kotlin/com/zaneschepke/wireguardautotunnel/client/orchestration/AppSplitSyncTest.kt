package com.zaneschepke.wireguardautotunnel.client.orchestration

import com.zaneschepke.wireguardautotunnel.client.domain.enums.TunnelMode
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppSplitRules
import com.zaneschepke.wireguardautotunnel.client.domain.model.GeneralSettings
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelConfig
import com.zaneschepke.wireguardautotunnel.client.domain.repository.GeneralSettingRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelRepository
import com.zaneschepke.wireguardautotunnel.client.service.BackendService
import com.zaneschepke.wireguardautotunnel.client.service.TunnelService
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppSplitDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppSplitSupportDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.BackendStatus
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.KillSwitchConfigDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelEventDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelState
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelStatus
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.BootstrapDnsModeRequest
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.StartTunnelRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout

class AppSplitSyncTest {

    private val curl =
        AppSplitRules(
            AppSplitRules.Mode.EXCLUDE,
            listOf(AppIdentity(AppIdentity.EXECUTABLE, "/usr/bin/curl")),
        )
    private val firefox =
        AppSplitRules(
            AppSplitRules.Mode.EXCLUDE,
            listOf(AppIdentity(AppIdentity.DESKTOP, "org.mozilla.firefox")),
        )

    private class FakeBackend(val status: MutableStateFlow<BackendStatus>) : BackendService {
        override suspend fun setKillSwitch(enabled: Boolean, config: KillSwitchConfigDto?) =
            Result.success(Unit)

        override suspend fun setBootstrapDnsMode(mode: BootstrapDnsModeRequest) =
            Result.success(Unit)

        override suspend fun setLocalNetworks(networks: Set<String>) = Result.success(Unit)

        override suspend fun getStatus() = Result.success(status.value)

        override suspend fun getAppSplitSupport() = Result.success(AppSplitSupportDto(true))

        override fun statusFlow(): Flow<BackendStatus> = status

        override fun events(): Flow<TunnelEventDto> = emptyFlow()
    }

    private class FakeTunnels(val tunnels: MutableStateFlow<List<TunnelConfig>>) :
        TunnelRepository {
        override val flow = tunnels
        override val userTunnelsFlow = tunnels
        override val globalTunnelFlow = MutableStateFlow<TunnelConfig?>(null)

        override suspend fun getAll() = tunnels.value

        override suspend fun save(tunnel: TunnelConfig) = Unit

        override suspend fun saveAll(tunnels: List<TunnelConfig>) = Unit

        override suspend fun updateAll(tunnels: List<TunnelConfig>) = Unit

        override suspend fun delete(id: Long) = Unit

        override suspend fun deleteByName(name: String) = Unit

        override suspend fun getById(id: Long) = tunnels.value.firstOrNull { it.id == id }

        override suspend fun getTunnelByName(name: String): TunnelConfig? = null

        override suspend fun count() = tunnels.value.size

        override suspend fun findByTunnelName(name: String): TunnelConfig? = null

        override suspend fun delete(ids: List<Long>) = Unit

        override suspend fun updatePrimaryTunnel(tunnel: TunnelConfig?) = Unit

        override suspend fun updateEthernetTunnel(tunnel: TunnelConfig?) = Unit

        override suspend fun setDdnsTunnel(id: Long, enabled: Boolean) = Unit

        override suspend fun updateAppSplit(id: Long, rules: AppSplitRules) = Unit

        override suspend fun ensureGlobalConfigExists() = Unit
    }

    private class FakeSettings : GeneralSettingRepository {
        override val flow = MutableStateFlow(GeneralSettings())

        override suspend fun get() = flow.value

        override suspend fun updateRestoreTunnelOnBoot(enabled: Boolean) = Unit

        override suspend fun updateLaunchAtLogin(enabled: Boolean) = Unit

        override suspend fun updateTunnelMode(mode: TunnelMode) = Unit

        override suspend fun updateGlobalAmneziaEnabled(enabled: Boolean) = Unit

        override suspend fun updateGlobalSplitTunnelEnabled(enabled: Boolean) = Unit

        override suspend fun updateBlockedApps(apps: List<AppIdentity>) = Unit

        override suspend fun updateLastNotifiedUpdateVersion(version: String?) = Unit

        override suspend fun updatePacketTtl(ttl: Int?) = Unit
    }

    private class FakeTunnelService(var fail: Boolean) : TunnelService {
        val pushes = mutableListOf<AppSplitDto?>()

        override suspend fun startTunnel(id: Long, request: StartTunnelRequest) =
            Result.success(Unit)

        override suspend fun stopTunnel(id: Long) = Result.success(Unit)

        override suspend fun updateAppSplit(id: Long, appSplit: AppSplitDto?): Result<Unit> {
            pushes += appSplit
            return if (fail) Result.failure(IllegalStateException("down")) else Result.success(Unit)
        }
    }

    private class Harness(scope: CoroutineScope, rules: AppSplitRules, fail: Boolean = false) {
        val tunnels =
            MutableStateFlow(
                listOf(TunnelConfig(id = 1, name = "a", quickConfig = "", appSplit = rules)),
            )
        val status = MutableStateFlow(BackendStatus())
        val service = FakeTunnelService(fail)
        val pushes
            get() = service.pushes

        init {
            AppSplitSync(FakeBackend(status), FakeTunnels(tunnels), FakeSettings(), service, scope)
        }

        fun running(dto: AppSplitDto?, uptime: Long = 0) {
            status.value =
                BackendStatus(
                    activeTunnels =
                        listOf(
                            TunnelStatus(
                                id = 1,
                                name = "a",
                                state = TunnelState.HEALTHY,
                                uptime = uptime,
                                appSplitFingerprint = dto?.fingerprint(),
                            ),
                        ),
                )
        }

        fun dto(rules: AppSplitRules) =
            AppSplitResolver.resolve(
                tunnels.value.first().copy(appSplit = rules),
                null,
                GeneralSettings(),
            )

        fun saveRules(rules: AppSplitRules) {
            tunnels.value = tunnels.value.map { it.copy(appSplit = rules) }
        }

        suspend fun awaitPushes(count: Int) {
            withTimeout(5.minutes) { while (pushes.size < count) delay(100) }
            // Room for a wrong extra push to show up
            delay(1.seconds)
        }
    }

    // Virtual time, so the real retry and confirm delays take no time
    private fun test(block: suspend TestScope.() -> Unit) = runTest { block() }

    @Test
    fun `a rule change is pushed once, even before the status catches up`() = test {
        val h = Harness(backgroundScope, curl)
        h.running(h.dto(curl))
        h.saveRules(firefox)
        h.awaitPushes(1)
        // Stats keep the status coming with the old rules for a moment
        h.running(h.dto(curl), uptime = 5)
        delay(1.seconds)
        assertEquals(listOf(h.dto(firefox)), h.pushes.toList())
        h.running(h.dto(firefox), uptime = 6)
        delay(1.minutes)
        assertEquals(1, h.pushes.size)
    }

    @Test
    fun `rules the daemon failed to apply are sent again`() = test {
        val h = Harness(backgroundScope, curl)
        h.running(h.dto(curl))
        delay(1.seconds)
        assertEquals(0, h.pushes.size)
        // The status marks rules that didn't apply with a fingerprint no rules have
        h.status.value =
            h.status.value.copy(
                activeTunnels =
                    h.status.value.activeTunnels.map { it.copy(appSplitFingerprint = "unapplied") },
            )
        h.awaitPushes(1)
        assertEquals(listOf(h.dto(curl)), h.pushes.toList())
    }

    @Test
    fun `a failing push is retried less and less often until it goes through`() = test {
        val h = Harness(backgroundScope, curl, fail = true)
        h.running(null)
        // 2, 4, 8, 16, 32 s apart: 6 tries in two minutes, where a fixed 2 s would make 60
        delay(2.minutes)
        assertEquals(6, h.pushes.size)
        h.service.fail = false
        h.awaitPushes(7)
        h.running(h.dto(curl), uptime = 1)
        delay(5.minutes)
        assertEquals(7, h.pushes.size)
        assert(h.pushes.all { it == h.dto(curl) })
    }

    @Test
    fun `rules pushed but never shown are sent again after the wait`() = test {
        val h = Harness(backgroundScope, curl)
        h.running(h.dto(curl))
        h.saveRules(firefox)
        h.awaitPushes(1)
        // The tunnel restarted from an older plan before the status showed the push: it keeps
        // reporting the old rules, which a plain "already sent" would trust for good
        h.running(h.dto(curl), uptime = 5)
        h.awaitPushes(2)
        assertEquals(listOf(h.dto(firefox), h.dto(firefox)), h.pushes.toList())
        h.running(h.dto(firefox), uptime = 6)
        delay(1.minutes)
        assertEquals(2, h.pushes.size)
    }
}
