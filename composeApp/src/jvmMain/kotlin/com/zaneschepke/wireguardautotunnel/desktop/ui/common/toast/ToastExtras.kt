package com.zaneschepke.wireguardautotunnel.desktop.ui.common.toast

import com.dokar.sonner.Toast
import com.dokar.sonner.ToasterState
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import kotlin.time.Duration

// The only toast drawn with the heart, whatever its type
const val DONATION_PROMPT_TOAST_ID = "donation_prompt"

data class CommandToastMessage(val description: String, val command: String)

class CopyCommandAction(val contentDescription: String, val onClick: (Toast) -> Unit)

class NavigateAction(val contentDescription: String, val onClick: () -> Unit)

fun ToasterState.showToast(effect: AppSideEffect.ActionableToast, onCopy: (String) -> Unit) {
    show(
        Toast(
            message = CommandToastMessage(effect.message, effect.copyText),
            id = effect.id,
            action = CopyCommandAction(effect.copyLabel) { onCopy(effect.copyText) },
            type = effect.type,
            duration = Duration.INFINITE,
        ),
    )
}

// Not named show, as ToasterState.show would win and render the effect itself. An id keeps the
// toast up until it's dismissed or replaced, otherwise it times out
fun ToasterState.showToast(effect: AppSideEffect.Toast) {
    if (effect.id == null) show(Toast(message = effect.message, type = effect.type))
    else
        show(
            Toast(
                message = effect.message,
                id = effect.id,
                type = effect.type,
                duration = effect.duration,
            ),
        )
}
