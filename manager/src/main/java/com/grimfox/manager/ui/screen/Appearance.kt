package com.grimfox.manager.ui.screen

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.grimfox.manager.R
import com.grimfox.manager.ui.component.*
import com.grimfox.manager.ui.theme.GrimMono
import com.grimfox.manager.ui.theme.hexToColor
import com.grimfox.manager.ui.util.LocalFloatingBarInset
import com.grimfox.manager.ui.util.LocalSnackbarHost
import com.grimfox.manager.ui.util.LocaleHelper
import com.grimfox.manager.ui.viewmodel.ViewModelGlobal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun AppearanceScreen(navigator: DestinationsNavigator, viewModelGlobal: ViewModelGlobal) {
    val settings = viewModelGlobal.settingsViewModel
    val snackbar = LocalSnackbarHost.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val systemDark = isSystemInDarkTheme()
    val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicInUse = settings.isDynamicColorEnabled && dynamicAvailable
    val currentColor = hexToColor(settings.customPrimaryColorHex)
    var showColorPicker by remember { mutableStateOf(false) }
    var showBgColorPicker by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    val imageFailed = stringResource(R.string.grim_tactical_image_failed)

    val importImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val imported = withContext(Dispatchers.IO) {
                val temp = File(context.filesDir, "bg_image.import.jpg")
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    requireNotNull(context.contentResolver.openInputStream(uri)).use {
                        BitmapFactory.decodeStream(it, null, bounds)
                    }
                    require(bounds.outWidth > 0 && bounds.outHeight > 0)
                    var sample = 1
                    while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1600) sample *= 2
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    val bitmap = requireNotNull(context.contentResolver.openInputStream(uri)).use {
                        requireNotNull(BitmapFactory.decodeStream(it, null, opts))
                    }
                    try {
                        temp.outputStream().use { require(bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it)) }
                    } finally { bitmap.recycle() }
                    val target = File(context.filesDir, "bg_image.jpg")
                    if (!temp.renameTo(target)) { temp.copyTo(target, overwrite = true); temp.delete() }
                }.onFailure { temp.delete() }.isSuccess
            }
            if (imported) settings.changeBackgroundImage(true) else snackbar.showSnackbar(imageFailed)
        }
    }
    val chooseImage: () -> Unit = {
        importImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    Scaffold(
        topBar = {
            TacticalPageHeader(stringResource(R.string.appearance).uppercase(), "PENGATURAN / VISUAL",
                onBack = { navigator.popBackStack() },
                actions = { Icon(Icons.Outlined.Palette, null, tint = colors.primary, modifier = Modifier.padding(8.dp)) })
        },
        snackbarHost = { AxSnackBarHost(snackbar) }
    ) { padding ->
        GrimAdaptiveWidth(maxWidth = 720.dp) { side ->
            Column(
                Modifier.fillMaxSize().tacticalTexture().verticalScroll(rememberScrollState())
                    .padding(start = side, end = side,
                        top = padding.calculateTopPadding() + 6.dp,
                        bottom = padding.calculateBottomPadding() + LocalFloatingBarInset.current + 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ThemeToggleTile(
                    icon = Icons.Outlined.Brightness6,
                    title = stringResource(R.string.auto_theme),
                    subtitle = stringResource(R.string.auto_theme_desc),
                    checked = settings.getAppThemeId == 0,
                    onCheckedChange = { settings.setAppTheme(if (it) 0 else if (systemDark) 1 else 2) }
                )
                TacticalEyebrow(stringResource(R.string.grim_tactical_theme_presets), trailing = "03 PRESET")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    val titles = listOf(R.string.grim_tactical_theme_system,
                        R.string.grim_tactical_theme_dark, R.string.grim_tactical_theme_light)
                    titles.forEachIndexed { id, title ->
                        ThemePreset(
                            title = stringResource(title), mode = id, selected = settings.getAppThemeId == id,
                            modifier = Modifier.weight(1f), onSelect = { settings.setAppTheme(id) }
                        )
                    }
                }
                ThemeToggleTile(
                    icon = Icons.Outlined.Palette,
                    title = stringResource(R.string.dynamic_color),
                    subtitle = stringResource(if (dynamicAvailable) R.string.dynamic_color_desc else R.string.grim_tactical_dynamic_requires),
                    checked = dynamicInUse, enabled = dynamicAvailable,
                    onCheckedChange = settings::setDynamicColor
                )
                GrimfoxCard(onClick = { showColorPicker = true }, enabled = !dynamicInUse) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.color_palette), style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f))
                            Icon(Icons.Outlined.Tune, null, tint = colors.primary, modifier = Modifier.size(20.dp))
                        }
                        Row(Modifier.fillMaxWidth()) {
                            listOf("#D89660", "#BD8089", "#A296C8", "#77B2C1", "#86A894", "#D3C7A5").forEach { hex ->
                                AccentSwatch(hexToColor(hex), currentColor.toArgb() == hexToColor(hex).toArgb(),
                                    enabled = !dynamicInUse,
                                    description = stringResource(R.string.grim_tactical_accent_option, hex),
                                    modifier = Modifier.weight(1f),
                                    onSelect = { settings.setCustomPrimaryColor(hex) })
                            }
                        }
                        Text(if (dynamicInUse) stringResource(R.string.palette_overridden_by_dynamic)
                            else settings.customPrimaryColorHex.uppercase(),
                            fontFamily = GrimMono, fontSize = 10.sp, color = colors.onSurfaceVariant)
                    }
                }
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GrimfoxCard(Modifier.weight(1f).fillMaxHeight(), onClick = { showBgColorPicker = true }) {
                        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val bg = if (settings.customBackgroundColorHex.isBlank()) colors.background
                                else hexToColor(settings.customBackgroundColorHex)
                            Box(Modifier.fillMaxWidth().height(52.dp), contentAlignment = Alignment.CenterStart) {
                                Box(Modifier.size(42.dp).clip(AxPanelShape).background(bg)
                                    .border(2.dp, colors.outline, AxPanelShape))
                                Box(Modifier.padding(start = 26.dp, top = 9.dp).size(34.dp).clip(AxPanelShape)
                                    .background(colors.surfaceContainerHighest)
                                    .border(2.dp, colors.outline, AxPanelShape))
                            }
                            Text(stringResource(R.string.background_color), style = MaterialTheme.typography.titleSmall)
                            Text(if (settings.customBackgroundColorHex.isBlank()) stringResource(R.string.system_default)
                                else settings.customBackgroundColorHex, fontFamily = GrimMono, fontSize = 9.sp,
                                color = colors.onSurfaceVariant)
                        }
                    }
                    GrimfoxCard(Modifier.weight(1f).fillMaxHeight(), onClick = chooseImage) {
                        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (settings.isBackgroundImageEnabled) {
                                val request = remember(settings.backgroundImageVersion) {
                                    ImageRequest.Builder(context).data(File(context.filesDir, "bg_image.jpg"))
                                        .memoryCacheKey("background-preview-${settings.backgroundImageVersion}")
                                        .diskCacheKey("background-preview-${settings.backgroundImageVersion}").build()
                                }
                                AsyncImage(request, null, contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(52.dp).clip(AxPanelShape))
                            } else BackgroundIllustration(Modifier.fillMaxWidth().height(52.dp))
                            Text(stringResource(R.string.background_image), style = MaterialTheme.typography.titleSmall)
                            if (settings.isBackgroundImageEnabled) {
                                TextButton(onClick = {
                                    settings.changeBackgroundImage(false)
                                    scope.launch(Dispatchers.IO) { File(context.filesDir, "bg_image.jpg").delete() }
                                }, contentPadding = PaddingValues(0.dp)) {
                                    Text(stringResource(R.string.background_image_remove),
                                        style = MaterialTheme.typography.labelSmall, color = colors.error)
                                }
                            } else Text(stringResource(R.string.background_image_off),
                                style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
                // Language remains available; the new visual layout does not remove settings.
                val locale = remember { LocaleHelper.getCurrentAppLocale(context) }
                GrimfoxCard(onClick = { showLanguageSheet = true }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Outlined.Translate, null, tint = colors.primary)
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleSmall)
                            Text(locale?.let { it.getDisplayName(it).replaceFirstChar { c -> c.titlecase(it) } }
                                ?: stringResource(R.string.system_default), style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant)
                        }
                        Icon(Icons.Outlined.NorthEast, null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
    if (showLanguageSheet) LanguageSheet { showLanguageSheet = false }
    if (showBgColorPicker) PaletteDialog(
        initialColor = if (settings.customBackgroundColorHex.isNotBlank())
            hexToColor(settings.customBackgroundColorHex) else colors.background,
        onDismiss = { showBgColorPicker = false },
        onConfirm = { settings.setCustomBackgroundColor(it); showBgColorPicker = false },
        onReset = { settings.removeCustomBackgroundColor(); showBgColorPicker = false }
    )
    if (showColorPicker) PaletteDialog(
        initialColor = currentColor,
        onDismiss = { showColorPicker = false },
        onConfirm = { settings.setCustomPrimaryColor(it); showColorPicker = false },
        onReset = { settings.removeCustomPrimaryColor(); showColorPicker = false }
    )
}

