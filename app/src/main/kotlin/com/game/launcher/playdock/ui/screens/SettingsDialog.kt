package com.game.launcher.playdock.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.game.launcher.playdock.R
import com.game.launcher.playdock.data.UserGameSettings
import com.game.launcher.playdock.game.InputMode
import com.game.launcher.playdock.ui.theme.NeonCyan
import com.game.launcher.playdock.ui.theme.NeonOutline
import com.game.launcher.playdock.ui.theme.NeonSurface
import com.game.launcher.playdock.ui.theme.NeonVoid
import com.game.launcher.playdock.ui.theme.TextSecondary

@Composable
fun SettingsDialog(
    settings: UserGameSettings,
    inputMode: InputMode,
    cameraAvailable: Boolean,
    onSensitivityChange: (Float) -> Unit,
    onMirrorToggle: (Boolean) -> Unit,
    onFrontCameraToggle: (Boolean) -> Unit,
    onReducedEffectsToggle: (Boolean) -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onTouchFallbackToggle: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(NeonSurface)
                .border(1.5.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                .padding(horizontal = 22.dp, vertical = 18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.settings),
                style = MaterialTheme.typography.headlineMedium,
                color = NeonCyan
            )

            // Sensitivity slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.setting_sensitivity),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "${(settings.sensitivity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan
                    )
                }
                Slider(
                    value = settings.sensitivity,
                    onValueChange = onSensitivityChange,
                    valueRange = 0.6f..1.6f,
                    colors = SliderDefaults.colors(
                        thumbColor = NeonCyan,
                        activeTrackColor = NeonCyan,
                        inactiveTrackColor = NeonOutline
                    ),
                    modifier = Modifier.testTag("settings_sensitivity_slider")
                )
            }

            SettingsSwitchRow(
                label = stringResource(R.string.setting_sound),
                checked = settings.soundEnabled,
                onCheckedChange = onSoundToggle,
                tag = "settings_sound_switch"
            )
            SettingsSwitchRow(
                label = stringResource(R.string.setting_mirror),
                checked = settings.mirrorHorizontal,
                onCheckedChange = onMirrorToggle,
                tag = "settings_mirror_switch"
            )
            if (cameraAvailable) {
                SettingsSwitchRow(
                    label = stringResource(R.string.setting_front_camera),
                    checked = settings.useFrontCamera,
                    onCheckedChange = onFrontCameraToggle,
                    tag = "settings_front_camera_switch"
                )
                SettingsSwitchRow(
                    label = stringResource(R.string.setting_touch_fallback),
                    checked = inputMode == InputMode.TOUCH_FALLBACK,
                    onCheckedChange = onTouchFallbackToggle,
                    tag = "settings_touch_switch"
                )
            }
            SettingsSwitchRow(
                label = stringResource(R.string.setting_reduced_effects),
                checked = settings.reducedEffects,
                onCheckedChange = onReducedEffectsToggle,
                tag = "settings_reduced_effects_switch"
            )

            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonCyan,
                    contentColor = NeonVoid
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_close_button")
            ) {
                Text(
                    text = stringResource(R.string.close),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (checked) Color.White else TextSecondary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NeonVoid,
                checkedTrackColor = NeonCyan,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = NeonOutline
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}
