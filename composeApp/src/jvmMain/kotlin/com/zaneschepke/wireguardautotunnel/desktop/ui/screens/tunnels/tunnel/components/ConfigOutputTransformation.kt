package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components

import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.ConfigHeaderColor
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.ConfigHeaderColorLight
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.ConfigKeyColor
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.ConfigKeyColorLight

/**
 * Highlights a config, and masks its private and preshared keys unless [showKeys]. Uses darker
 * highlight colors on a [lightBackground] so they stay readable.
 */
class ConfigOutputTransformation(
    private val showKeys: Boolean = false,
    private val lightBackground: Boolean = false,
) : OutputTransformation {

    private val headerStyle =
        SpanStyle(
            color = if (lightBackground) ConfigHeaderColorLight else ConfigHeaderColor,
            fontWeight = FontWeight.Bold,
        )
    private val keyStyle =
        SpanStyle(color = if (lightBackground) ConfigKeyColorLight else ConfigKeyColor)

    override fun TextFieldBuffer.transformOutput() {
        if (!showKeys) {
            // One bullet per character keeps the masked text the same length
            secretRegex.findAll(asCharSequence()).toList().forEach { match ->
                val value = match.groups[2]!!.range
                replace(value.first, value.last + 1, "•".repeat(value.last + 1 - value.first))
            }
        }
        val text = asCharSequence()
        headerRegex.findAll(text).forEach {
            addStyle(headerStyle, it.range.first, it.range.last + 1)
        }
        keyRegex.findAll(text).forEach { addStyle(keyStyle, it.range.first, it.range.last + 1) }
        commentRegex.findAll(text).forEach { match ->
            val trimmed = match.value.trimEnd()
            if (trimmed.isNotEmpty()) {
                addStyle(commentStyle, match.range.first, match.range.first + trimmed.length)
            }
        }
    }

    override fun equals(other: Any?): Boolean =
        other is ConfigOutputTransformation &&
            other.showKeys == showKeys &&
            other.lightBackground == lightBackground

    override fun hashCode(): Int = 31 * showKeys.hashCode() + lightBackground.hashCode()

    companion object {
        private val headerRegex = "\\[(Interface|Peer)]".toRegex()
        private val keyRegex = "(?m)^[a-zA-Z0-9]+(?=\\s*=)".toRegex()
        private val commentRegex = "#.*".toRegex()
        private val secretRegex =
            "(?im)^([ \\t]*(?:PrivateKey|PresharedKey|PreSharedKey)[ \\t]*=[ \\t]*)(\\S.*?)[ \\t]*$"
                .toRegex()

        private val commentStyle = SpanStyle(color = Color.Gray, fontStyle = FontStyle.Italic)

        fun hasSecrets(text: String): Boolean = secretRegex.containsMatchIn(text)
    }
}
