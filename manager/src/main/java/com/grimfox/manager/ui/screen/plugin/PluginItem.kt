package com.grimfox.manager.ui.screen.plugin

import com.grimfox.manager.ui.component.grimSwitchColors
import com.grimfox.manager.ui.component.grimHairline
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButton
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.sp
import com.grimfox.manager.ui.theme.GrimMono
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Web
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ramcosta.composedestinations.generated.destinations.FlashScreenDestination
import com.grimfox.manager.ui.screen.FlashIt
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.grimfox.api.Grimfox
import com.grimfox.manager.R
import com.grimfox.manager.ui.component.GrimfoxCard
import com.grimfox.manager.ui.component.grimGlow
import com.grimfox.manager.ui.component.grimHairline
import com.grimfox.manager.ui.component.grimSheen
import com.grimfox.manager.ui.component.GrimfoxCardShape
import com.grimfox.manager.ui.component.AxOptionsSheet
import com.grimfox.manager.ui.component.ConfirmResult
import com.grimfox.manager.ui.component.ExtraLabel
import com.grimfox.manager.ui.component.ExtraLabelDefaults
import com.grimfox.manager.ui.component.SettingsItem
import com.grimfox.manager.ui.component.SettingsItemType
import com.grimfox.manager.ui.component.SettingsRow
import com.grimfox.manager.ui.component.formatSize
import com.grimfox.manager.ui.component.rememberConfirmDialog
import com.grimfox.manager.ui.component.rememberReigniteSheet
import com.grimfox.manager.ui.util.rememberPluginBanner
import com.grimfox.manager.ui.viewmodel.PluginViewModel
import com.grimfox.manager.ui.viewmodel.SettingsViewModel
import com.grimfox.server.PluginInfo
import com.grimfox.shared.GrimfoxApiConstant
import com.grimfox.shared.PathHelper
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PluginConfig(
    showDialog: Boolean,
    plugin: PluginInfo,
    onDismissRequest: () -> Unit
) {
    var showShortcutSheet by remember { mutableStateOf(false) }
    if (showShortcutSheet) {
        WebUiShortcutSheet(
            plugin = plugin,
            onDismissRequest = { showShortcutSheet = false }
        )
    }

    if (showDialog) {
        AxOptionsSheet(
            title = stringResource(R.string.web_ui_configuration),
            onDismissRequest = onDismissRequest
        ) {
            GrimfoxCard {
                SettingsRow(
                    enabled = plugin.hasWebUi,
                    iconVector = Icons.Outlined.Home,
                    label = stringResource(R.string.add_web_ui_shortcut),
                    description = stringResource(R.string.add_web_ui_shortcut_msg),
                    onClick = {
                        if (plugin.hasWebUi) {
                            // Swap this sheet for the shortcut editor.
                            onDismissRequest()
                            showShortcutSheet = true
                        }
                    }
                )
            }

            // Reserved for upcoming WebUI options.
            GrimfoxCard {
                SettingsRow(
                    label = stringResource(R.string.web_ui_more_soon),
                    description = stringResource(R.string.web_ui_more_soon_desc)
                )
            }
        }
    }
}

