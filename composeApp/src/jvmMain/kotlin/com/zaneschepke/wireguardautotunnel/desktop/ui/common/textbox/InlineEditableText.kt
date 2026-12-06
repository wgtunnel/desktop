package com.zaneschepke.wireguardautotunnel.desktop.ui.common.textbox

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.launch

@Composable
fun InlineEditableTitle(
    text: String,
    onCommit: suspend (String) -> Boolean,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    var value by remember { mutableStateOf(TextFieldValue(text)) }
    var focused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(text) { if (!focused) value = TextFieldValue(text) }

    fun commit() {
        val name = value.text.trim()
        if (name.isEmpty() || name == text) {
            value = TextFieldValue(text)
            return
        }
        scope.launch { if (!onCommit(name)) value = TextFieldValue(text) }
    }

    BasicTextField(
        value = value,
        onValueChange = { value = it },
        textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        singleLine = true,
        modifier =
            modifier
                .fillMaxWidth()
                .onFocusChanged {
                    if (focused && !it.isFocused) commit()
                    focused = it.isFocused
                }
                .onPreviewKeyEvent {
                    when (it.key) {
                        Key.Enter,
                        Key.NumPadEnter -> {
                            if (it.type == KeyEventType.KeyDown) focusManager.clearFocus()
                            true
                        }
                        Key.Escape -> {
                            if (it.type == KeyEventType.KeyDown) {
                                value = TextFieldValue(text)
                                focusManager.clearFocus()
                            }
                            true
                        }
                        else -> false
                    }
                },
    )
}

@Composable
fun InlineRenameField(
    text: String,
    onCommit: (String) -> Unit,
    onDone: () -> Unit,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    var value by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    var done by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    fun finish(commit: Boolean) {
        if (done) return
        done = true
        val name = value.text.trim()
        if (commit && name.isNotEmpty() && name != text) onCommit(name)
        onDone()
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    BasicTextField(
        value = value,
        onValueChange = { value = it },
        textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        singleLine = true,
        modifier =
            modifier
                .focusRequester(focusRequester)
                .onFocusChanged {
                    if (it.isFocused) focused = true else if (focused) finish(commit = true)
                }
                // Consumed so Enter doesn't also open the row and Escape doesn't leave selection
                .onPreviewKeyEvent {
                    when (it.key) {
                        Key.Enter,
                        Key.NumPadEnter -> {
                            if (it.type == KeyEventType.KeyDown) finish(commit = true)
                            true
                        }
                        Key.Escape -> {
                            if (it.type == KeyEventType.KeyDown) finish(commit = false)
                            true
                        }
                        else -> false
                    }
                },
    )
}