@Composable
private fun ThemeToggleTile(icon: ImageVector, title: String, subtitle: String,
    checked: Boolean, enabled: Boolean = true, onCheckedChange: (Boolean) -> Unit) {
    GrimfoxCard(onClick = { onCheckedChange(!checked) }, enabled = enabled) {
        Row(Modifier.padding(horizontal = 13.dp, vertical = 10.dp).alpha(if (enabled) 1f else .6f),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 3.dp))
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled,
                colors = grimSwitchColors(), modifier = Modifier.semantics { contentDescription = title })
        }
    }
}

@Composable
internal fun ThemePreset(title: String, mode: Int, selected: Boolean, modifier: Modifier = Modifier, onSelect: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
        .semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Canvas(Modifier.fillMaxWidth().height(112.dp).grimGlow(AxPanelShape, if (selected) 1.2f else .25f).clip(AxPanelShape)
            .border(2.dp, if (selected) colors.primary else colors.outline, AxPanelShape)) {
            val dark = Color(0xFF151C20)
            val light = Color(0xFFD4D1CB)
            val copper = colors.primary
            val w = size.width; val h = size.height
            drawRect(if (mode == 2) light else dark)
            if (mode == 0) drawRect(light, Offset(w / 2, 0f), Size(w / 2, h))
            val panel = if (mode == 2) Color(0xFFEDE6DA) else Color(0xFF253038)
            val line = colors.primary.copy(alpha = .75f)
            drawCircle(copper, 4.dp.toPx(), Offset(w * .18f, h * .15f))
            drawLine(line, Offset(w * .31f, h * .15f), Offset(w * .78f, h * .15f), 2.dp.toPx())
            drawRect(panel, Offset(w * .1f, h * .28f), Size(w * .8f, h * .27f))
            drawCircle(copper, h * .07f, Offset(w * .3f, h * .42f), style = Stroke(1.dp.toPx()))
            drawLine(line, Offset(w * .53f, h * .38f), Offset(w * .8f, h * .38f), 2.dp.toPx())
            drawLine(line.copy(alpha = .6f), Offset(w * .53f, h * .45f), Offset(w * .7f, h * .45f), 2.dp.toPx())
            repeat(3) { i -> drawRect(line.copy(alpha = .3f), Offset(w * (.1f + i * .28f), h * .62f), Size(w * .24f, h * .13f)) }
            drawRect(copper.copy(alpha = if (mode == 1) .9f else .5f), Offset(w * .1f, h * .83f), Size(w * .8f, h * .07f))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(13.dp).border(2.dp, if (selected) colors.primary else colors.onSurfaceVariant, CircleShape),
                contentAlignment = Alignment.Center) {
                if (selected) Box(Modifier.size(6.dp).clip(CircleShape).background(colors.primary))
            }
            Text(title, fontSize = 10.sp, lineHeight = 14.sp,
                color = if (selected) colors.primary else colors.onSurfaceVariant, maxLines = 2)
        }
    }
}

