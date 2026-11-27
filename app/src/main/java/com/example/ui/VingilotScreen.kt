package com.example.ui

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sailing
import androidx.compose.material.icons.filled.TabletMac
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.CameraPreset
import com.example.model.EarendilCameraPreset
import com.example.model.MiniVingilotCameraPreset
import com.example.model.RenderMode
import com.example.model.ViewerSubject
import com.example.threed.gl.VingilotGLSurfaceView
import com.example.threed.gl.VingilotRenderer
import com.example.ui.theme.DeepGlassSurface
import com.example.ui.theme.ElevatedGlass
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.MistSilver
import com.example.ui.theme.SilmarilGold
import com.example.ui.theme.SilverBorder
import com.example.ui.theme.StarlightSilver
import com.example.wallpaper.VingilotWallpaperService
import kotlinx.coroutines.launch

@Composable
fun VingilotScreen(
    viewModel: VingilotViewModel,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeSubject by viewModel.activeSubject.collectAsStateWithLifecycle()
    val activeCamera by viewModel.activeCamera.collectAsStateWithLifecycle()
    val activeMiniCamera by viewModel.activeMiniCamera.collectAsStateWithLifecycle()
    val activeEarendilCamera by viewModel.activeEarendilCamera.collectAsStateWithLifecycle()
    val renderMode by viewModel.renderMode.collectAsStateWithLifecycle()
    val meshStats by viewModel.meshStats.collectAsStateWithLifecycle()
    val hudVisible by viewModel.hudVisible.collectAsStateWithLifecycle()
    val tabletPortraitPreview by viewModel.tabletPortraitPreview.collectAsStateWithLifecycle()
    val textures by viewModel.texturePreviews.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()

    var showStudioSheet by remember { mutableStateOf(false) }
    var showEarendilConcept by remember { mutableStateOf(false) }

    val latestSubject by rememberUpdatedState(activeSubject)

    val renderer = remember {
        VingilotRenderer(
            context = context.applicationContext,
            isWallpaper = false,
            onStatsReady = { stats -> viewModel.updateStats(stats) },
        )
    }

    val glSurfaceView = remember {
        VingilotGLSurfaceView(
            context = context,
            renderer = renderer,
            onDoubleTapReset = {
                when (latestSubject) {
                    ViewerSubject.HERO_EARENDIL -> {
                        viewModel.selectEarendilCamera(EarendilCameraPreset.FULL_HERO)
                        renderer.applyEarendilCameraPreset(EarendilCameraPreset.FULL_HERO)
                    }
                    ViewerSubject.SHIP_MINI_VINGILOT -> {
                        viewModel.selectMiniCamera(MiniVingilotCameraPreset.FULL_BOAT)
                        renderer.applyMiniVingilotCameraPreset(MiniVingilotCameraPreset.FULL_BOAT)
                    }
                    ViewerSubject.SHIP_VINGILOT -> {
                        viewModel.selectCamera(CameraPreset.FULL_SHIP)
                        renderer.applyCameraPreset(CameraPreset.FULL_SHIP)
                    }
                }
            },
        )
    }

    LaunchedEffect(settings, renderMode) {
        renderer.settings = settings
        renderer.renderMode = renderMode
    }

    LaunchedEffect(activeSubject) {
        glSurfaceView.queueEvent {
            renderer.setSubject(activeSubject)
        }
    }

    DisposableEffect(lifecycleOwner, glSurfaceView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glSurfaceView.onResume()
                Lifecycle.Event.ON_PAUSE -> glSurfaceView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glSurfaceView.queueEvent { renderer.release() }
        }
    }

    val createZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportToUri(uri)
        }
    }

    LaunchedEffect(exportState) {
        when (exportState) {
            is ExportUiState.Success -> {
                snackbarHostState.showSnackbar((exportState as ExportUiState.Success).message)
            }
            is ExportUiState.Error -> {
                snackbarHostState.showSnackbar((exportState as ExportUiState.Error).message)
            }
            else -> Unit
        }
    }

    val baseDensity = LocalDensity.current
    val activeDensity = if (tabletPortraitPreview) {
        Density(
            density = baseDensity.density * 0.66f,
            fontScale = baseDensity.fontScale * 0.90f,
        )
    } else {
        baseDensity
    }

    // Outer container: normal full-screen OR simulated 13-14" portrait tablet bezel
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAbyss)
            .then(
                if (tabletPortraitPreview) {
                    Modifier.statusBarsPadding().navigationBarsPadding().padding(10.dp)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        val appStageModifier = if (tabletPortraitPreview) {
            val hostAspect = maxWidth / maxHeight.coerceAtLeast(1.dp)
            val portraitTabletAspect = 10f / 16f
            val sized = if (hostAspect > portraitTabletAspect) {
                Modifier.fillMaxHeight().aspectRatio(portraitTabletAspect)
            } else {
                Modifier.fillMaxWidth().aspectRatio(portraitTabletAspect)
            }
            sized
                .clip(RoundedCornerShape(26.dp))
                .border(2.5.dp, SilmarilGold.copy(alpha = 0.50f), RoundedCornerShape(26.dp))
                .background(MidnightAbyss)
        } else {
            Modifier.fillMaxSize()
        }

        Box(modifier = appStageModifier) {
            // Full-bleed OpenGL ES 3.0 3D Viewport
            AndroidView(
                factory = { glSurfaceView },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("vingilot_3d_viewport"),
            )

            CompositionLocalProvider(LocalDensity provides activeDensity) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Subtle top vignette for legible HUD typography
                    AnimatedVisibility(
                        visible = hudVisible,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.TopCenter),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(MidnightAbyss.copy(alpha = 0.78f), MidnightAbyss.copy(alpha = 0f)),
                                    ),
                                ),
                        )
                    }

                    // Top Floating Header Bar
                    val topPadModifier = if (tabletPortraitPreview) {
                        Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                    } else {
                        Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(topPadModifier)
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AnimatedVisibility(visible = hudVisible, enter = fadeIn(), exit = fadeOut()) {
                            Column {
                                Text(
                                    text = when (activeSubject) {
                                        ViewerSubject.HERO_EARENDIL -> "ЭАРЕНДИЛЬ"
                                        ViewerSubject.SHIP_MINI_VINGILOT -> "MINI VINGILOT"
                                        ViewerSubject.SHIP_VINGILOT -> "VINGILOT"
                                    },
                                    style = MaterialTheme.typography.displaySmall,
                                    color = StarlightSilver,
                                )
                                Text(
                                    text = buildString {
                                        append(
                                            when (activeSubject) {
                                                ViewerSubject.HERO_EARENDIL -> "Мореход • Плащ и волосы на ветру"
                                                ViewerSubject.SHIP_MINI_VINGILOT -> "Однопарусный чёлн • Эарендиль на руле • ${settings.atmosphere.title}"
                                                ViewerSubject.SHIP_VINGILOT -> "Swan-Ship of Eärendil • ${settings.atmosphere.title}"
                                            },
                                        )
                                        if (tabletPortraitPreview) append(" • 13–14″ Портрет")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SilmarilGold,
                                )
                            }
                        }

                        if (!hudVisible) {
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AnimatedVisibility(visible = hudVisible, enter = fadeIn(), exit = fadeOut()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    // Global 13-14" Portrait Tablet Preview Mode toggle
                                    IconButton(
                                        onClick = { viewModel.toggleTabletPortraitPreview() },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(DeepGlassSurface)
                                            .border(
                                                1.dp,
                                                if (tabletPortraitPreview) SilmarilGold else SilverBorder,
                                                CircleShape,
                                            )
                                            .testTag("toggle_tablet_preview_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.TabletMac,
                                            contentDescription = "Планшет 13–14″ портретный режим",
                                            tint = if (tabletPortraitPreview) SilmarilGold else StarlightSilver,
                                        )
                                    }

                                    IconButton(
                                        onClick = { showEarendilConcept = true },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(DeepGlassSurface)
                                            .border(1.dp, SilmarilGold, CircleShape)
                                            .testTag("open_earendil_concept_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Image,
                                            contentDescription = "Предпросмотр эскиза Эарендиля",
                                            tint = SilmarilGold,
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            val next = when (activeSubject) {
                                                ViewerSubject.SHIP_VINGILOT -> ViewerSubject.SHIP_MINI_VINGILOT
                                                ViewerSubject.SHIP_MINI_VINGILOT -> ViewerSubject.HERO_EARENDIL
                                                ViewerSubject.HERO_EARENDIL -> ViewerSubject.SHIP_VINGILOT
                                            }
                                            viewModel.selectSubject(next)
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(DeepGlassSurface)
                                            .border(
                                                1.dp,
                                                if (activeSubject != ViewerSubject.SHIP_VINGILOT) SilmarilGold else SilverBorder,
                                                CircleShape,
                                            )
                                            .testTag("toggle_subject_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (activeSubject == ViewerSubject.HERO_EARENDIL) {
                                                Icons.Default.Person
                                            } else {
                                                Icons.Default.Sailing
                                            },
                                            contentDescription = "Переключить 3D-модель",
                                            tint = if (activeSubject != ViewerSubject.SHIP_VINGILOT) SilmarilGold else StarlightSilver,
                                        )
                                    }

                                    IconButton(
                                        onClick = { viewModel.toggleRenderMode() },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(DeepGlassSurface)
                                            .border(
                                                1.dp,
                                                if (renderMode == RenderMode.WIREFRAME) SilmarilGold else SilverBorder,
                                                CircleShape,
                                            )
                                            .testTag("toggle_wireframe_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (renderMode == RenderMode.WIREFRAME) Icons.Default.Layers else Icons.Default.GridOn,
                                            contentDescription = "Toggle Wireframe",
                                            tint = if (renderMode == RenderMode.WIREFRAME) SilmarilGold else StarlightSilver,
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { viewModel.toggleHud() },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(DeepGlassSurface)
                                    .border(1.dp, SilverBorder, CircleShape)
                                    .testTag("toggle_hud_button"),
                            ) {
                                Icon(
                                    imageVector = if (hudVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (hudVisible) "Hide Controls" else "Show Controls",
                                    tint = StarlightSilver,
                                )
                            }
                        }
                    }

                    // Bottom Floating Control Dock
                    val bottomPadModifier = if (tabletPortraitPreview) {
                        Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                    } else {
                        Modifier.navigationBarsPadding().padding(horizontal = 14.dp, vertical = 12.dp)
                    }

                    AnimatedVisibility(
                        visible = hudVisible,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .then(bottomPadModifier),
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(DeepGlassSurface)
                                .border(1.dp, HairlineBorder, RoundedCornerShape(24.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Subject & Preview Switch Row (Ship 3D | Earendil 3D | Sketch | 13-14" Portrait Tablet)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FilterChip(
                                    selected = activeSubject == ViewerSubject.SHIP_VINGILOT,
                                    onClick = { viewModel.selectSubject(ViewerSubject.SHIP_VINGILOT) },
                                    label = { Text("Вингилот 3D") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Sailing,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier.testTag("chip_subject_ship"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SilmarilGold.copy(alpha = 0.22f),
                                        selectedLabelColor = SilmarilGold,
                                        selectedLeadingIconColor = SilmarilGold,
                                        labelColor = MistSilver,
                                        iconColor = MistSilver,
                                    ),
                                )

                                FilterChip(
                                    selected = activeSubject == ViewerSubject.SHIP_MINI_VINGILOT,
                                    onClick = { viewModel.selectSubject(ViewerSubject.SHIP_MINI_VINGILOT) },
                                    label = { Text("Мини 3D") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Sailing,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier.testTag("chip_subject_mini_ship"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SilmarilGold.copy(alpha = 0.22f),
                                        selectedLabelColor = SilmarilGold,
                                        selectedLeadingIconColor = SilmarilGold,
                                        labelColor = MistSilver,
                                        iconColor = MistSilver,
                                    ),
                                )

                                FilterChip(
                                    selected = activeSubject == ViewerSubject.HERO_EARENDIL,
                                    onClick = { viewModel.selectSubject(ViewerSubject.HERO_EARENDIL) },
                                    label = { Text("Эарендиль 3D") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Person,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier.testTag("chip_subject_earendil_3d"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SilmarilGold.copy(alpha = 0.22f),
                                        selectedLabelColor = SilmarilGold,
                                        selectedLeadingIconColor = SilmarilGold,
                                        labelColor = MistSilver,
                                        iconColor = MistSilver,
                                    ),
                                )

                                FilterChip(
                                    selected = showEarendilConcept,
                                    onClick = { showEarendilConcept = true },
                                    label = { Text("Эскиз") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Image,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier.testTag("chip_earendil_concept"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SilmarilGold.copy(alpha = 0.22f),
                                        selectedLabelColor = SilmarilGold,
                                        selectedLeadingIconColor = SilmarilGold,
                                        labelColor = SilmarilGold,
                                        iconColor = SilmarilGold,
                                    ),
                                )

                                FilterChip(
                                    selected = tabletPortraitPreview,
                                    onClick = { viewModel.toggleTabletPortraitPreview() },
                                    label = { Text("Планшет 13–14″") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.TabletMac,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier.testTag("chip_tablet_portrait_preview"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SilmarilGold.copy(alpha = 0.22f),
                                        selectedLabelColor = SilmarilGold,
                                        selectedLeadingIconColor = SilmarilGold,
                                        labelColor = MistSilver,
                                        iconColor = MistSilver,
                                    ),
                                )
                            }

                            // Camera Presets + Auto-Orbit Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FilterChip(
                                    selected = settings.autoOrbit,
                                    onClick = { viewModel.toggleAutoOrbit() },
                                    label = { Text("Orbit") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Loop,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier.testTag("toggle_orbit_chip"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SilmarilGold.copy(alpha = 0.22f),
                                        selectedLabelColor = SilmarilGold,
                                        selectedLeadingIconColor = SilmarilGold,
                                        labelColor = MistSilver,
                                        iconColor = MistSilver,
                                    ),
                                )

                                when (activeSubject) {
                                    ViewerSubject.HERO_EARENDIL -> {
                                        EarendilCameraPreset.entries.forEach { preset ->
                                            val selected = activeEarendilCamera == preset
                                            FilterChip(
                                                selected = selected,
                                                onClick = {
                                                    viewModel.selectEarendilCamera(preset)
                                                    glSurfaceView.queueEvent { renderer.applyEarendilCameraPreset(preset) }
                                                },
                                                label = { Text(preset.label) },
                                                modifier = Modifier.testTag("earendil_camera_${preset.name.lowercase()}"),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ElevatedGlass,
                                                    selectedLabelColor = StarlightSilver,
                                                    labelColor = MistSilver,
                                                ),
                                            )
                                        }
                                    }
                                    ViewerSubject.SHIP_MINI_VINGILOT -> {
                                        MiniVingilotCameraPreset.entries.forEach { preset ->
                                            val selected = activeMiniCamera == preset
                                            FilterChip(
                                                selected = selected,
                                                onClick = {
                                                    viewModel.selectMiniCamera(preset)
                                                    glSurfaceView.queueEvent { renderer.applyMiniVingilotCameraPreset(preset) }
                                                },
                                                label = { Text(preset.label) },
                                                modifier = Modifier.testTag("mini_camera_${preset.name.lowercase()}"),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ElevatedGlass,
                                                    selectedLabelColor = StarlightSilver,
                                                    labelColor = MistSilver,
                                                ),
                                            )
                                        }
                                    }
                                    ViewerSubject.SHIP_VINGILOT -> {
                                        CameraPreset.entries.forEach { preset ->
                                            val selected = activeCamera == preset
                                            FilterChip(
                                                selected = selected,
                                                onClick = {
                                                    viewModel.selectCamera(preset)
                                                    glSurfaceView.queueEvent { renderer.applyCameraPreset(preset) }
                                                },
                                                label = { Text(preset.label) },
                                                modifier = Modifier.testTag("camera_${preset.name.lowercase()}"),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ElevatedGlass,
                                                    selectedLabelColor = StarlightSilver,
                                                    labelColor = MistSilver,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }

                            // Primary Actions Row: Apply Live Wallpaper + Studio & Export
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = {
                                        launchLiveWallpaperPicker(context) { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1.35f)
                                        .height(48.dp)
                                        .testTag("set_wallpaper_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SilmarilGold,
                                        contentColor = MidnightAbyss,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(Icons.Default.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Set Live Wallpaper", fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = { showStudioSheet = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_studio_sheet_button"),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(Icons.Default.Tune, contentDescription = null, tint = StarlightSilver, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Studio & OBJ", color = StarlightSilver)
                                }
                            }
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .then(
                                if (tabletPortraitPreview) {
                                    Modifier.padding(top = 72.dp, start = 16.dp, end = 16.dp)
                                } else {
                                    Modifier.statusBarsPadding().padding(top = 72.dp, start = 16.dp, end = 16.dp)
                                },
                            ),
                    )
                }
            }
        }
    }

    if (showStudioSheet) {
        val defaultZipName = when (activeSubject) {
            ViewerSubject.HERO_EARENDIL -> "earendil_3d_model.zip"
            ViewerSubject.SHIP_MINI_VINGILOT -> "mini_vingilot_3d_model.zip"
            ViewerSubject.SHIP_VINGILOT -> "vingilot_3d_model.zip"
        }
        StudioBottomSheet(
            settings = settings,
            meshStats = meshStats,
            textures = textures,
            exportState = exportState,
            tabletPortraitPreview = tabletPortraitPreview,
            onDismiss = {
                showStudioSheet = false
                viewModel.clearExportMessage()
            },
            onSelectAtmosphere = viewModel::setAtmosphere,
            onWindChange = viewModel::setWindStrength,
            onWaveChange = viewModel::setWaveIntensity,
            onSilmarilChange = viewModel::setSilmarilGlow,
            onStarDensityChange = viewModel::setStarDensity,
            onWallpaperDistanceChange = viewModel::setWallpaperDistance,
            onToggleOcean = viewModel::setShowOcean,
            onToggleParallax = viewModel::setHomeParallax,
            onResetDefaults = viewModel::resetDefaults,
            onSaveZipClick = { createZipLauncher.launch(defaultZipName) },
            onShareZipClick = {
                viewModel.prepareShareFile { file ->
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file,
                    )
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/zip"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(
                            Intent.EXTRA_SUBJECT,
                            when (activeSubject) {
                                ViewerSubject.HERO_EARENDIL -> "Earendil 3D Model (.OBJ + Textures)"
                                ViewerSubject.SHIP_MINI_VINGILOT -> "Mini Vingilot 3D Model (.OBJ + Textures)"
                                ViewerSubject.SHIP_VINGILOT -> "Vingilot 3D Model (.OBJ + Textures)"
                            },
                        )
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share 3D Model"))
                }
            },
        )
    }

    if (showEarendilConcept) {
        EarendilConceptDialog(
            is3dHeroActive = activeSubject == ViewerSubject.HERO_EARENDIL,
            isTabletPortraitMode = tabletPortraitPreview,
            onToggleTabletPortraitMode = { viewModel.toggleTabletPortraitPreview() },
            onSwitchTo3dModel = {
                showEarendilConcept = false
                viewModel.selectSubject(ViewerSubject.HERO_EARENDIL)
            },
            onDismiss = { showEarendilConcept = false },
        )
    }
}

private fun launchLiveWallpaperPicker(context: Context, onFallbackMessage: (String) -> Unit) {
    val component = ComponentName(context, VingilotWallpaperService::class.java)
    val directIntent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
        putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
    }
    try {
        context.startActivity(directIntent)
    } catch (_: Exception) {
        try {
            context.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
        } catch (_: Exception) {
            onFallbackMessage("Open system Wallpaper settings and select Vingilot 3D.")
        }
    }
}
