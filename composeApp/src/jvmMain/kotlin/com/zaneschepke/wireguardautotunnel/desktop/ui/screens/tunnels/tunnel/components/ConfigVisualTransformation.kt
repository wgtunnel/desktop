package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/** Highlights a config, and masks its private and preshared keys unless [showKeys]. */
class ConfigVisualTransformation(private val showKeys: Boolean = false) : VisualTransformation {
    private val headerRegex = "\\[(Interface|Peer)]".toRegex()
    private val keyRegex = "(?m)^[a-zA-Z0-9]+(?=\\s*=)".toRegex()
    private val commentRegex = "#.*".toRegex()

    override fun filter(text: AnnotatedString): TransformedText {
        val rawText = text.text
        // Each masked character replaces exactly one, so offsets stay identical
        val shown =
            if (showKeys) rawText
            else
                secretRegex.replace(rawText) { match ->
                    val value = match.groups[2]!!
                    val start = value.range.first - match.range.first
                    val end = value.range.last + 1 - match.range.first
                    match.value.substring(0, start) +
                        "•".repeat(value.value.length) +
                        match.value.substring(end)
                }
        val builder = AnnotatedString.Builder(shown)

        // Headers
        headerRegex.findAll(rawText).forEach {
            builder.addStyle(
                SpanStyle(color = Color(0xFFBB86FC), fontWeight = FontWeight.Bold),
                it.range.first,
                it.range.last + 1,
            )
        }

        // Keys
        keyRegex.findAll(rawText).forEach {
            builder.addStyle(
                SpanStyle(color = Color(0xFF03DAC5)),
                it.range.first,
                it.range.last + 1,
            )
        }

        // Comments
        commentRegex.findAll(rawText).forEach { match ->
            val trimmed = match.value.trimEnd()
            if (trimmed.isNotEmpty()) {
                builder.addStyle(
                    SpanStyle(color = Color.Gray, fontStyle = FontStyle.Italic),
                    match.range.first,
                    match.range.first + trimmed.length,
                )
            }
        }

        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }

    companion object {
        private val secretRegex =
            "(?im)^([ \\t]*(?:PrivateKey|PresharedKey|PreSharedKey)[ \\t]*=[ \\t]*)(\\S.*?)[ \\t]*$"
                .toRegex()

        fun hasSecrets(text: String): Boolean = secretRegex.containsMatchIn(text)
    }
}
