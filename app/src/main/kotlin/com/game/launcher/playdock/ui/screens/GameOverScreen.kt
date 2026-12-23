package com.game.launcher.playdock.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.launcher.playdock.R
import com.game.launcher.playdock.game.GameHudState
import com.game.launcher.playdock.ui.theme.NeonCyan
import com.game.launcher.playdock.ui.theme.NeonGold
import com.game.launcher.playdock.ui.theme.NeonLime
import com.game.launcher.playdock.ui.theme.NeonMagenta
import com.game.launcher.playdock.ui.theme.NeonSurface
import com.game.launcher.playdock.ui.theme.NeonVoid
import com.game.launcher.playdock.ui.theme.OrbitronFontFamily
import com.game.launcher.playdock.ui.theme.TextSecondary

@Composable
fun GameOverScreen(
    hud: GameHudState,
    onPlayAgain: () -> Unit,
    onReturnMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onReturnMenu() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NeonVoid.copy(alpha = 0.78f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(NeonSurface.copy(alpha = 0.96f))
                .border(
                    width = 2.dp,
                    color = if (hud.isNewRecord) NeonGold else NeonCyan.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(26.dp)
                )
                .padding(horizontal = 28.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (hud.isNewRecord) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(NeonGold.copy(alpha = 0.22f))
                        .border(1.dp, NeonGold, RoundedCornerShape(99.dp))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = NeonGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.new_record),
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonGold
                    )
                }
            }

            Text(
                text = stringResource(R.string.game_over),
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White
            )

            Text(
                text = hud.score.toString(),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = OrbitronFontFamily,
                    fontSize = 52.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = hud.bladeStyle.primaryColor,
                modifier = Modifier.testTag("gameover_score_text")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(NeonVoid.copy(alpha = 0.55f))
                    .padding(vertical = 12.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ResultStat(stringResource(R.string.best_label), hud.bestScore.toString(), NeonGold)
                ResultStat(stringResource(R.string.max_combo_label), "×${hud.maxCombo}", NeonMagenta)
                ResultStat(stringResource(R.string.sliced_label), hud.slicedFruits.toString(), NeonCyan)
                ResultStat(stringResource(R.string.accuracy_label), "${hud.accuracyPercent}%", NeonLime)
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onPlayAgain,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = hud.bladeStyle.primaryColor,
                        contentColor = NeonVoid
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(52.dp)
                        .testTag("gameover_play_again_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.play_again),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                OutlinedButton(
                    onClick = onReturnMenu,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("gameover_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.return_menu),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultStat(
    label: String,
    value: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold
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
