package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components

import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight

/** Highlights a config, and masks its private and preshared keys unless [showKeys]. */
class ConfigOutputTransformation(private val showKeys: Boolean = false) : OutputTransformation {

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
        other is ConfigOutputTransformation && other.showKeys == showKeys

    override fun hashCode(): Int = showKeys.hashCode()

    companion object {
        private val headerRegex = "\\[(Interface|Peer)]".toRegex()
        private val keyRegex = "(?m)^[a-zA-Z0-9]+(?=\\s*=)".toRegex()
        private val commentRegex = "#.*".toRegex()
        private val secretRegex =
            "(?im)^([ \\t]*(?:PrivateKey|PresharedKey|PreSharedKey)[ \\t]*=[ \\t]*)(\\S.*?)[ \\t]*$"
                .toRegex()

        private val headerStyle = SpanStyle(color = Color(0xFFBB86FC), fontWeight = FontWeight.Bold)
        private val keyStyle = SpanStyle(color = Color(0xFF03DAC5))
        private val commentStyle = SpanStyle(color = Color.Gray, fontStyle = FontStyle.Italic)

        fun hasSecrets(text: String): Boolean = secretRegex.containsMatchIn(text)
    }
}
