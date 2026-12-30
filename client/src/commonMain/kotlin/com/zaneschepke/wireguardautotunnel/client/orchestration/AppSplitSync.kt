package com.zaneschepke.wireguardautotunnel.client.orchestration

import co.touchlab.kermit.Logger
import com.zaneschepke.wireguardautotunnel.client.domain.repository.GeneralSettingRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelRepository
import com.zaneschepke.wireguardautotunnel.client.service.BackendService
import com.zaneschepke.wireguardautotunnel.client.service.TunnelService
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppSplitDto
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Keeps the app rules of running tunnels in step with the saved ones, without restarting them.
 * Compares what each tunnel should carry with the fingerprint the daemon reports, so a rule saved
 * while a tunnel was starting, an auto-tunnel start from an older plan, or a daemon restart are all
 * caught the same way.
 */
class AppSplitSync(
    backendService: BackendService,
    tunnelRepository: TunnelRepository,
    settingsRepository: GeneralSettingRepository,
    private val tunnelService: TunnelService,
    private val scope: CoroutineScope,
) {
    private val log = Logger.withTag("AppSplitSync")

    private data class Running(val id: Long, val wanted: AppSplitDto?, val reported: String?)

    // waiting is active until CONFIRM_WAIT has passed since the rules were sent
    private data class Sent(val fingerprint: String?, val waiting: Job)

    // The rules last sent per tunnel, so a push isn't repeated while the status catches up. Only
    // for CONFIRM_WAIT as a tunnel restarted from an older plan before the status showed the push
    // reports the same old rules, and is sent them again once the wait is up.
    private val sent = mutableMapOf<Long, Sent>()

    init {
        @OptIn(FlowPreview::class)
        scope.launch {
            combine(
                    backendService.statusFlow().map {
                        it.activeTunnels.associate { (val id, val appSplitFingerprint) ->
                            id to appSplitFingerprint
                        }
                    },
                    tunnelRepository.flow,
                    settingsRepository.flow,
                ) { running, saved, general ->
                    val global = saved.firstOrNull { it.isGlobalConfig }
                    running.mapNotNull { [id, reported] ->
                        // A tunnel deleted while running keeps its rules until it stops
                        val tunnel = saved.firstOrNull { it.id == id } ?: return@mapNotNull null
                        Running(id, AppSplitResolver.resolve(tunnel, global, general), reported)
                    }
                }
                .distinctUntilChanged()
                .debounce(DEBOUNCE)
                .collectLatest { list ->
                    val ids = list.map { it.id }.toSet()
                    sent.filterKeys { it !in ids }.values.forEach { it.waiting.cancel() }
                    sent.keys.retainAll(ids)
                    // Retried until it goes through or something changes, which cancels this. A
                    // host that keeps failing is asked less and less often.
                    var wait = RETRY_DELAY
                    while (!list.map { sync(it) }.all { it }) {
                        delay(wait)
                        wait = (wait * 2).coerceAtMost(MAX_RETRY_DELAY)
                    }
                }
        }
    }

    /** @return false when the tunnel still needs its rules. */
    private suspend fun sync(tunnel: Running): Boolean {
        val wanted = tunnel.wanted?.fingerprint()
        if (wanted == tunnel.reported) {
            sent.remove(tunnel.id)?.waiting?.cancel()
            return true
        }
        val last = sent[tunnel.id]
        if (last != null && last.fingerprint == wanted && last.waiting.isActive) {
            // Not done until the status shows it: the retry loop looks again
            return false
        }
        tunnelService
            .updateAppSplit(tunnel.id, tunnel.wanted)
            .onSuccess {
                sent
                    .put(tunnel.id, Sent(wanted, scope.launch { delay(CONFIRM_WAIT) }))
                    ?.waiting
                    ?.cancel()
                log.i { "Updated app rules of tunnel ${tunnel.id}" }
            }
            .onFailure { log.w(it) { "Failed to update app rules of tunnel ${tunnel.id}" } }
        // Done once the status reports the rules, which starts the next pass
        return false
    }

    private companion object {
        val DEBOUNCE = 300.milliseconds
        val RETRY_DELAY = 2.seconds
        val MAX_RETRY_DELAY = 1.minutes
        val CONFIRM_WAIT = 5.seconds
    }
}
