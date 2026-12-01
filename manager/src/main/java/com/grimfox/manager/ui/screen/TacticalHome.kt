package com.grimfox.manager.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grimfox.manager.R
import com.grimfox.manager.ui.component.*
import com.grimfox.manager.ui.theme.GrimMono
import java.util.Locale

/** A UI snapshot only. The production caller supplies live GrimfoxInfo values. */
data class CoreTelemetry(
    val running: Boolean,
    val updating: Boolean,
    val needsAction: Boolean,
    val uid: Int,
    val pid: Int,
    val version: Long,
    val uptimeMillis: Long
)

fun formatHudUptime(milliseconds: Long): String {
    val total = milliseconds.coerceAtLeast(0) / 1000
    return String.format(Locale.ROOT, "%02d:%02d:%02d", total / 3600, total / 60 % 60, total % 60)
}

@Composable
fun TacticalCoreBento(
    state: CoreTelemetry,
    moduleCount: Int,
    accessCount: Int,
    onActivation: () -> Unit,
    onMethod: (String) -> Unit,
    onShell: () -> Unit,
    onAccess: () -> Unit,
    onModules: () -> Unit,
    onPower: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val statusColor = when {
        state.updating -> colors.tertiary
        state.needsAction -> colors.error
        state.running -> colors.primary
        else -> colors.onSurfaceVariant
    }
    val statusTitle = stringResource(when {
        state.updating -> R.string.updating
        state.needsAction -> R.string.home_need_fix
        state.running -> R.string.grim_tactical_active
        else -> R.string.grim_tactical_inactive
    })
    TacticalEyebrow(stringResource(R.string.grim_service_status), trailing = "SYS / 01")
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GrimfoxCard(
            modifier = Modifier.weight(1.35f).fillMaxHeight(),
            onClick = onActivation, enabled = !state.updating
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                TacticalStatusRing(statusTitle,
                    stringResource(if (state.running) R.string.grim_tactical_status_active else R.string.grim_tactical_status_offline),
                    statusColor)
                Text("UID ${if (state.running) state.uid.toString() else "—"}",
                    fontFamily = GrimMono, fontSize = 11.sp, color = colors.onSurfaceVariant)
                HorizontalDivider(Modifier.padding(vertical = 10.dp), color = colors.outlineVariant)
                Text(stringResource(R.string.grim_uptime).uppercase(), fontFamily = GrimMono,
                    fontSize = 9.sp, letterSpacing = .7.sp, color = colors.onSurfaceVariant)
                Text(formatHudUptime(if (state.running) state.uptimeMillis else 0),
                    fontFamily = GrimMono, fontSize = 15.sp, color = colors.primary,
                    modifier = Modifier.padding(top = 4.dp))
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CoreTelemetryTile("PID", if (state.running) state.pid.toString() else "—",
                "PROCESS ID", Icons.Outlined.Memory, Modifier.weight(1f))
            CoreTelemetryTile(stringResource(R.string.grim_version_short).uppercase(),
                if (state.running || state.updating) state.version.toString() else "—",
                "ENGINE BUILD", Icons.Outlined.Layers, Modifier.weight(1f))
        }
    }
    Row(
        Modifier.fillMaxWidth().grimGlow(AxPanelShape, .5f).clip(AxPanelShape)
            .background(colors.primary.copy(alpha = .055f)).border(grimHairline(.6f), AxPanelShape).heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(R.string.grim_overview).uppercase(), fontFamily = GrimMono,
            fontSize = 10.sp, modifier = Modifier.weight(1f).padding(start = 8.dp), color = colors.onSurfaceVariant)
        TextButton(onClick = if (state.running) onAccess else onActivation,
            contentPadding = PaddingValues(horizontal = 6.dp)) {
            Text("$accessCount ${stringResource(R.string.grim_tactical_access_count)}", fontFamily = GrimMono, fontSize = 10.sp)
        }
        VerticalDivider(Modifier.height(16.dp), color = colors.outline)
        TextButton(onClick = if (state.running) onModules else onActivation,
            contentPadding = PaddingValues(horizontal = 6.dp)) {
            Text("$moduleCount ${stringResource(R.string.grim_tactical_module_count)}", fontFamily = GrimMono, fontSize = 10.sp)
        }
    }
    TacticalEyebrow(stringResource(R.string.grim_quick_actions))
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        CoreQuickAction(stringResource(R.string.grim_tactical_root), "01", Icons.Outlined.Tag,
            Modifier.weight(1f).fillMaxHeight()) { onMethod("root") }
        CoreQuickAction(stringResource(R.string.grim_tactical_wireless), "02", Icons.Outlined.Wifi,
            Modifier.weight(1f).fillMaxHeight()) { onMethod("wireless") }
        CoreQuickAction(stringResource(R.string.grim_tactical_otg), "03", Icons.Outlined.Usb,
            Modifier.weight(1f).fillMaxHeight()) { onMethod("otg") }
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GrimfoxCard(Modifier.weight(1.7f), onClick = if (state.running) onShell else onActivation) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Terminal, null, tint = colors.primary, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Outlined.NorthEast, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                Text(stringResource(R.string.quick_shell), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.grim_terminal_desc), style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant)
                Text("GRIMFOX / SHELL", fontFamily = GrimMono, fontSize = 9.sp, letterSpacing = .6.sp,
                    color = colors.primary.copy(alpha = .85f))
            }
        }
        GrimfoxCard(Modifier.weight(1f).fillMaxHeight(), onClick = onActivation) {
            Column(Modifier.fillMaxHeight().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Icon(Icons.Outlined.Bolt, null, tint = colors.primary, modifier = Modifier.size(32.dp))
                Column(Modifier.padding(top = 20.dp)) {
                    Text(stringResource(R.string.grim_activation), style = MaterialTheme.typography.titleSmall)
                    Text("Root · ADB", style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                }
                Icon(Icons.Outlined.NorthEast, null, tint = colors.primary,
                    modifier = Modifier.align(Alignment.End).padding(top = 8.dp).size(18.dp))
            }
        }
    }
    Surface(
        onClick = if (state.running) onShell else onActivation,
        modifier = Modifier.fillMaxWidth().grimGlow(AxPanelShape, 1.3f), shape = AxPanelShape,
        color = colors.primaryContainer, contentColor = colors.onPrimaryContainer,
        border = grimHairline(1.15f)
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Outlined.Terminal, null, Modifier.size(24.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.grim_tactical_console).uppercase(), fontFamily = GrimMono,
                    fontSize = 12.sp, letterSpacing = .6.sp)
                Text(if (state.running) "GRIMFOX SHELL" else stringResource(R.string.grim_tactical_console_inactive),
                    style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 3.dp))
            }
            Icon(Icons.Outlined.NorthEast, null, Modifier.size(18.dp))
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(if (state.running) R.string.grim_tactical_service_linked else R.string.grim_tactical_service_offline),
            fontFamily = GrimMono, fontSize = 9.sp, letterSpacing = .5.sp,
            color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
        if (state.running) {
            IconButton(onClick = onPower) {
                Icon(Icons.Outlined.PowerSettingsNew, stringResource(R.string.server_shutdown),
                    tint = colors.primary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun CoreTelemetryTile(label: String, value: String, detail: String, icon: ImageVector, modifier: Modifier) {
    GrimfoxCard(modifier) {
        Column(Modifier.fillMaxSize().padding(13.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, fontFamily = GrimMono, fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary.copy(alpha = .7f), modifier = Modifier.size(16.dp))
            }
            Text(value, fontFamily = GrimMono, fontSize = 25.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(vertical = 8.dp))
            Text(detail, fontFamily = GrimMono, fontSize = 8.sp, letterSpacing = .7.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CoreQuickAction(label: String, index: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    GrimfoxCard(modifier, onClick = onClick) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(25.dp))
                Spacer(Modifier.weight(1f))
                Text(index, fontFamily = GrimMono, fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(label, fontFamily = GrimMono, fontSize = 10.sp, letterSpacing = .3.sp)
        }
    }
}
