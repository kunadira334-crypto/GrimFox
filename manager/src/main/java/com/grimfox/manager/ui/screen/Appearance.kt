package com.grimfox.manager.ui.screen

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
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
import com.grimfox.manager.ui.theme.LocalAppearanceConfig
import com.grimfox.manager.ui.theme.LocalThemePalette
import com.grimfox.manager.ui.theme.engine.AppearanceRepository
import com.grimfox.manager.ui.theme.engine.AppearanceSettingsScreen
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

/**
 * Menyalin dan mengoptimalkan gambar latar yang dipilih pengguna ke `bg_image.jpg` dalam satu kali
 * baca stream (mendukung JPEG, PNG, WebP, HEIC/AVIF, dan rotasi EXIF) agar tahan saat aplikasi ditutup.
 */
private fun persistWallpaperCopy(context: Context, uri: Uri): Boolean {
    val rawTemp = File(context.filesDir, "bg_image.raw.tmp")
    val jpgTemp = File(context.filesDir, "bg_image.import.jpg")
    val target = File(context.filesDir, "bg_image.jpg")
    return runCatching {
        // Baca stream dari ContentResolver hanya SEKALI agar aman untuk semua Photo Picker / DocumentProvider
        val input = requireNotNull(context.contentResolver.openInputStream(uri))
        input.use { stream ->
            rawTemp.outputStream().use { out ->
                val copied = stream.copyTo(out)
                require(copied > 0L)
            }
        }

        // Coba konversi & perkecil ke JPEG <= 1920px agar ringan di RAM
        val reencoded = runCatching {
            val bitmap: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(rawTemp)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val longest = max(w, h)
                    if (longest > 1920) {
                        val scale = 1920f / longest.toFloat()
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(rawTemp.absolutePath, bounds)
                require(bounds.outWidth > 0 && bounds.outHeight > 0)
                var sample = 1
                while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1920) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                requireNotNull(BitmapFactory.decodeFile(rawTemp.absolutePath, opts))
            }
            try {
                jpgTemp.outputStream().use { require(bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it)) }
            } finally {
                bitmap.recycle()
            }
        }.isSuccess

        val finalSource = if (reencoded && jpgTemp.exists() && jpgTemp.length() > 0L) jpgTemp else rawTemp
        if (!finalSource.renameTo(target)) {
            finalSource.copyTo(target, overwrite = true)
        }
        rawTemp.delete()
        jpgTemp.delete()
        target.exists() && target.length() > 0L
    }.onFailure {
        rawTemp.delete()
        jpgTemp.delete()
    }.isSuccess
}

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun AppearanceScreen(navigator: DestinationsNavigator, viewModelGlobal: ViewModelGlobal) {
    val settings = viewModelGlobal.settingsViewModel
    val snackbar = LocalSnackbarHost.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val appearanceRepo = remember(context) { AppearanceRepository.getInstance(context) }
    val appearanceConfig = LocalAppearanceConfig.current
    val themePalette = LocalThemePalette.current

    var showBgColorPicker by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    val imageFailed = stringResource(R.string.grim_tactical_image_failed)

    val onImagePicked: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            // Jaga izin URI persisten (SAF / Photo Picker) agar gambar tetap ada saat aplikasi ditutup
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }

            // Segera simpan URI ke AppearanceRepository agar lapisan wallpaper langsung aktif
            appearanceRepo.setWallpaperUri(uri.toString())

            scope.launch {
                val copied = withContext(Dispatchers.IO) {
                    persistWallpaperCopy(context, uri)
                }
                if (copied) {
                    settings.changeBackgroundImage(true)
                } else {
                    // Tetap aktifkan bila URI langsung bisa dibaca Coil, atau tampilkan pesan jika gagal
                    val uriReadable = withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.openInputStream(uri)?.use { true } ?: false
                        }.getOrDefault(false)
                    }
                    if (uriReadable) {
                        settings.changeBackgroundImage(true)
                    } else {
                        appearanceRepo.clearWallpaper()
                        settings.changeBackgroundImage(false)
                        snackbar.showSnackbar(imageFailed)
                    }
                }
            }
        }
    }

    // Menu pemilihan gambar latar yang sudah ada di aplikasi GrimFox (PickVisualMedia + fallback GetContent)
    val importImage = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
        onResult = onImagePicked
    )
    val fallbackImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
        onResult = onImagePicked
    )

    val chooseImage: () -> Unit = {
        val launched = runCatching {
            importImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }.isSuccess
        if (!launched) {
            runCatching { fallbackImagePicker.launch("image/*") }
        }
    }

    val clearWallpaper: () -> Unit = {
        appearanceRepo.clearWallpaper()
        settings.changeBackgroundImage(false)
        scope.launch(Dispatchers.IO) { File(context.filesDir, "bg_image.jpg").delete() }
    }

    val hasWallpaperActive = !appearanceConfig.wallpaperUri.isNullOrBlank() || settings.isBackgroundImageEnabled

    Scaffold(
        containerColor = if (hasWallpaperActive) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            TacticalPageHeader(
                stringResource(R.string.appearance).uppercase(),
                "PENGATURAN / VISUAL",
                onBack = { navigator.popBackStack() },
                actions = {
                    Icon(
                        Icons.Outlined.Palette,
                        null,
                        tint = colors.primary,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            )
        },
        snackbarHost = { AxSnackBarHost(snackbar) }
    ) { padding ->
        GrimAdaptiveWidth(maxWidth = 720.dp) { side ->
            AppearanceSettingsScreen(
                repo = appearanceRepo,
                config = appearanceConfig,
                palette = themePalette,
                onOpenYourExistingImagePicker = chooseImage,
                modifier = Modifier
                    .fillMaxSize()
                    .tacticalTexture(),
                hasWallpaperOverride = settings.isBackgroundImageEnabled,
                onClearWallpaper = clearWallpaper,
                contentPadding = PaddingValues(
                    start = side,
                    end = side,
                    top = padding.calculateTopPadding() + 6.dp,
                    bottom = padding.calculateBottomPadding() + LocalFloatingBarInset.current + 24.dp
                ),
                footerContent = {
                    // Kartu pratinjau warna latar & gambar latar bawaan GrimFox
                    item {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GrimfoxCard(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = { showBgColorPicker = true }
                            ) {
                                Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val bg = if (settings.customBackgroundColorHex.isBlank()) themePalette.pageBg
                                        else hexToColor(settings.customBackgroundColorHex)
                                    Box(Modifier.fillMaxWidth().height(52.dp), contentAlignment = Alignment.CenterStart) {
                                        Box(
                                            Modifier
                                                .size(42.dp)
                                                .clip(AxPanelShape)
                                                .background(bg)
                                                .border(2.dp, colors.outline, AxPanelShape)
                                        )
                                        Box(
                                            Modifier
                                                .padding(start = 26.dp, top = 9.dp)
                                                .size(34.dp)
                                                .clip(AxPanelShape)
                                                .background(colors.surfaceContainerHighest)
                                                .border(2.dp, colors.outline, AxPanelShape)
                                        )
                                    }
                                    Text(stringResource(R.string.background_color), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (settings.customBackgroundColorHex.isBlank()) stringResource(R.string.system_default)
                                        else settings.customBackgroundColorHex,
                                        fontFamily = GrimMono,
                                        fontSize = 9.sp,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                            GrimfoxCard(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = chooseImage
                            ) {
                                Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (hasWallpaperActive) {
                                        val localFile = File(context.filesDir, "bg_image.jpg").takeIf { it.exists() }
                                        val previewData: Any? = appearanceConfig.wallpaperUri
                                            ?.takeIf { it.isNotBlank() }
                                            ?.let { raw ->
                                                val parsed = Uri.parse(raw)
                                                if (parsed.scheme == "file" && !parsed.path.isNullOrBlank()) File(parsed.path!!) else parsed
                                            }
                                            ?: localFile
                                        val request = remember(appearanceConfig.wallpaperUri, settings.backgroundImageVersion, localFile?.lastModified()) {
                                            ImageRequest.Builder(context)
                                                .data(previewData)
                                                .memoryCacheKey("background-preview-${settings.backgroundImageVersion}-${appearanceConfig.wallpaperUri}-${localFile?.lastModified() ?: 0L}")
                                                .diskCacheKey("background-preview-${settings.backgroundImageVersion}-${appearanceConfig.wallpaperUri}-${localFile?.lastModified() ?: 0L}")
                                                .allowHardware(false)
                                                .build()
                                        }
                                        AsyncImage(
                                            request,
                                            null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp)
                                                .clip(AxPanelShape)
                                        )
                                    } else {
                                        BackgroundIllustration(Modifier.fillMaxWidth().height(52.dp))
                                    }
                                    Text(stringResource(R.string.background_image), style = MaterialTheme.typography.titleSmall)
                                    if (hasWallpaperActive) {
                                        TextButton(
                                            onClick = clearWallpaper,
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Text(
                                                stringResource(R.string.background_image_remove),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.error
                                            )
                                        }
                                    } else {
                                        Text(
                                            stringResource(R.string.background_image_off),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Pengaturan Bahasa bawaan tetap dipertahankan
                    item {
                        val locale = remember { LocaleHelper.getCurrentAppLocale(context) }
                        GrimfoxCard(onClick = { showLanguageSheet = true }) {
                            Row(
                                Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Outlined.Translate, null, tint = colors.primary)
                                Column(Modifier.weight(1f)) {
                                    Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        locale?.let { it.getDisplayName(it).replaceFirstChar { c -> c.titlecase(it) } }
                                            ?: stringResource(R.string.system_default),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.Outlined.NorthEast, null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            )
        }
    }

    if (showLanguageSheet) LanguageSheet { showLanguageSheet = false }
    if (showBgColorPicker) PaletteDialog(
        initialColor = if (settings.customBackgroundColorHex.isNotBlank())
            hexToColor(settings.customBackgroundColorHex) else themePalette.pageBg,
        onDismiss = { showBgColorPicker = false },
        onConfirm = { settings.setCustomBackgroundColor(it); showBgColorPicker = false },
        onReset = { settings.removeCustomBackgroundColor(); showBgColorPicker = false }
    )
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
