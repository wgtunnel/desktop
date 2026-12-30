package com.zaneschepke.wireguardautotunnel.daemon.dto

import com.wgtunnel.backend.state.ActiveTunnel
import kotlin.test.Test
import kotlin.test.assertEquals

class AppSplitStatusTest {
    @Test
    fun `rules that failed to apply report a fingerprint no rules have`() {
        assertEquals(
            UNAPPLIED_APP_SPLIT,
            ActiveTunnel(appSplitFailed = true).toDto(1).appSplitFingerprint,
        )
    }
}
