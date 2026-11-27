package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AtmospherePreset
import com.example.model.MeshStats
import com.example.model.VingilotSettings
import com.example.threed.mesh.MaterialType
import com.example.threed.texture.MaterialTextures
import com.example.ui.theme.AstralNavy
import com.example.ui.theme.CelestialCyan
import com.example.ui.theme.ElevatedGlass
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.MistSilver
import com.example.ui.theme.SilmarilGold
import com.example.ui.theme.SilverBorder
import com.example.ui.theme.StarlightSilver

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioBottomSheet(
    settings: VingilotSettings,
    meshStats: MeshStats,
    textures: Map<MaterialType, MaterialTextures>,
    exportState: ExportUiState,
    tabletPortraitPreview: Boolean = false,
    onDismiss: () -> Unit,
    onSelectAtmosphere: (AtmospherePreset) -> Unit,
    onWindChange: (Float) -> Unit,
    onWaveChange: (Float) -> Unit,
    onSilmarilChange: (Float) -> Unit,
    onStarDensityChange: (Float) -> Unit,
    onWallpaperDistanceChange: (Float) -> Unit,
    onToggleOcean: (Boolean) -> Unit,
    onToggleParallax: (Boolean) -> Unit,
    onResetDefaults: () -> Unit,
    onSaveZipClick: () -> Unit,
    onShareZipClick: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Atmosphere", "Motion & Light", "Mesh & Export")
    val baseDensity = LocalDensity.current
    val activeDensity = if (tabletPortraitPreview) {
        Density(baseDensity.density * 0.66f, baseDensity.fontScale * 0.90f)
    } else {
        baseDensity
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AstralNavy,
        contentColor = StarlightSilver,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        CompositionLocalProvider(LocalDensity provides activeDensity) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp),
            ) {
            Text(
                text = "VINGILOT STUDIO",
                style = MaterialTheme.typography.headlineSmall,
                color = SilmarilGold,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Text(
                text = "Live Wallpaper & 3D Asset Configuration",
                style = MaterialTheme.typography.bodyMedium,
                color = MistSilver,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
            )

            Spacer(modifier = Modifier.height(12.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = SilmarilGold,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = SilmarilGold,
                    )
                },
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        modifier = Modifier.testTag("studio_tab_$idx"),
                        text = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedTab == idx) SilmarilGold else MistSilver,
                            )
                        },
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (selectedTab) {
                    0 -> AtmosphereTab(
                        settings = settings,
                        onSelectAtmosphere = onSelectAtmosphere,
                        onToggleOcean = onToggleOcean,
                        onToggleParallax = onToggleParallax,
                    )
                    1 -> MotionLightTab(
                        settings = settings,
                        onWindChange = onWindChange,
                        onWaveChange = onWaveChange,
                        onSilmarilChange = onSilmarilChange,
                        onStarDensityChange = onStarDensityChange,
                        onWallpaperDistanceChange = onWallpaperDistanceChange,
                        onResetDefaults = onResetDefaults,
                    )
                    else -> MeshExportTab(
                        meshStats = meshStats,
                        textures = textures,
                        exportState = exportState,
                        onSaveZipClick = onSaveZipClick,
                        onShareZipClick = onShareZipClick,
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun AtmosphereTab(
    settings: VingilotSettings,
    onSelectAtmosphere: (AtmospherePreset) -> Unit,
    onToggleOcean: (Boolean) -> Unit,
    onToggleParallax: (Boolean) -> Unit,
) {
    AtmospherePreset.entries.forEach { preset ->
        val selected = settings.atmosphere == preset
        val swatchStart = Color(
            red = preset.skyZenith[0].coerceIn(0f, 1f),
            green = preset.skyZenith[1].coerceIn(0f, 1f),
            blue = preset.skyZenith[2].coerceIn(0f, 1f),
        )
        val swatchEnd = Color(
            red = preset.skyHorizon[0].coerceIn(0f, 1f),
            green = preset.skyHorizon[1].coerceIn(0f, 1f),
            blue = preset.skyHorizon[2].coerceIn(0f, 1f),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (selected) ElevatedGlass else MidnightAbyss.copy(alpha = 0.55f))
                .border(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) SilmarilGold else SilverBorder,
                    shape = RoundedCornerShape(16.dp),
                )
                .clickable { onSelectAtmosphere(preset) }
                .padding(14.dp)
                .testTag("atmosphere_${preset.id}"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(swatchStart, swatchEnd)))
                    .border(1.dp, SilverBorder, CircleShape),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) SilmarilGold else StarlightSilver,
                )
                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistSilver,
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = SilmarilGold,
                )
            }
        }
    }

    ToggleRow(
        title = "Render Belegaer Ocean",
        subtitle = "Animated normal-mapped water ripples & wake",
        checked = settings.showOcean,
        onCheckedChange = onToggleOcean,
        testTag = "toggle_ocean_switch",
    )

    ToggleRow(
        title = "Home Screen Swipe Parallax",
        subtitle = "Camera glides gently across launcher pages",
        checked = settings.homeParallax,
        onCheckedChange = onToggleParallax,
        testTag = "toggle_parallax_switch",
    )
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MidnightAbyss.copy(alpha = 0.45f))
            .border(1.dp, SilverBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = StarlightSilver)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MistSilver)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = MidnightAbyss,
                checkedTrackColor = SilmarilGold,
            ),
        )
    }
}

