package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scroll.ScrollbarThickness
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scroll.appScrollbarStyle
import kotlinx.coroutines.flow.drop

private val ContentPadding = 16.dp

@Composable
fun ConfigEditor(
    rawConfig: String,
    isEditable: Boolean,
    onConfigChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    showKeys: Boolean = false,
) {
    val state = rememberTextFieldState(rawConfig)
    // Texts sent up that rawConfig may still echo back, so a late echo can't replace newer typing
    val pendingEchoes = remember { ArrayDeque<String>() }
    val currentOnConfigChange by rememberUpdatedState(onConfigChange)

    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }
            .drop(1)
            .collect {
                pendingEchoes.addLast(it)
                currentOnConfigChange(it)
            }
    }

    LaunchedEffect(rawConfig) {
        val echoIndex = pendingEchoes.indexOf(rawConfig)
        if (echoIndex >= 0) {
            repeat(echoIndex + 1) { pendingEchoes.removeFirst() }
            return@LaunchedEffect
        }
        if (rawConfig == state.text.toString()) return@LaunchedEffect
        // Loaded, reformatted on save, or a live update: keep the cursor where it was
        val selection = state.selection
        state.edit {
            replace(0, length, rawConfig)
            this.selection =
                TextRange(
                    selection.start.coerceAtMost(rawConfig.length),
                    selection.end.coerceAtMost(rawConfig.length),
                )
        }
        pendingEchoes.clear()
    }

    val scrollState = rememberScrollState()
    val scrollbarStyle = appScrollbarStyle()
    val lightBackground = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Box(
        modifier =
            modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).clipToBounds(),
    ) {
        BasicTextField(
            state = state,
            modifier =
                Modifier.fillMaxSize().padding(ContentPadding).padding(end = ScrollbarThickness),
            readOnly = !isEditable,
            textStyle =
                TextStyle(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = FontFamily.Monospace,
                ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            outputTransformation =
                remember(showKeys, lightBackground) {
                    ConfigOutputTransformation(showKeys, lightBackground)
                },
            scrollState = scrollState,
        )

        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(scrollState),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            style = scrollbarStyle,
        )
    }
}
