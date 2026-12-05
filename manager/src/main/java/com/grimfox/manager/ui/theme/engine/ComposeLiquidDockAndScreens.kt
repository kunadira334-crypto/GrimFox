package com.grimfox.manager.ui.theme.engine

import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Container utama aplikasi Android Anda:
 * Merender gambar latar dari Menu Gambar Anda + lapisan dimmer + blur + tema + animasi menu.
 */
@Composable
fun ThemedAppScaffold(
    config: AppearanceConfig,
    tabs: List<String>,
    selectedTabIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (tabIndex: Int, palette: ThemePalette) -> Unit
) {
    val palette = remember(config.themeId) { ThemePresets.getPalette(config.themeId) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBg)
    ) {
        // 1. LAYER GAMBAR LATAR (Terhubung ke wallpaperUri dari Menu Gambar Anda)
        WallpaperBackgroundLayer(
            wallpaperUri = config.wallpaperUri,
            dimmerOpacity = config.dimmerOpacity,
            blurDp = config.backdropBlurDp
        )

        // 2. KONTEN UTAMA & DOCK NAVIGASI
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Bar Navigasi dengan 8 Fisika Animasi (Liquid Drop, Slingshot, Arc, Spring, Jelly, Portal, 3D Flip, Unblur)
            PhysicsNavigationDock(
                tabs = tabs,
                selectedIndex = selectedTabIndex,
                onSelectTab = onSelectTab,
                palette = palette,
                motionId = config.motionId,
                dockOpacity = config.dockOpacity
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Transisi Halaman Konten sesuai MotionId yang dipilih
            AnimatedContent(
                targetState = selectedTabIndex,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    when (config.motionId) {
                        MenuMotionId.PORTAL_WARP -> {
                            (scaleIn(initialScale = 0.88f, animationSpec = tween(320)) + fadeIn(tween(260)))
                                .togetherWith(scaleOut(targetScale = 1.06f, animationSpec = tween(220)) + fadeOut(tween(200)))
                        }
                        MenuMotionId.STAGGER_UNBLUR -> {
                            (slideInVertically(initialOffsetY = { 28 }, animationSpec = tween(340)) + fadeIn(tween(340)))
                                .togetherWith(fadeOut(tween(180)))
                        }
                        else -> {
                            (slideInVertically(initialOffsetY = { 16 }, animationSpec = tween(280)) + fadeIn(tween(260)))
                                .togetherWith(fadeOut(tween(160)))
                        }
                    }
                },
                label = "ScreenMotionTransition"
            ) { currentTab ->
                content(currentTab, palette)
            }
        }
    }
}

/**
 * Merender gambar latar dari URI menggunakan Coil (mendukung JPEG, PNG, WebP, HEIC/AVIF,
 * rotasi EXIF, content:// URI, file://, fallback lokal, serta Android 12+ RenderEffect blur).
 * Menggunakan `allowHardware(false)` agar `Modifier.blur` tidak pernah tampil hitam/kosong di GPU Android 12+.
 */
@Composable
fun WallpaperBackgroundLayer(
    wallpaperUri: String?,
    dimmerOpacity: Float,
    blurDp: Float,
    fallbackFile: File? = null,
    reloadKey: Any? = null
) {
    val hasUri = !wallpaperUri.isNullOrBlank()
    val hasFallback = fallbackFile != null && fallbackFile.exists()
    if (!hasUri && !hasFallback) return

    val context = LocalContext.current
    var useFallback by remember(wallpaperUri, fallbackFile?.absolutePath, reloadKey) {
        mutableStateOf(false)
    }

    val activeData: Any? = remember(wallpaperUri, fallbackFile?.absolutePath, fallbackFile?.lastModified(), reloadKey, useFallback) {
        if (!useFallback && !wallpaperUri.isNullOrBlank()) {
            val parsed = Uri.parse(wallpaperUri)
            if (parsed.scheme == "file" && !parsed.path.isNullOrBlank()) {
                File(parsed.path!!)
            } else {
                parsed
            }
        } else {
            fallbackFile?.takeIf { it.exists() }
        }
    }

    val cacheKey = "wallpaper-${activeData}-${fallbackFile?.lastModified() ?: 0L}-${reloadKey ?: 0}"
    val imageRequest = remember(activeData, cacheKey) {
        ImageRequest.Builder(context)
            .data(activeData)
            .memoryCacheKey(cacheKey)
            .diskCacheKey(cacheKey)
            .allowHardware(false)
            .crossfade(true)
            .build()
    }

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurDp > 0.5f) {
        Modifier.blur(blurDp.dp)
    } else {
        Modifier
    }

    Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
        if (activeData != null) {
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = {
                    if (!useFallback && fallbackFile != null && fallbackFile.exists()) {
                        useFallback = true
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier)
            )
        }

        // Scrim Dimmer agar teks tetap terbaca jelas di atas wallpaper terang
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = dimmerOpacity.coerceIn(0f, 0.85f)))
        )
    }
}

