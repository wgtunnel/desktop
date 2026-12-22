package com.zaneschepke.wireguardautotunnel.desktop.ui.common.button

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.Disabled
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.selectedTint

val LocalRowEnabled = compositionLocalOf { true }

@Composable
fun SurfaceRow(
    title: AnnotatedString,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    description: @Composable (() -> Unit)? = null,
    inactiveReason: String? = null,
    expandedContent: @Composable (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    selected: Boolean = false,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable ((Modifier) -> Unit)? = null,
    titleContent: @Composable (() -> Unit)? = null,
) {
    val density = LocalDensity.current
    var leadingPadding by remember { mutableStateOf(0.dp) }
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(
                    if (selected) MaterialTheme.colorScheme.selectedTint
                    else MaterialTheme.colorScheme.surface,
                )
                .combinedClickable(
                    onClick = onClick ?: {},
                    onLongClick = onLongClick,
                    enabled = enabled && onClick != null,
                    interactionSource = interactionSource,
                    indication =
                        null, // we add the ripple manually below so it covers the whole row
                )
                .indication(interactionSource, ripple())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .defaultMinSize(minHeight = 48.dp)
                .animateContentSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) LocalContentColor.current else Disabled,
            LocalRowEnabled provides enabled,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
            ) {
                if (leading != null) {
                    Row(
                        modifier =
                            Modifier.onSizeChanged {
                                leadingPadding = with(density) { it.width.toDp() }
                            },
                    ) {
                        leading()
                        Spacer(Modifier.width(16.dp))
                    }
                }

                Column(
                    modifier = Modifier.weight(1f).padding(end = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (titleContent != null) titleContent()
                    else
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (enabled) MaterialTheme.colorScheme.onSurface else Disabled,
                        )
                    if (description != null) description()
                    if (inactiveReason != null) InactiveNote(inactiveReason)
                }

                if (trailing != null) {
                    trailing(Modifier)
                }
            }

            if (expandedContent != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = leadingPadding, top = 4.dp),
                ) {
                    expandedContent()
                }
            }
        }
    }
}

// String overload (unchanged)
@Composable
fun SurfaceRow(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    description: @Composable (() -> Unit)? = null,
    inactiveReason: String? = null,
    expandedContent: @Composable (() -> Unit)? = null,
    onLongClick: () -> Unit = {},
    enabled: Boolean = true,
    selected: Boolean = false,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable ((Modifier) -> Unit)? = null,
    titleContent: @Composable (() -> Unit)? = null,
) {
    SurfaceRow(
        title = AnnotatedString(title),
        modifier = modifier,
        onClick = onClick,
        description = description,
        inactiveReason = inactiveReason,
        expandedContent = expandedContent,
        onLongClick = onLongClick,
        enabled = enabled,
        selected = selected,
        leading = leading,
        trailing = trailing,
        titleContent = titleContent,
    )
}

@Composable
private fun InactiveNote(reason: String) {
    // Inline so wrapped lines start under the icon, like the rest of the description
    val text = buildAnnotatedString {
        // Blank so screen readers read only the reason
        appendInlineContent(NOTE_ICON_ID, " ")
        append(" ")
        append(reason)
    }
    val icon =
        InlineTextContent(Placeholder(14.sp, 14.sp, PlaceholderVerticalAlign.TextCenter)) {
            Icon(
                Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    Text(
        text = text,
        inlineContent = mapOf(NOTE_ICON_ID to icon),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

private const val NOTE_ICON_ID = "inactive_note_icon"