@Composable
private fun MotionLightTab(
    settings: VingilotSettings,
    onWindChange: (Float) -> Unit,
    onWaveChange: (Float) -> Unit,
    onSilmarilChange: (Float) -> Unit,
    onStarDensityChange: (Float) -> Unit,
    onWallpaperDistanceChange: (Float) -> Unit,
    onResetDefaults: () -> Unit,
) {
    StudioSlider("Sail Wind Billow", settings.windStrength, 0f..1.4f, onWindChange)
    StudioSlider("Ocean Swell & Roll", settings.waveIntensity, 0f..1.4f, onWaveChange)
    StudioSlider("Silmaril Radiance", settings.silmarilGlow, 0.2f..1.5f, onSilmarilChange)
    StudioSlider("Starfield Density", settings.starDensity, 0.2f..1.5f, onStarDensityChange)
    StudioSlider("Wallpaper Camera Distance", settings.wallpaperDistance, 5.8f..11.5f, onWallpaperDistanceChange)

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = onResetDefaults) {
            Icon(Icons.Default.RestartAlt, contentDescription = null, tint = CelestialCyan)
            Spacer(Modifier.width(6.dp))
            Text("Reset Defaults", color = CelestialCyan)
        }
    }
}

@Composable
private fun StudioSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = StarlightSilver)
            Text(
                text = String.format("%.2f", value),
                style = MaterialTheme.typography.labelSmall,
                color = SilmarilGold,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = SilmarilGold,
                activeTrackColor = SilmarilGold,
                inactiveTrackColor = SilverBorder,
            ),
        )
    }
}

@Composable
private fun MeshExportTab(
    meshStats: MeshStats,
    textures: Map<MaterialType, MaterialTextures>,
    exportState: ExportUiState,
    onSaveZipClick: () -> Unit,
    onShareZipClick: () -> Unit,
) {
    var previewChannel by remember { mutableIntStateOf(0) } // 0=Albedo, 1=Normals, 2=Roughness/AO

    // Telemetry grid
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MidnightAbyss.copy(alpha = 0.55f))
            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        StatItem("Triangles", "${meshStats.triangleCount}")
        StatItem("Vertices", "${meshStats.vertexCount}")
        StatItem("Materials", "${meshStats.materialCount}")
        StatItem("Textures", "${meshStats.maxTextureResolution}px")
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = when (previewChannel) {
                0 -> "Albedo Maps (Wood & Sail)"
                1 -> "Normal Maps (Tangent-Space)"
                else -> "PBR Roughness / AO / Sheen"
            },
            style = MaterialTheme.typography.labelLarge,
            color = StarlightSilver,
        )
        TextButton(onClick = { previewChannel = (previewChannel + 1) % 3 }) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CelestialCyan, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                when (previewChannel) {
                    0 -> "Show Normals"
                    1 -> "Show Rough/AO"
                    else -> "Show Albedo"
                },
                color = CelestialCyan,
            )
        }
    }

    val previewMaterials = listOf(
        MaterialType.NIMBRETHIL_WOOD to "Nimbrethil Birch",
        MaterialType.ELVEN_SAIL to "Eärendil Sail",
        MaterialType.ELVEN_SAIL_PLAIN to "Silver Linen",
        MaterialType.DECK_PLANKS to "Ash Deck Planks",
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        previewMaterials.forEach { (mat, label) ->
            val pair = textures[mat]
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MidnightAbyss)
                        .border(1.dp, SilverBorder, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = when (previewChannel) {
                        0 -> pair?.albedo
                        1 -> pair?.normal
                        else -> pair?.roughAo
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                        )
                    } else {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = SilmarilGold)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MistSilver,
                    maxLines = 1,
                )
            }
        }
    }

    Text(
        text = "Export the complete Vingilot mesh (.OBJ + .MTL) with all 1024px wood, sail, and normal-map PNG textures in a single .ZIP archive for external wallpaper engines or 3D tools.",
        style = MaterialTheme.typography.bodyMedium,
        color = MistSilver,
    )

    if (exportState is ExportUiState.Success) {
        Text(
            text = exportState.message,
            style = MaterialTheme.typography.labelLarge,
            color = CelestialCyan,
        )
    } else if (exportState is ExportUiState.Error) {
        Text(
            text = exportState.message,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.error,
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Button(
            onClick = onSaveZipClick,
            enabled = exportState !is ExportUiState.Exporting,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("save_obj_zip_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = SilmarilGold,
                contentColor = MidnightAbyss,
            ),
            shape = RoundedCornerShape(14.dp),
        ) {
            if (exportState is ExportUiState.Exporting) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MidnightAbyss, strokeWidth = 2.dp)
            } else {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save .OBJ ZIP", fontWeight = FontWeight.SemiBold)
            }
        }

        OutlinedButton(
            onClick = onShareZipClick,
            enabled = exportState !is ExportUiState.Exporting,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("share_obj_zip_button"),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp), tint = StarlightSilver)
            Spacer(Modifier.width(6.dp))
            Text("Share Bundle", color = StarlightSilver)
        }
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = SilmarilGold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MistSilver)
    }
}