/**
 * Dock Navigasi dengan 8 Fisika Animasi Perpindahan Menu (60-120fps Canvas & GraphicsLayer)
 */
@Composable
fun PhysicsNavigationDock(
    tabs: List<String>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    palette: ThemePalette,
    motionId: MenuMotionId,
    dockOpacity: Float,
    modifier: Modifier = Modifier,
    badgeCounts: Map<Int, Int> = emptyMap(),
    contentDescriptions: Map<Int, String> = emptyMap()
) {
    val safeSelected = selectedIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
    val progress = remember { Animatable(safeSelected.toFloat()) }
    val splashProgress = remember { Animatable(1f) }
    var fromIndex by remember { mutableIntStateOf(safeSelected) }
    var toIndex by remember { mutableIntStateOf(safeSelected) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(safeSelected, motionId) {
        val lastIdx = (tabs.size - 1).coerceAtLeast(0)
        if (!initialized) {
            initialized = true
            fromIndex = safeSelected
            toIndex = safeSelected
            progress.snapTo(safeSelected.toFloat())
            splashProgress.snapTo(1f)
            return@LaunchedEffect
        }

        val currentIdx = progress.value.toInt().coerceIn(0, lastIdx)
        if (currentIdx == safeSelected && toIndex == safeSelected) {
            progress.snapTo(safeSelected.toFloat())
            splashProgress.snapTo(1f)
            return@LaunchedEffect
        }

        fromIndex = currentIdx
        toIndex = safeSelected
        progress.snapTo(fromIndex.toFloat())
        splashProgress.snapTo(0f)

        val spec = when (motionId) {
            MenuMotionId.GRAVITY_DROP -> tween<Float>(360, easing = FastOutSlowInEasing)
            MenuMotionId.LIQUID_SLINGSHOT -> tween<Float>(420, easing = FastOutSlowInEasing)
            MenuMotionId.JELLY_WOBBLE -> spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow)
            MenuMotionId.MAGNETIC_SPRING -> spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
            else -> tween<Float>(340, easing = FastOutSlowInEasing)
        }

        launch {
            progress.animateTo(safeSelected.toFloat(), animationSpec = spec)
            if (motionId == MenuMotionId.GRAVITY_DROP) {
                splashProgress.animateTo(1f, animationSpec = tween(420))
            } else {
                splashProgress.snapTo(1f)
            }
        }
    }

    val trackColor = palette.resolvedTrackColor(dockOpacity)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(if (dockOpacity > 0.45f) palette.shadowElevation else 0.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(trackColor)
            .border(palette.borderWidth, palette.borderCard, CircleShape)
            .padding(5.dp)
    ) {
        val count = tabs.size.coerceAtLeast(1)
        val density = LocalDensity.current

        // Lapisan indikator cair / fisika di belakang teks tab
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tabWidthPx = size.width / count
            val heightPx = size.height
            val rawPos = progress.value
            val span = (toIndex - fromIndex).toFloat()
            val t = if (span != 0f) ((rawPos - fromIndex) / span).coerceIn(0f, 1f) else 1f

            var xPx = rawPos * tabWidthPx
            var yOffsetPx = 0f
            var scaleX = 1f
            var scaleY = 1f
            var alpha = 1f

            when (motionId) {
                MenuMotionId.GRAVITY_DROP -> {
                    yOffsetPx = sin(t * PI).toFloat() * with(density) { 12.dp.toPx() }
                    scaleX = 1f - sin(t * PI).toFloat() * 0.24f
                    scaleY = 1f + sin(t * PI).toFloat() * 0.28f

                    // Ekor tetesan cairan (Gooey tail)
                    if (t in 0.05f..0.95f) {
                        val tailPos = (rawPos - (span * 0.22f)).coerceIn(0f, (count - 1).toFloat())
                        drawPillIndicator(
                            x = tailPos * tabWidthPx + tabWidthPx * 0.22f,
                            y = yOffsetPx * 0.65f,
                            w = tabWidthPx * 0.56f,
                            h = heightPx * 0.82f,
                            brush = palette.pillBrush,
                            borderColor = palette.borderActive,
                            alpha = sin(t * PI).toFloat() * 0.75f
                        )
                    }
                    // Percikan & riak air saat mendarat
                    if (splashProgress.value < 1f && t >= 0.95f) {
                        drawWaterSplash(
                            cx = toIndex * tabWidthPx + tabWidthPx / 2f,
                            cy = heightPx / 2f,
                            p = splashProgress.value,
                            accent = palette.accent
                        )
                    }
                }

                MenuMotionId.LIQUID_SLINGSHOT -> {
                    val stretch = if (t in 0.1f..0.9f) 1f + sin(t * PI).toFloat() * 0.36f else 1f
                    scaleX = stretch
                    scaleY = 1f / sqrt(stretch)
                }

                MenuMotionId.LEVITATE_ARC -> {
                    yOffsetPx = -sin(t * PI).toFloat() * with(density) { 11.dp.toPx() }
                    scaleX = 1f + sin(t * PI).toFloat() * 0.08f
                    scaleY = scaleX
                }

                MenuMotionId.JELLY_WOBBLE -> {
                    val wobble = exp(-4.5f * t) * sin(t * PI * 4.0).toFloat() * 0.22f
                    scaleX = 1f + wobble
                    scaleY = 1f - wobble * 0.8f
                }

                MenuMotionId.PORTAL_WARP -> {
                    if (t < 0.5f) {
                        val p = t / 0.5f
                        xPx = fromIndex * tabWidthPx
                        scaleX = 1f - p * 0.8f
                        scaleY = scaleX
                        alpha = 1f - p
                    } else {
                        val p = (t - 0.5f) / 0.5f
                        xPx = toIndex * tabWidthPx
                        scaleX = 0.2f + p * 0.8f
                        scaleY = scaleX
                        alpha = p
                    }
                }

                MenuMotionId.FLIP_3D -> {
                    scaleX = abs(cos(t * PI).toFloat()).coerceAtLeast(0.18f)
                }

                MenuMotionId.MAGNETIC_SPRING,
                MenuMotionId.STAGGER_UNBLUR -> {
                    val stretch = 1f + sin(t * PI).toFloat() * 0.12f
                    scaleX = stretch
                    scaleY = 1f / sqrt(stretch)
                }
            }

            val finalW = tabWidthPx * scaleX
            val finalH = heightPx * scaleY
            val centeredX = xPx + (tabWidthPx - finalW) / 2f
            val centeredY = yOffsetPx + (heightPx - finalH) / 2f

            drawPillIndicator(
                x = centeredX,
                y = centeredY,
                w = finalW,
                h = finalH,
                brush = palette.pillBrush,
                borderColor = palette.borderActive,
                alpha = alpha
            )
        }

        // Baris label tab interaktif
        Row(modifier = Modifier.fillMaxSize()) {
            tabs.forEachIndexed { index, title ->
                val isSelected = index == safeSelected
                val badge = badgeCounts[index] ?: 0
                val cd = contentDescriptions[index]
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .then(
                            if (cd != null) Modifier.semantics { contentDescription = cd } else Modifier
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectTab(index) }
                        .padding(horizontal = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = title,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) palette.activeTabText else palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (badge > 0) {
                            Spacer(Modifier.width(4.dp))
                            Badge(
                                containerColor = palette.accent,
                                contentColor = palette.activeTabText
                            ) {
                                Text(badge.coerceAtMost(99).toString(), fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawPillIndicator(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    brush: Brush,
    borderColor: Color,
    alpha: Float
) {
    val radius = CornerRadius(h / 2f, h / 2f)
    drawRoundRect(
        brush = brush,
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = radius,
        alpha = alpha.coerceIn(0f, 1f)
    )
    drawRoundRect(
        color = borderColor.copy(alpha = borderColor.alpha * alpha.coerceIn(0f, 1f)),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = radius,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
    )
}

private fun DrawScope.drawWaterSplash(cx: Float, cy: Float, p: Float, accent: Color) {
    val fade = (1f - p).coerceIn(0f, 1f)
    // Riak melingkar
    drawCircle(
        color = accent.copy(alpha = fade * 0.65f),
        radius = (10f + p * 34f).dp.toPx(),
        center = Offset(cx, cy),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
    )
    // 6 Butir percikan air
    val angles = listOf(-145.0, -110.0, -70.0, -35.0, 35.0, 145.0)
    angles.forEach { deg ->
        val rad = Math.toRadians(deg)
        val dist = (8f + p * 26f).dp.toPx()
        val dx = cx + (cos(rad) * dist).toFloat()
        val dy = cy + (sin(rad) * dist).toFloat() - (4f * p).dp.toPx()
        drawCircle(
            color = accent.copy(alpha = fade),
            radius = (3.5f * (1f - p * 0.6f)).dp.toPx(),
            center = Offset(dx, dy)
        )
    }
}

/**
 * Kartu UI universal yang otomatis mengikuti ke-12 tema & pengaturan opasitas
 */
@Composable
fun ThemedCard(
    config: AppearanceConfig,
    palette: ThemePalette,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val surfaceColor = palette.resolvedSurfaceColor(config.surfaceOpacity)
    val shape = RoundedCornerShape(palette.cardCorner)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = surfaceColor,
        border = BorderStroke(palette.borderWidth, palette.borderCard),
        shadowElevation = if (config.surfaceOpacity > 0.45f) palette.shadowElevation else 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

/**
 * Layar Pengaturan Tampilan Lengkap (Siap ditempel di Menu Pengaturan Aplikasi Android Anda):
 * 1. 4 Slider Opasitas & Blur
 * 2. 12 Pilihan Gaya Tampilan UI
 * 3. 8 Pilihan Animasi Perpindahan Menu
 */
@Composable
fun AppearanceSettingsScreen(
    repo: AppearanceRepository,
    config: AppearanceConfig,
    palette: ThemePalette,
    onOpenYourExistingImagePicker: () -> Unit,
    modifier: Modifier = Modifier,
    hasWallpaperOverride: Boolean = false,
    onClearWallpaper: () -> Unit = { repo.clearWallpaper() },
    contentPadding: PaddingValues = PaddingValues(bottom = 32.dp),
    headerContent: (LazyListScope.() -> Unit)? = null,
    footerContent: (LazyListScope.() -> Unit)? = null
) {
    val hasActiveWallpaper = !config.wallpaperUri.isNullOrBlank() || hasWallpaperOverride

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = contentPadding
    ) {
        headerContent?.invoke(this)

        // BAGIAN 1: SLIDER OPASITAS & TOMBOL KE MENU GAMBAR ANDA
        item {
            ThemedCard(config = config, palette = palette) {
                Text(
                    text = "1. Opasitas Tampilan & Latar Gambar",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Atur transparansi seluruh kartu dan navigasi agar menyatu dengan gambar latar aplikasi Anda.",
                    fontSize = 12.sp,
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(12.dp))

                OpacitySliderRow(
                    label = "Opasitas Kartu & Panel",
                    valueText = "${(config.surfaceOpacity * 100).toInt()}%",
                    value = config.surfaceOpacity,
                    range = 0.05f..1.0f,
                    palette = palette,
                    onValueChange = { repo.setSurfaceOpacity(it) }
                )

                OpacitySliderRow(
                    label = "Opasitas Dock Navigasi",
                    valueText = "${(config.dockOpacity * 100).toInt()}%",
                    value = config.dockOpacity,
                    range = 0.05f..1.0f,
                    palette = palette,
                    onValueChange = { repo.setDockOpacity(it) }
                )

                OpacitySliderRow(
                    label = "Kegelapan Lapisan Gambar (Dimmer)",
                    valueText = "${(config.dimmerOpacity * 100).toInt()}%",
                    value = config.dimmerOpacity,
                    range = 0.0f..0.85f,
                    palette = palette,
                    onValueChange = { repo.setDimmerOpacity(it) }
                )

                OpacitySliderRow(
                    label = "Intensitas Blur Gambar (Android 12+)",
                    valueText = "${config.backdropBlurDp.toInt()} dp",
                    value = config.backdropBlurDp,
                    range = 0f..36f,
                    palette = palette,
                    onValueChange = { repo.setBackdropBlur(it) }
                )

                if (hasActiveWallpaper) {
                    val previewContext = LocalContext.current
                    val localBg = remember(config.wallpaperUri, hasWallpaperOverride) {
                        File(previewContext.filesDir, "bg_image.jpg").takeIf { it.exists() }
                    }
                    val previewModel: Any? = remember(config.wallpaperUri, localBg?.lastModified()) {
                        config.wallpaperUri?.takeIf { it.isNotBlank() }?.let { raw ->
                            val parsed = Uri.parse(raw)
                            if (parsed.scheme == "file" && !parsed.path.isNullOrBlank()) File(parsed.path!!) else parsed
                        } ?: localBg
                    }
                    if (previewModel != null) {
                        var previewFallback by remember(previewModel) { mutableStateOf(false) }
                        val resolvedPreview: Any? = if (!previewFallback) previewModel else localBg
                        val previewKey = "settings-preview-$resolvedPreview-${localBg?.lastModified() ?: 0L}"
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, palette.borderActive, RoundedCornerShape(12.dp))
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(previewContext)
                                    .data(resolvedPreview)
                                    .memoryCacheKey(previewKey)
                                    .diskCacheKey(previewKey)
                                    .allowHardware(false)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                onError = {
                                    if (!previewFallback && localBg != null) previewFallback = true
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = config.dimmerOpacity.coerceIn(0f, 0.85f)))
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onOpenYourExistingImagePicker,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                    ) {
                        Text("Buka Menu Gambar", color = palette.activeTabText, fontWeight = FontWeight.Bold)
                    }
                    if (hasActiveWallpaper) {
                        OutlinedButton(
                            onClick = onClearWallpaper,
                            border = BorderStroke(1.dp, palette.borderActive)
                        ) {
                            Text("Hapus Gambar", color = palette.textPrimary)
                        }
                    }
                }
            }
        }

        // BAGIAN 2: 12 GAYA TAMPILAN UI
        item {
            ThemedCard(config = config, palette = palette) {
                Text(
                    text = "2. Pilih Gaya Tampilan UI (12 Preset)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(10.dp))

                AppThemeId.entries.forEach { themeItem ->
                    val isSelected = themeItem == config.themeId
                    val itemPalette = ThemePresets.getPalette(themeItem)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.resolvedTrackColor(config.dockOpacity))
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) palette.accent else palette.borderCard,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { repo.setTheme(themeItem) }
                            .padding(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.linearGradient(listOf(itemPalette.pageBg, itemPalette.accent))
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(themeItem.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.textPrimary)
                            Text(themeItem.subtitle, fontSize = 12.sp, color = palette.textSecondary)
                        }
                    }
                }
            }
        }

        // BAGIAN 3: 8 GAYA ANIMASI PERPINDAHAN MENU
        item {
            ThemedCard(config = config, palette = palette) {
                Text(
                    text = "3. Gaya Animasi Perpindahan Menu (8 Fisika)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(10.dp))

                MenuMotionId.entries.forEach { motionItem ->
                    val isSelected = motionItem == config.motionId
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.resolvedTrackColor(config.dockOpacity))
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) palette.accent else palette.borderCard,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { repo.setMotion(motionItem) }
                            .padding(12.dp)
                    ) {
                        Text(motionItem.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.textPrimary)
                        Text(motionItem.subtitle, fontSize = 12.sp, color = palette.textSecondary)
                    }
                }
            }
        }

        footerContent?.invoke(this)
    }
}

@Composable
private fun OpacitySliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    palette: ThemePalette,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
            Text(valueText, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.textSecondary.copy(alpha = 0.25f)
            )
        )
    }
}
