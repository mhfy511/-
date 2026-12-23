package com.game.launcher.playdock.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.launcher.playdock.R
import com.game.launcher.playdock.data.UserGameSettings
import com.game.launcher.playdock.game.BladeStyle
import com.game.launcher.playdock.game.GameMode
import com.game.launcher.playdock.game.InputMode
import com.game.launcher.playdock.game.TrackingQuality
import com.game.launcher.playdock.ui.components.TrackingStatusBadge
import com.game.launcher.playdock.ui.theme.NeonCyan
import com.game.launcher.playdock.ui.theme.NeonGold
import com.game.launcher.playdock.ui.theme.NeonMagenta
import com.game.launcher.playdock.ui.theme.NeonOutline
import com.game.launcher.playdock.ui.theme.NeonSurface
import com.game.launcher.playdock.ui.theme.NeonVoid
import com.game.launcher.playdock.ui.theme.OrbitronFontFamily
import com.game.launcher.playdock.ui.theme.TextSecondary

@Composable
fun MenuScreen(
    settings: UserGameSettings,
    trackingQuality: TrackingQuality,
    inputMode: InputMode,
    cameraAvailable: Boolean,
    hasCameraPermission: Boolean,
    permissionPermanentlyDenied: Boolean,
    showCameraBackdrop: Boolean,
    onSelectMode: (GameMode) -> Unit,
    onSelectBlade: (BladeStyle) -> Unit,
    onStartGame: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onToggleInputMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Fallback neon dojo art when live camera preview is inactive
        if (!showCameraBackdrop) {
            Image(
                painter = painterResource(id = R.drawable.img_tv_banner_1798035394932),
                contentDescription = stringResource(R.string.cd_menu_backdrop),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // High-contrast dark radial scrim so Arabic UI & neon accents shine clearly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            NeonVoid.copy(alpha = if (showCameraBackdrop) 0.78f else 0.86f),
                            NeonVoid.copy(alpha = if (showCameraBackdrop) 0.56f else 0.62f),
                            NeonVoid.copy(alpha = if (showCameraBackdrop) 0.74f else 0.82f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Title + status + settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.game_title),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.game_title_en),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = OrbitronFontFamily,
                            letterSpacing = 3.sp
                        ),
                        color = NeonCyan
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TrackingStatusBadge(quality = trackingQuality)

                    // Input mode quick toggle
                    if (cameraAvailable) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(NeonSurface.copy(alpha = 0.82f))
                                .border(
                                    1.dp,
                                    if (inputMode == InputMode.CAMERA) NeonCyan else NeonGold,
                                    RoundedCornerShape(99.dp)
                                )
                                .clickable { onToggleInputMode() }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .height(32.dp)
                                .testTag("menu_toggle_input_button")
                        ) {
                            Icon(
                                imageVector = if (inputMode == InputMode.CAMERA) Icons.Rounded.CameraAlt else Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = if (inputMode == InputMode.CAMERA) NeonCyan else NeonGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (inputMode == InputMode.CAMERA) R.string.use_touch_mode else R.string.switch_to_camera
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NeonSurface.copy(alpha = 0.82f))
                            .border(1.dp, NeonOutline, CircleShape)
                            .testTag("menu_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings_button),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Center adaptive two-column landscape layout
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Modes + Blades column
                Column(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.choose_mode),
                        style = MaterialTheme.typography.titleMedium,
                        color = NeonCyan
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GameMode.entries.forEach { mode ->
                            ModeCard(
                                mode = mode,
                                selected = settings.selectedMode == mode,
                                bestScore = settings.bestScoreFor(mode),
                                onClick = { onSelectMode(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.choose_blade),
                        style = MaterialTheme.typography.titleMedium,
                        color = NeonMagenta
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BladeStyle.entries.forEach { blade ->
                            BladeChip(
                                style = blade,
                                selected = settings.selectedBlade == blade,
                                onClick = { onSelectBlade(blade) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Right action panel: Permission banner (if needed) + Best Stats + Start CTA
                Column(
                    modifier = Modifier.weight(0.85f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!hasCameraPermission && inputMode == InputMode.CAMERA) {
                        CameraPermissionBanner(
                            cameraAvailable = cameraAvailable,
                            permissionPermanentlyDenied = permissionPermanentlyDenied,
                            onRequestPermission = onRequestCameraPermission,
                            onOpenSettings = onOpenAppSettings,
                            onUseTouchFallback = onToggleInputMode
                        )
                    } else {
                        // Record summary pill
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(NeonSurface.copy(alpha = 0.80f))
                                .border(1.dp, NeonGold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MiniStat(
                                label = stringResource(R.string.best_label),
                                value = settings.bestScoreFor(settings.selectedMode).toString(),
                                color = NeonGold
                            )
                            MiniStat(
                                label = stringResource(R.string.max_combo_label),
                                value = "×${settings.bestCombo}",
                                color = NeonCyan
                            )
                        }
                    }

                    Button(
                        onClick = onStartGame,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = settings.selectedBlade.primaryColor,
                            contentColor = NeonVoid
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .testTag("start_game_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.start_game),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }

                    Text(
                        text = stringResource(
                            if (inputMode == InputMode.TOUCH_FALLBACK) R.string.touch_hint else R.string.app_subtitle
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeCard(
    mode: GameMode,
    selected: Boolean,
    bestScore: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (mode) {
        GameMode.CLASSIC -> NeonCyan
        GameMode.TIME_ATTACK -> NeonMagenta
        GameMode.ZEN -> Color(0xFF39FF14)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) accent.copy(alpha = 0.20f) else NeonSurface.copy(alpha = 0.78f)
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else NeonOutline,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag("mode_card_${mode.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = stringResource(mode.titleRes),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = if (selected) Color.White else TextSecondary,
            maxLines = 1
        )
        Text(
            text = stringResource(mode.descRes),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
            color = TextSecondary,
            maxLines = 2
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = NeonGold,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = bestScore.toString(),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = OrbitronFontFamily),
                color = NeonGold
            )
        }
    }
}

@Composable
private fun BladeChip(
    style: BladeStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) style.primaryColor.copy(alpha = 0.22f) else NeonSurface.copy(alpha = 0.75f)
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) style.primaryColor else NeonOutline,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp)
            .testTag("blade_chip_${style.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(style.primaryColor, style.secondaryColor))
                )
        )
        Text(
            text = stringResource(style.titleRes),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
            color = if (selected) Color.White else TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniStat(
    label: String,
    value: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.ExtraBold
            ),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
    }
}