@Composable
private fun AccentSwatch(color: Color, selected: Boolean, enabled: Boolean, description: String,
    modifier: Modifier = Modifier, onSelect: () -> Unit) {
    Box(modifier.height(48.dp).selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect)
        .semantics { contentDescription = description }.alpha(if (enabled) 1f else .4f),
        contentAlignment = Alignment.Center) {
        if (selected) Box(Modifier.size(37.dp).grimGlow(CircleShape, 1f).border(2.dp, MaterialTheme.colorScheme.primary, CircleShape))
        Box(Modifier.size(28.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            if (selected) Icon(Icons.Outlined.Check, null, Modifier.size(16.dp),
                tint = if (color.luminance() > .35f) Color(0xFF1A1510) else Color.White)
        }
    }
}

@Composable
private fun BackgroundIllustration(modifier: Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        drawCircle(accent.copy(alpha = .85f), 7.dp.toPx(), Offset(size.width * .76f, size.height * .2f))
        val mountain = Path().apply {
            moveTo(0f, size.height); lineTo(size.width * .28f, size.height * .2f)
            lineTo(size.width * .5f, size.height * .77f); lineTo(size.width * .7f, size.height * .4f)
            lineTo(size.width, size.height); close()
        }
        drawPath(mountain, accent.copy(alpha = .25f))
        drawPath(mountain, accent.copy(alpha = .55f), style = Stroke(1.6.dp.toPx()))
    }
}
