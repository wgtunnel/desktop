package com.zaneschepke.wireguardautotunnel.desktop.ui.common.input

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerKeyboardModifiers
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Shift, and Ctrl or Meta, as held at a press. Read from the press itself so the window's own
 * modifier state goes stale when a key is released while another window has focus.
 */
data class PressKeys(val shift: Boolean, val additive: Boolean) {
    companion object {
        val None = PressKeys(shift = false, additive = false)

        fun of(keys: PointerKeyboardModifiers) =
            PressKeys(keys.isShiftPressed, keys.isCtrlPressed || keys.isMetaPressed)
    }
}

/**
 * Calls [onPress] with the keys held at each press on this element, before any click handler inside
 * it sees the press. Nothing is consumed.
 */
fun Modifier.onPressKeys(onPress: (PressKeys) -> Unit): Modifier =
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type == PointerEventType.Press)
                    onPress(PressKeys.of(event.keyboardModifiers))
            }
        }
    }