@Composable
fun PluginItem(
    navigator: DestinationsNavigator?,
    settings: SettingsViewModel,
    viewModel: PluginViewModel,
    plugin: PluginInfo,
    updateUrl: String,
    onUninstall: (PluginInfo) -> Unit,
    onRestore: (PluginInfo) -> Unit,
    onCheckChanged: (Boolean) -> Unit,
    onUpdate: (PluginInfo) -> Unit,
    onClick: (PluginInfo) -> Unit,
    expanded: Boolean,
    onExpandToggle: () -> Unit,
) {
    var showExtraSetDialog by remember { mutableStateOf(false) }
    PluginConfig(showExtraSetDialog, plugin) { showExtraSetDialog = false }
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val confirmDialog = rememberConfirmDialog()
    val reigniteSheet = rememberReigniteSheet()
    val context = LocalContext.current
    val useBanner = context.getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean("use_banner", true)
    val banner = if (useBanner) rememberPluginBanner(plugin) else null
    val ready = plugin.enabled && !plugin.remove && !plugin.update
    val actionLabel = stringResource(R.string.action)
    val activeLabel = stringResource(R.string.grim_tactical_active)
    val inactiveLabel = stringResource(R.string.grim_tactical_inactive)

    Surface(
        modifier = Modifier.fillMaxWidth().grimGlow(GrimfoxCardShape, 1.2f).clip(GrimfoxCardShape)
            .combinedClickable(onClick = onExpandToggle),
        shape = GrimfoxCardShape, color = colors.surfaceContainer,
        border = grimHairline(1.1f)
    ) {
        Box(Modifier.fillMaxWidth().grimSheen()) {
            Box(Modifier.matchParentSize().drawBehind {
                drawLine(colors.primary.copy(alpha = .13f), Offset(8.dp.toPx(), 24.dp.toPx()),
                    Offset(8.dp.toPx(), size.height - 24.dp.toPx()), 8.dp.toPx(), cap = StrokeCap.Round)
                drawLine(colors.primary.copy(alpha = .7f), Offset(8.dp.toPx(), 24.dp.toPx()),
                    Offset(8.dp.toPx(), size.height - 24.dp.toPx()), 3.dp.toPx(), cap = StrokeCap.Round)
            })
            Column(Modifier.padding(start = 18.dp, end = 14.dp, top = 6.dp, bottom = 8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("MODULE / ${plugin.prop.id}", fontFamily = GrimMono, fontSize = 9.sp,
                        letterSpacing = .6.sp, color = colors.primary, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    IconButton(onClick = { showExtraSetDialog = true }) {
                        Icon(Icons.Outlined.Tune, stringResource(R.string.web_ui_configuration),
                            modifier = Modifier.size(19.dp), tint = colors.onSurfaceVariant)
                    }
                }
                Box(Modifier.fillMaxWidth().height(84.dp)) {
                    if (banner != null) {
                        AsyncImage(model = banner, contentDescription = null,
                            contentScale = ContentScale.Crop, alpha = .16f,
                            modifier = Modifier.matchParentSize())
                    }
                    ModuleFaceplate(plugin.prop.name)
                }
                Text(plugin.prop.name, style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("${stringResource(R.string.plugin_version)}: ${plugin.prop.version}",
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f))
                    Text("${stringResource(R.string.plugin_author)}: ${plugin.prop.author}",
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1.3f))
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (plugin.enabled && !plugin.remove) activeLabel.uppercase() else inactiveLabel.uppercase(),
                        fontFamily = GrimMono, fontSize = 10.sp, letterSpacing = .7.sp,
                        color = if (ready) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f))
                    Switch(
                        checked = plugin.enabled && !plugin.remove,
                        enabled = (if (plugin.enabled) !plugin.updateDisable else !plugin.updateEnable) &&
                            !plugin.remove && !plugin.updateInstall,
                        onCheckedChange = onCheckChanged,
                        colors = grimSwitchColors(),
                        modifier = Modifier.semantics { contentDescription = "$activeLabel ${plugin.prop.name}" }
                    )
                }
                if (plugin.update) {
                    val title = stringResource(R.string.what_is_ignite)
                    val message = stringResource(R.string.what_is_ignite_msg)
                    val confirm = stringResource(R.string.understand)
                    val neutral = stringResource(R.string.re_ignite_now)
                    TextButton(onClick = {
                        scope.launch {
                            if (confirmDialog.awaitConfirm(title, content = message, confirm = confirm,
                                    neutral = neutral) == ConfirmResult.Neutral && reigniteSheet.reignite()) {
                                viewModel.fetchModuleList()
                            }
                        }
                    }) {
                        Icon(Icons.Outlined.LocalFireDepartment, null, Modifier.size(18.dp), tint = colors.error)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.ignite) + when {
                            plugin.updateInstall -> " → ${stringResource(R.string.install)}"
                            plugin.updateRemove -> " → ${stringResource(R.string.uninstall)}"
                            plugin.updateDisable -> " → ${stringResource(R.string.disable)}"
                            plugin.updateEnable -> " → ${stringResource(R.string.enable)}"
                            else -> ""
                        }, style = MaterialTheme.typography.labelSmall, color = colors.error)
                    }
                }
                if (plugin.prop.description.isNotBlank()) {
                    Text(plugin.prop.description, style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant, maxLines = if (expanded) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 6.dp))
                }
                AnimatedVisibility(expanded) {
                    Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${stringResource(R.string.plugin_id)}: ${plugin.prop.id}",
                            fontFamily = GrimMono, fontSize = 10.sp, color = colors.onSurfaceVariant)
                        Text(formatSize(plugin.size), style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant)
                        if (settings.isDeveloperModeEnabled) {
                            Text("${stringResource(R.string.plugin_version_code)}: ${plugin.prop.versionCode}",
                                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            Text("${stringResource(R.string.plugin_grimfox_support)}: ${plugin.prop.grimfoxPlugin}",
                                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            Text(if (plugin.prop.updateJson.isNotEmpty())
                                "${stringResource(R.string.plugin_update_json)}: ${plugin.prop.updateJson}"
                                else stringResource(R.string.plugin_update_json_empty),
                                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
                HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(top = 6.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (plugin.hasActionScript && !plugin.updateInstall) {
                        TextButton(
                            onClick = {
                                navigator?.navigate(FlashScreenDestination(FlashIt.PluginAction(plugin)))
                                viewModel.markNeedRefresh()
                            }, enabled = ready && navigator != null,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 0.dp)
                        ) {
                            Icon(Icons.Outlined.Terminal, null, Modifier.size(19.dp))
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(actionLabel, style = MaterialTheme.typography.labelMedium, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                                Text(stringResource(R.string.grim_tactical_exec), fontFamily = GrimMono, fontSize = 8.sp)
                            }
                        }
                    } else Spacer(Modifier.weight(1f))
                    if (plugin.hasWebUi && !plugin.updateInstall) {
                        IconButton(onClick = { onClick(plugin) }, enabled = ready) {
                            Icon(Icons.Outlined.Web, stringResource(R.string.web_ui))
                        }
                    }
                    if (updateUrl.isNotEmpty() && !plugin.remove && !plugin.updateInstall) {
                        IconButton(onClick = { onUpdate(plugin) }, enabled = !plugin.update) {
                            Icon(Icons.Outlined.Download, stringResource(R.string.update), tint = colors.primary)
                        }
                    }
                    IconButton(onClick = { if (plugin.remove) onRestore(plugin) else onUninstall(plugin) }) {
                        Icon(if (plugin.remove) Icons.Outlined.Restore else Icons.Outlined.Delete,
                            stringResource(if (plugin.remove) R.string.restore else R.string.uninstall),
                            tint = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Decorative circuitry; any frequency shown comes from the actual module's name. */
@Composable
private fun ModuleFaceplate(name: String) {
    val accent = MaterialTheme.colorScheme.primary
    val frequency = remember(name) { Regex("(?i)(\\d{2,3})\\s*hz").find(name)?.groupValues?.get(1) }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * .39f, h * .54f); lineTo(w * .48f, h * .54f)
            lineTo(w * .54f, h * .31f); lineTo(w * .59f, h * .72f)
            lineTo(w * .66f, h * .47f); lineTo(w * .79f, h * .47f)
            lineTo(w * .86f, h * .59f); lineTo(w, h * .59f)
        }
        drawPath(path, accent.copy(alpha = .65f), style = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawRect(accent.copy(alpha = .2f), Offset(w * .77f, h * .12f),
            Size(w * .2f, h * .76f), style = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        repeat(8) { i ->
            val x = w * (.78f + i * .024f)
            drawLine(accent.copy(alpha = .12f), Offset(x, h * .12f), Offset(x, h * .88f), 1.dp.toPx())
        }
        drawLine(accent.copy(alpha = .15f), Offset(0f, h * .13f), Offset(w * .55f, h * .13f), 1.dp.toPx())
        drawCircle(accent.copy(alpha = .6f), 2.dp.toPx(), Offset(w * .66f, h * .47f))
    }
    Row(Modifier.fillMaxHeight().padding(start = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        if (frequency != null) {
            Text(frequency, fontFamily = GrimMono, fontSize = 45.sp, letterSpacing = (-3).sp, color = accent)
            Text("Hz", fontFamily = GrimMono, fontSize = 13.sp, color = accent,
                modifier = Modifier.padding(start = 5.dp, top = 18.dp))
        } else {
            Icon(Icons.Outlined.Memory, null, Modifier.size(48.dp), tint = accent)
            Text("MOD", fontFamily = GrimMono, fontSize = 13.sp, color = accent,
                modifier = Modifier.padding(start = 10.dp))
        }
    }
}
