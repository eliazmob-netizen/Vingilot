package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.TabletMac
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.AstralNavy
import com.example.ui.theme.DeepGlassSurface
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.MistSilver
import com.example.ui.theme.SilmarilGold
import com.example.ui.theme.SilverBorder
import com.example.ui.theme.StarlightSilver
import kotlin.math.roundToInt

@Composable
fun EarendilConceptDialog(
    is3dHeroActive: Boolean,
    isTabletPortraitMode: Boolean,
    onToggleTabletPortraitMode: () -> Unit,
    onSwitchTo3dModel: () -> Unit,
    onDismiss: () -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var stageSize by remember { mutableStateOf(IntSize.Zero) }

    val baseDensity = LocalDensity.current
    val activeDensity = if (isTabletPortraitMode) {
        Density(baseDensity.density * 0.66f, baseDensity.fontScale * 0.90f)
    } else {
        baseDensity
    }

    fun clampOffsets(rawX: Float, rawY: Float, nextScale: Float) {
        if (nextScale <= 1.01f) {
            offsetX = 0f
            offsetY = 0f
        } else {
            val maxX = ((nextScale - 1f) * stageSize.width * 0.55f).coerceAtLeast(180f)
            val maxY = ((nextScale - 1f) * stageSize.height * 0.55f).coerceAtLeast(220f)
            offsetX = rawX.coerceIn(-maxX, maxX)
            offsetY = rawY.coerceIn(-maxY, maxY)
        }
    }

    fun applyZoom(newScale: Float) {
        val clamped = newScale.coerceIn(1f, 4.5f)
        scale = clamped
        clampOffsets(offsetX, offsetY, clamped)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MidnightAbyss.copy(alpha = 0.96f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(if (isTabletPortraitMode) 8.dp else 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            val frameModifier = if (isTabletPortraitMode) {
                val aspect = maxWidth / maxHeight.coerceAtLeast(1.dp)
                val targetAspect = 10f / 16f
                if (aspect > targetAspect) {
                    Modifier.fillMaxHeight().aspectRatio(targetAspect)
                } else {
                    Modifier.fillMaxWidth().aspectRatio(targetAspect)
                }
            } else {
                Modifier.widthIn(max = 680.dp).fillMaxWidth()
            }

            CompositionLocalProvider(LocalDensity provides activeDensity) {
                Column(
                    modifier = frameModifier
                        .clip(RoundedCornerShape(if (isTabletPortraitMode) 22.dp else 24.dp))
                        .background(AstralNavy)
                        .border(
                            width = if (isTabletPortraitMode) 2.dp else 1.dp,
                            color = if (isTabletPortraitMode) SilmarilGold.copy(alpha = 0.55f) else SilverBorder,
                            shape = RoundedCornerShape(if (isTabletPortraitMode) 22.dp else 24.dp),
                        )
                        .padding(if (isTabletPortraitMode) 14.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTabletPortraitMode) "ЭАРЕНДИЛЬ • 13–14″ ПОРТРЕТ" else "ЭАРЕНДИЛЬ МОРЕХОД",
                                style = MaterialTheme.typography.titleLarge,
                                color = SilmarilGold,
                            )
                            Text(
                                text = "Концепт-арт • Перетаскивание и зум до 450%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MistSilver,
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterChip(
                                selected = isTabletPortraitMode,
                                onClick = onToggleTabletPortraitMode,
                                label = { Text(if (isTabletPortraitMode) "13–14″ Вкл" else "13–14″") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isTabletPortraitMode) Icons.Default.FullscreenExit else Icons.Default.TabletMac,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("toggle_tablet_stage_button"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SilmarilGold.copy(alpha = 0.22f),
                                    selectedLabelColor = SilmarilGold,
                                    selectedLeadingIconColor = SilmarilGold,
                                    labelColor = StarlightSilver,
                                    iconColor = StarlightSilver,
                                ),
                            )

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(DeepGlassSurface)
                                    .border(1.dp, SilverBorder, CircleShape)
                                    .testTag("close_earendil_concept_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Закрыть эскиз",
                                    tint = StarlightSilver,
                                )
                            }
                        }
                    }

                    val viewportModifier = if (isTabletPortraitMode) {
                        Modifier.fillMaxWidth().weight(1f)
                    } else {
                        Modifier.fillMaxWidth().weight(1f, fill = false).height(440.dp)
                    }

                    Box(
                        modifier = viewportModifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(MidnightAbyss)
                            .border(1.dp, SilmarilGold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                            .onSizeChanged { stageSize = it }
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val nextScale = (scale * zoom).coerceIn(1f, 4.5f)
                                    scale = nextScale
                                    clampOffsets(offsetX + pan.x, offsetY + pan.y, nextScale)
                                }
                            }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (scale > 1.25f) applyZoom(1f) else applyZoom(2.5f)
                                    },
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.earendil_character_concept_1795722248381),
                            contentDescription = "Earendil the Mariner concept illustration",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offsetX,
                                    translationY = offsetY,
                                ),
                        )

                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(DeepGlassSurface.copy(alpha = 0.90f))
                                .border(1.dp, SilverBorder, RoundedCornerShape(24.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { applyZoom(scale / 1.35f) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("concept_zoom_out_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Уменьшить",
                                    tint = StarlightSilver,
                                )
                            }

                            OutlinedButton(
                                onClick = { applyZoom(1f) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("concept_zoom_reset_button"),
                                shape = RoundedCornerShape(16.dp),
                            ) {
                                Text(
                                    text = "${(scale * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SilmarilGold,
                                )
                            }

                            IconButton(
                                onClick = { applyZoom(scale * 1.35f) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("concept_zoom_in_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Увеличить детали",
                                    tint = SilmarilGold,
                                )
                            }

                            IconButton(
                                onClick = onToggleTabletPortraitMode,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("concept_fullscreen_button"),
                            ) {
                                Icon(
                                    imageVector = if (isTabletPortraitMode) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    contentDescription = "Режим планшета 13–14″",
                                    tint = StarlightSilver,
                                )
                            }
                        }
                    }

                    if (!isTabletPortraitMode) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Text(
                                text = "Сильмарилл в серебряном венце, золотые волосы ваньяр, мифриловая кольчуга, синее сюрко со звездой Эарендиля, изумруд на плаще, ножны из халцедона, лук из драконьего рога, щит и лебединый шлем.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MistSilver,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onSwitchTo3dModel,
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp)
                                .testTag("switch_to_3d_earendil_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SilmarilGold,
                                contentColor = MidnightAbyss,
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.ViewInAr,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (is3dHeroActive) "Вернуться к 3D-модели" else "Переключить на 3D-модель",
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(0.75f)
                                .height(48.dp)
                                .testTag("dismiss_earendil_concept_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("Закрыть", color = StarlightSilver)
                        }
                    }
                }
            }
        }
    }
}
