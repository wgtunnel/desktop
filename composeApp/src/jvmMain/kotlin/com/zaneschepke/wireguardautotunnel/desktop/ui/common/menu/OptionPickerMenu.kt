package com.zaneschepke.wireguardautotunnel.desktop.ui.common.menu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.selected
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SurfaceRow
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.raisedSurface
import org.jetbrains.compose.resources.stringResource

data class PickerOption(
    val leadingIcon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val selected: Boolean = false,
    val description: String? = null,
    val enabled: Boolean = true,
    val inactiveReason: String? = null,
)

@Composable
fun OptionPickerMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    options: List<PickerOption>,
    modifier: Modifier = Modifier,
    title: String? = null,
    description: String? = null,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = modifier.widthIn(min = 320.dp, max = 420.dp),
        containerColor = MaterialTheme.colorScheme.raisedSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        if (title != null || description != null) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                title?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                description?.let { DescriptionText(it) }
            }
            HorizontalDivider()
        }
        options.forEachIndexed {
            index,
            (
                val leadingIcon,
                val label,
                val onClick,
                val selected,
                val description1 = description,
                val enabled,
                val inactiveReason) ->
            SurfaceRow(
                title = label,
                onClick = onClick,
                leading = { Icon(imageVector = leadingIcon, contentDescription = null) },
                trailing =
                    if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = stringResource(Res.string.selected),
                            )
                        }
                    } else null,
                description = description1?.let { { DescriptionText(it) } },
                enabled = enabled,
                inactiveReason = inactiveReason,
            )
            if (index != options.lastIndex) HorizontalDivider()
        }
    }
}
