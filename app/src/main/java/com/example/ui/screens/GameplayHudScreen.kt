package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameMode
import com.example.engine.ControlInput
import com.example.engine.HudSnapshot
import com.example.ui.components.DrivingControlsOverlay
import com.example.ui.components.formatNumber
import com.example.ui.components.formatTime
import com.example.ui.theme.ChromeWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNitro
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.WarningAmber

@Composable
fun GameplayHudScreen(
    hud: HudSnapshot,
    mode: GameMode,
    controls: ControlInput,
    onPause: () -> Unit,
    onCycleCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Subtle high-speed edge motion streaks at > 68% max speed
        if (hud.maxSpeedNorm > 0.68f) {
            val intensity = ((hud.maxSpeedNorm - 0.68f) / 0.32f).coerceIn(0f, 1f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val streakColor = Color.White.copy(alpha = intensity * 0.16f)
                for (i in 0 until 8) {
                    val y = h * (0.12f + i * 0.11f)
                    val len = 36f + intensity * 64f + (i % 3) * 18f
                    drawLine(streakColor, Offset(0f, y), Offset(len, y + 6f), strokeWidth = 2f)
                    drawLine(streakColor, Offset(w, y), Offset(w - len, y + 6f), strokeWidth = 2f)
                }
            }
        }

        // Non-obstructing top telemetry bar
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // TOP-LEFT: Pause, Camera switch, Coins & Score
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                IconButton(
                    onClick = onPause,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xAD0D1321))
                        .border(1.dp, Color(0x66283552), RoundedCornerShape(12.dp))
                        .testTag("hud_pause_button")
                ) {
                    Icon(Icons.Rounded.Pause, contentDescription = stringResource(R.string.cd_pause), tint = ChromeWhite)
                }
                IconButton(
                    onClick = onCycleCamera,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xAD0D1321))
                        .border(1.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .testTag("hud_camera_button")
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = stringResource(R.string.cd_camera), tint = ElectricCyan)
                }

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xAD0D1321))
                        .border(1.dp, Color(0x55283552), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${hud.coinsCollected}", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TrophyGold)
                        Spacer(Modifier.width(10.dp))
                        Text("${formatNumber(hud.score)} PTS", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = ChromeWhite)
                    }
                    Text(
                        text = "${hud.distanceMeters.toInt()} m  •  ${hud.cameraMode.shortLabel}",
                        fontFamily = RajdhaniFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = MutedSlate
                    )
                }
            }

            // TOP-CENTER: Timer / Objective chip
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xAD0D1321))
                    .border(1.dp, Color(0x55283552), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                if (hud.timeRemainingSec != null) {
                    Text(
                        text = formatTime(hud.timeRemainingSec),
                        fontFamily = OrbitronFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = if (hud.timeRemainingSec < 8f) RacingCrimson else ChromeWhite
                    )
                } else {
                    Text(
                        text = formatTime(hud.elapsedSec),
                        fontFamily = OrbitronFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = ChromeWhite
                    )
                }
                Text(
                    text = "${hud.objectiveLabel}: ${hud.objectiveProgress}",
                    fontFamily = RajdhaniFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = ElectricCyan,
                    letterSpacing = 0.8.sp
                )
                if (mode == GameMode.ENDLESS) {
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(110.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF232C40))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(hud.integrity.coerceIn(0f, 1f))
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    when {
                                        hud.integrity > 0.5f -> EmeraldNitro
                                        hud.integrity > 0.25f -> WarningAmber
                                        else -> RacingCrimson
                                    }
                                )
                        )
                    }
                }
            }

            // TOP-RIGHT: Compact Digital Speedometer + RPM arc + Gear
            SpeedometerCluster(
                speedKmh = hud.speedKmh,
                gear = hud.gear,
                rpmNorm = hud.rpmNorm,
                isDrifting = hud.isDrifting,
                modifier = Modifier.align(Alignment.TopEnd)
            )

            // CENTER EVENT BANNER (Overtake, Checkpoint, Collision)
            AnimatedVisibility(
                visible = hud.eventBanner.isNotEmpty(),
                enter = fadeIn() + scaleIn(initialScale = 0.85f),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 64.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xD40E1629))
                        .border(1.2.dp, TrophyGold.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = hud.eventBanner,
                        fontFamily = OrbitronFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        letterSpacing = 1.sp,
                        color = if (hud.eventBanner.contains("COLLISION")) RacingCrimson else TrophyGold
                    )
                }
            }

            // PRE-RACE COUNTDOWN (3 - 2 - 1 - GO!)
            if (hud.countdownValue > 0 || hud.showGoFlash) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        text = if (hud.showGoFlash) "GO!" else "${hud.countdownValue}",
                        fontFamily = OrbitronFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 72.sp,
                        color = if (hud.showGoFlash) EmeraldNitro else ChromeWhite
                    )
                }
            }
        }

        // Bottom Multi-Touch Landscape Controls
        DrivingControlsOverlay(controls = controls)
    }
}

@Composable
private fun SpeedometerCluster(
    speedKmh: Int,
    gear: Int,
    rpmNorm: Float,
    isDrifting: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(110.dp, 68.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xB80A101E))
            .border(1.dp, if (isDrifting) WarningAmber else Color(0x66283552), RoundedCornerShape(14.dp))
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val arcSize = Size(size.width - 8f, size.height * 1.45f)
            val topLeft = Offset(4f, 6f)
            drawArc(
                color = Color(0xFF1F2B44),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
            val rpmColor = when {
                rpmNorm > 0.85f -> RacingCrimson
                rpmNorm > 0.65f -> WarningAmber
                else -> ElectricCyan
            }
            drawArc(
                color = rpmColor,
                startAngle = 180f,
                sweepAngle = 180f * rpmNorm.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 10.dp)) {
            Text(
                text = "$speedKmh",
                fontFamily = OrbitronFamily,
                fontWeight = FontWeight.Black,
                fontSize = 22.sp,
                color = ChromeWhite,
                lineHeight = 22.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("KM/H", fontFamily = RajdhaniFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp, color = MutedSlate)
                Text(
                    text = if (isDrifting) "DRIFT" else "G$gear",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = if (isDrifting) WarningAmber else ElectricCyan
                )
            }
        }
    }
}
