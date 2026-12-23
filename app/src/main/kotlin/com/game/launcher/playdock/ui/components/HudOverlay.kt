package com.game.launcher.playdock.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.launcher.playdock.R
import com.game.launcher.playdock.game.GameHudState
import com.game.launcher.playdock.game.GameMode
import com.game.launcher.playdock.game.InputMode
import com.game.launcher.playdock.game.TrackingQuality
import com.game.launcher.playdock.ui.theme.NeonCyan
import com.game.launcher.playdock.ui.theme.NeonDanger
import com.game.launcher.playdock.ui.theme.NeonFrost
import com.game.launcher.playdock.ui.theme.NeonGold
import com.game.launcher.playdock.ui.theme.NeonLime
import com.game.launcher.playdock.ui.theme.NeonMagenta
import com.game.launcher.playdock.ui.theme.NeonSurface
import com.game.launcher.playdock.ui.theme.OrbitronFontFamily
import kotlin.math.ceil

@Composable
fun HudOverlay(
    hud: GameHudState,
    onPauseClick: () -> Unit,
    onToggleSound: () -> Unit,
    onSwitchCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left cluster: Score + Combo + Best
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(NeonSurface.copy(alpha = 0.72f))
                        .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = hud.score.toString(),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = OrbitronFontFamily,
                            fontSize = 30.sp
                        ),
                        color = Color.White,
                        modifier = Modifier.testTag("hud_score_text")
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.score_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                        Text(
                            text = "${stringResource(R.string.best_label)}: ${hud.bestScore}",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = hud.comboCount >= 2,
                    enter = fadeIn() + scaleIn(initialScale = 0.7f),
                    exit = fadeOut() + scaleOut(targetScale = 0.8f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(NeonGold.copy(alpha = 0.22f))
                            .border(1.dp, NeonGold, RoundedCornerShape(99.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = NeonGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${stringResource(R.string.combo_label)} ×${hud.comboCount}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = NeonGold
                        )
                    }
                }
            }

            // Center cluster: Lives or Timer + Power-up pills
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (hud.mode) {
                    GameMode.CLASSIC -> {
                        val livesCd = stringResource(R.string.cd_lives)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(NeonSurface.copy(alpha = 0.7f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .semantics { contentDescription = "$livesCd: ${hud.lives}" }
                        ) {
                            repeat(hud.maxLives) { idx ->
                                val alive = idx < hud.lives
                                Icon(
                                    imageVector = if (alive) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (alive) NeonDanger else Color.White.copy(alpha = 0.28f),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    GameMode.TIME_ATTACK -> {
                        val secs = ceil(hud.timeRemainingSeconds).toInt().coerceAtLeast(0)
                        val isLow = secs <= 10
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    if (isLow) NeonDanger.copy(alpha = 0.35f) else NeonSurface.copy(alpha = 0.75f)
                                )
                                .border(
                                    1.dp,
                                    if (isLow) NeonDanger else NeonMagenta.copy(alpha = 0.6f),
                                    RoundedCornerShape(99.dp)
                                )
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = String.format("%02d:%02d", secs / 60, secs % 60),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = OrbitronFontFamily,
                                    fontSize = 22.sp
                                ),
                                color = if (isLow) Color(0xFFFFB4B4) else Color.White,
                                modifier = Modifier.testTag("hud_timer_text")
                            )
                        }
                    }

                    GameMode.ZEN -> {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(NeonLime.copy(alpha = 0.16f))
                                .border(1.dp, NeonLime.copy(alpha = 0.6f), RoundedCornerShape(99.dp))
                                .padding(horizontal = 14.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.mode_zen),
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonLime
                            )
                        }
                    }
                }

                // Active power-ups
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnimatedVisibility(visible = hud.freezeTimerSeconds > 0f) {
                        StatusChip(
                            icon = Icons.Rounded.AcUnit,
                            label = "${stringResource(R.string.freeze_active)} ${ceil(hud.freezeTimerSeconds).toInt()}s",
                            accent = NeonFrost
                        )
                    }
                    AnimatedVisibility(visible = hud.frenzyTimerSeconds > 0f) {
                        StatusChip(
                            icon = Icons.Rounded.Bolt,
                            label = "${stringResource(R.string.frenzy_active)} ${ceil(hud.frenzyTimerSeconds).toInt()}s",
                            accent = NeonGold
                        )
                    }
                }
            }

            // Right cluster: Control icons + Tracking status badge
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (hud.inputMode == InputMode.CAMERA && hud.cameraAvailable) {
                        IconButton(
                            onClick = onSwitchCamera,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(NeonSurface.copy(alpha = 0.72f))
                                .testTag("hud_switch_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cameraswitch,
                                contentDescription = stringResource(R.string.cd_camera_switch),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NeonSurface.copy(alpha = 0.72f))
                            .testTag("hud_sound_button")
                    ) {
                        Icon(
                            imageVector = if (hud.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = stringResource(R.string.cd_sound_toggle),
                            tint = if (hud.soundEnabled) NeonCyan else Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = onPauseClick,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NeonSurface.copy(alpha = 0.72f))
                            .testTag("hud_pause_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = stringResource(R.string.cd_pause_button),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                TrackingStatusBadge(quality = hud.trackingQuality)
            }
        }
    }
}

@Composable
fun TrackingStatusBadge(
    quality: TrackingQuality,
    modifier: Modifier = Modifier
) {
    val accent = when (quality) {
        TrackingQuality.BOTH_HANDS -> NeonLime
        TrackingQuality.ONE_HAND -> NeonCyan
        TrackingQuality.TOUCH_FALLBACK -> NeonGold
        TrackingQuality.TOO_CLOSE, TrackingQuality.TOO_DARK -> NeonGold
        TrackingQuality.NO_PERSON, TrackingQuality.CAMERA_ERROR -> NeonDanger
    }
    val icon = when (quality) {
        TrackingQuality.BOTH_HANDS, TrackingQuality.ONE_HAND -> Icons.Rounded.PanTool
        TrackingQuality.TOUCH_FALLBACK -> Icons.Rounded.TouchApp
        else -> Icons.Rounded.Warning
    }
    StatusChip(
        icon = icon,
        label = stringResource(quality.labelRes),
        accent = accent,
        modifier = modifier
    )
}

@Composable
private fun StatusChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(NeonSurface.copy(alpha = 0.80f))
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(99.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
            color = Color.White,
            maxLines = 1
        )
    }
    Spacer(modifier = Modifier.height(0.dp))
}
