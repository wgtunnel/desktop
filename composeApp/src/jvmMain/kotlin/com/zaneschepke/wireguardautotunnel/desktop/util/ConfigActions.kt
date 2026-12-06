package com.zaneschepke.wireguardautotunnel.desktop.util

import com.wgtunnel.parser.Config
import com.wgtunnel.parser.InterfaceSection
import com.wgtunnel.parser.crypto.Key

object ConfigActions {

    data class RotatedKeys(val config: String, val publicKey: String)

    fun rotateKeys(text: String): RotatedKeys {
        val config = Config.parseQuickString(text)
        val privateKey = Key.generatePrivateKey().toBase64()
        val updated = config.copy(`interface` = config.`interface`.copy(privateKey = privateKey))
        return RotatedKeys(
            updated.asQuickString(),
            Config.generatePublicKeyFromPrivateKey(privateKey),
        )
    }

    fun isAmneziaCompatibilitySet(text: String): Boolean? = runCatching {
        Config.parseQuickString(text).`interface`.isAmneziaCompatibilitySet()
    }
        .getOrNull()

    fun toggleAmneziaCompatibility(text: String): String {
        val config = Config.parseQuickString(text)
        val iface = config.`interface`
        val updated =
            if (iface.isAmneziaCompatibilitySet()) iface.withoutAmnezia()
            else
                iface.copy(
                    jC = 4,
                    jMin = 40,
                    jMax = 70,
                    s1 = 0,
                    s2 = 0,
                    s3 = 0,
                    s4 = 0,
                    h1 = "1",
                    h2 = "2",
                    h3 = "3",
                    h4 = "4",
                )
        return config.copy(`interface` = updated).asQuickString()
    }

    private fun InterfaceSection.isAmneziaCompatibilitySet(): Boolean =
        jC != null &&
            (s1 ?: 0) == 0 &&
            (s2 ?: 0) == 0 &&
            h1 == "1" &&
            h2 == "2" &&
            h3 == "3" &&
            h4 == "4"

    private fun InterfaceSection.withoutAmnezia(): InterfaceSection =
        copy(
            jC = null,
            jMin = null,
            jMax = null,
            s1 = null,
            s2 = null,
            s3 = null,
            s4 = null,
            h1 = null,
            h2 = null,
            h3 = null,
            h4 = null,
            i1 = null,
            i2 = null,
            i3 = null,
            i4 = null,
            i5 = null,
            headerProtectionKey = null,
            contentPaddingAddition = null,
            rekeyAfterTime = null,
            rekeyTimeout = null,
            rejectAfterTime = null,
            keepaliveTimeout = null,
            maxHandshakeAttempts = null,
            randomTrailers = null,
            disableCookies = null,
        )
}
