package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.appearance.display

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Colorize
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.WebAsset
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dokar.sonner.Toast
import com.dokar.sonner.ToastType
import com.zaneschepke.wireguardautotunnel.client.data.model.DarkBackground
import com.zaneschepke.wireguardautotunnel.client.data.model.Theme
import com.zaneschepke.wireguardautotunnel.client.data.model.TitleBarMode
import com.zaneschepke.wireguardautotunnel.client.data.model.TrayIconAppearance
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.accent_color
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.back
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.choose_accent_color
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.choose_from_image
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.dark_background
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.display_theme
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.not_applied_in_light_mode
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.theme
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.title_bar
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.title_bar_auto_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tray
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tray_icon_color
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.use_system_colors
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.window
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalNavController
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalToaster
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SurfaceRow
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.ThemedSwitch
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.dialog.AccentColorPickerDialog
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.dropdown.LabeledDropdown
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.label.GroupLabel
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scroll.ScrollableColumn
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.tooltip.CustomTooltip
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.AccentPresets
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.ThemeConfig
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.contentColorFor
import com.zaneschepke.wireguardautotunnel.desktop.util.FileDialogs
import com.zaneschepke.wireguardautotunnel.desktop.util.asLabel
import com.zaneschepke.wireguardautotunnel.desktop.util.decodeImageBitmap
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.AppViewModel
import dev.nucleusframework.core.runtime.Platform
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState

@Composable
fun DisplayScreen(appViewModel: AppViewModel) {

    val navController = LocalNavController.current

    val uiState by appViewModel.collectAsState()
    val config = uiState.themeConfig

    Scaffold(
        topBar = {
            TopAppBar(
                colors =
                    TopAppBarDefaults.topAppBarColors().copy(containerColor = Color.Transparent),
                title = { Text(stringResource(Res.string.display_theme)) },
                navigationIcon = {
                    IconButton(onClick = { navController.pop() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        ScrollableColumn(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Top,
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            Column {
                GroupLabel(
                    stringResource(Res.string.theme),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LabeledDropdown(
                    title = stringResource(Res.string.theme),
                    leading = { Icon(config.theme.icon(), contentDescription = null) },
                    currentValue = config.theme,
                    onSelected = { selected -> selected?.let { appViewModel.setTheme(it) } },
                    options = Theme.entries,
                    optionToString = { (it ?: Theme.SYSTEM).asLabel() },
                )
                LabeledDropdown(
                    title = stringResource(Res.string.dark_background),
                    leading = { Icon(Icons.Outlined.DarkMode, contentDescription = null) },
                    inactiveReason =
                        if (config.theme == Theme.LIGHT) {
                            stringResource(Res.string.not_applied_in_light_mode)
                        } else null,
                    currentValue = config.darkBackground,
                    onSelected = { selected ->
                        selected?.let { appViewModel.setDarkBackground(it) }
                    },
                    options = DarkBackground.entries,
                    optionToString = { (it ?: DarkBackground.DEFAULT).asLabel() },
                )
            }
            Column {
                GroupLabel(
                    stringResource(Res.string.accent_color),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )

                val scope = rememberCoroutineScope()
                var showColorPickerDialog by remember { mutableStateOf(false) }
                val toaster = LocalToaster.current
                val pickImage: () -> Unit = {
                    scope.launch {
                        val file =
                            FileDialogs.pickFile(FileKitType.Image).getOrElse {
                                toaster.show(
                                    Toast(
                                        type = ToastType.Error,
                                        message = FileDialogs.failureMessage(),
                                    ),
                                )
                                return@launch
                            } ?: return@launch
                        withContext(Dispatchers.Default) {
                                runCatching { decodeImageBitmap(file.readBytes()) }
                            }
                            .onSuccess { appViewModel.setSeedColorFromImage(it) }
                    }
                }

                SurfaceRow(
                    stringResource(Res.string.use_system_colors),
                    leading = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                    onClick = { appViewModel.setUseSystemColors(!config.useSystemColors) },
                    trailing = {
                        ThemedSwitch(
                            checked = config.useSystemColors,
                            onClick = { appViewModel.setUseSystemColors(it) },
                        )
                    },
                )
                if (!config.useSystemColors) {
                    AccentSwatches(
                        config = config,
                        onSelect = { appViewModel.setCustomSeedColor(it) },
                        onCustom = { showColorPickerDialog = true },
                        onFromImage = pickImage,
                    )
                }

                if (showColorPickerDialog) {
                    AccentColorPickerDialog(
                        initialColor = config.accent,
                        onConfirm = { color ->
                            appViewModel.setCustomSeedColor(color)
                            showColorPickerDialog = false
                        },
                        onDismiss = { showColorPickerDialog = false },
                    )
                }
            }
            Column {
                GroupLabel(
                    stringResource(Res.string.tray),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LabeledDropdown(
                    title = stringResource(Res.string.tray_icon_color),
                    leading = { Icon(Icons.Outlined.DesktopWindows, contentDescription = null) },
                    currentValue = uiState.trayIconAppearance,
                    onSelected = { selected ->
                        selected?.let { appViewModel.setTrayIconAppearance(it) }
                    },
                    options = TrayIconAppearance.entries,
                    optionToString = { (it ?: TrayIconAppearance.AUTOMATIC).asLabel() },
                )
            }
            if (Platform.Current == Platform.Linux) {
                Column {
                    GroupLabel(
                        stringResource(Res.string.window),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    LabeledDropdown(
                        title = stringResource(Res.string.title_bar),
                        description = {
                            DescriptionText(stringResource(Res.string.title_bar_auto_desc))
                        },
                        leading = { Icon(Icons.Outlined.WebAsset, contentDescription = null) },
                        currentValue = uiState.titleBar,
                        onSelected = { selected -> selected?.let { appViewModel.setTitleBar(it) } },
                        options = TitleBarMode.entries,
                        optionToString = { (it ?: TitleBarMode.AUTOMATIC).asLabel() },
                    )
                }
            }
        }
    }
}

@Composable
private fun AccentSwatches(
    config: ThemeConfig,
    onSelect: (Color) -> Unit,
    onCustom: () -> Unit,
    onFromImage: () -> Unit,
) {
    val current = config.accent.toArgb()
    val isCustom = AccentPresets.none { it.toArgb() == current }
    FlowRow(
        modifier =
            Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AccentPresets.forEach { color ->
            Swatch(
                color = color,
                selected = color.toArgb() == current,
                icon = Icons.Outlined.Check.takeIf { color.toArgb() == current },
                description = stringResource(Res.string.accent_color),
                onClick = { onSelect(color) },
            )
        }
        Swatch(
            color = config.accent.takeIf { isCustom },
            selected = isCustom,
            icon = Icons.Outlined.Colorize,
            description = stringResource(Res.string.choose_accent_color),
            onClick = onCustom,
        )
        Swatch(
            color = null,
            selected = false,
            icon = Icons.Outlined.Image,
            description = stringResource(Res.string.choose_from_image),
            onClick = onFromImage,
        )
    }
}

@Composable
private fun Swatch(
    color: Color?,
    selected: Boolean,
    icon: ImageVector?,
    description: String,
    onClick: () -> Unit,
) {
    val outline = MaterialTheme.colorScheme.outline
    val ring = MaterialTheme.colorScheme.onSurface
    CustomTooltip(text = description) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier.size(40.dp)
                    .clip(CircleShape)
                    .then(
                        when {
                            color != null && selected ->
                                Modifier.background(color).border(2.dp, ring, CircleShape)
                            color != null -> Modifier.background(color)
                            else -> Modifier.border(1.dp, outline, CircleShape)
                        },
                    )
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(role = Role.RadioButton, onClick = onClick)
                    .semantics {
                        contentDescription = description
                        this.selected = selected
                    },
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = color?.let { contentColorFor(it) } ?: outline,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private fun Theme.icon(): ImageVector =
    when (this) {
        Theme.SYSTEM -> Icons.Outlined.BrightnessAuto
        Theme.LIGHT -> Icons.Outlined.LightMode
        Theme.DARK -> Icons.Outlined.DarkMode
    }
