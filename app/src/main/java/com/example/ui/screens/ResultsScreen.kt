package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RaceResult
import com.example.ui.components.GlassPanel
import com.example.ui.components.RacingButton
import com.example.ui.components.formatNumber
import com.example.ui.components.formatTime
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ChromeWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNitro
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TrophyGold

@Composable
fun ResultsScreen(
    result: RaceResult,
    onRetry: () -> Unit,
    onContinue: () -> Unit,
    onGarage: () -> Unit,
    onMainMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (result.success) EmeraldNitro else RacingCrimson
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xD2070A12))
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp)
    ) {
        GlassPanel(
            borderColor = accent.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth(0.86f)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(20.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = if (result.success) "RACE COMPLETE" else "RUN ENDED",
                            fontFamily = OrbitronFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 24.sp,
                            color = accent,
                            letterSpacing = 1.6.sp
                        )
                        Text(
                            text = result.summaryMessage.ifBlank { "${result.title}  •  ${result.environment.title}" },
                            fontFamily = RajdhaniFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MutedSlate
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (result.isNewBest) {
                            BadgePill("NEW RECORD", TrophyGold)
                        }
                        if (result.leveledUpTo != null) {
                            BadgePill("LEVEL ${result.leveledUpTo}!", ElectricCyan)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ResultStatBox("SCORE", formatNumber(result.score), ChromeWhite, Modifier.weight(1f))
                    ResultStatBox("DISTANCE", "${formatNumber(result.distanceMeters.toInt())} m", ElectricCyan, Modifier.weight(1f))
                    ResultStatBox("TIME", formatTime(result.elapsedSeconds), ChromeWhite, Modifier.weight(1f))
                    ResultStatBox("TOP SPEED", "${result.maxSpeedKmh.toInt()} km/h", RacingCrimson, Modifier.weight(1f))
                }

                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ResultStatBox("OVERTAKES", "${result.overtakes}", EmeraldNitro, Modifier.weight(1f))
                    ResultStatBox("COINS EARNED", "+${formatNumber(result.totalCoinsEarned)}", TrophyGold, Modifier.weight(1.3f))
                    ResultStatBox("XP EARNED", "+${formatNumber(result.xpEarned)}", ElectricCyan, Modifier.weight(1f))
                }

                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    RacingButton("RETRY", onRetry, icon = Icons.Rounded.Refresh, accentColor = ElectricCyan, testTag = "results_retry", modifier = Modifier.weight(1f))
                    RacingButton("CONTINUE", onContinue, icon = Icons.Rounded.PlayArrow, primary = true, testTag = "results_continue", modifier = Modifier.weight(1.1f))
                    RacingButton("GARAGE", onGarage, icon = Icons.Rounded.DirectionsCar, accentColor = TrophyGold, testTag = "results_garage", modifier = Modifier.weight(1f))
                    RacingButton("MENU", onMainMenu, icon = Icons.Rounded.Home, accentColor = MutedSlate, testTag = "results_menu", modifier = Modifier.weight(0.9f))
                }
            }
        }
    }
}

@Composable
private fun ResultStatBox(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CarbonSurface)
            .padding(vertical = 10.dp, horizontal = 8.dp)
    ) {
        Text(label, fontFamily = RajdhaniFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = MutedSlate, letterSpacing = 0.8.sp)
        Spacer(Modifier.height(2.dp))
        Text(value, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = valueColor)
    }
}

@Composable
private fun BadgePill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(color.copy(alpha = 0.18f))
            .border(1.dp, color, RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text, fontFamily = OrbitronFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = color)
    }
}
