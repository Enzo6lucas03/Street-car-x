package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CareerMission
import com.example.data.EnvironmentType
import com.example.data.GameCatalog
import com.example.data.GameMode
import com.example.data.MissionTier
import com.example.data.SaveData
import com.example.data.TimeOfDay
import com.example.ui.components.CoinBadge
import com.example.ui.components.GlassPanel
import com.example.ui.components.RacingButton
import com.example.ui.components.formatNumber
import com.example.ui.components.formatTime
import com.example.ui.theme.CarbonBorder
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
fun CareerSelectScreen(
    saveData: SaveData,
    onBack: () -> Unit,
    onStartMission: (CareerMission) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xDE070A12))
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("career_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = ChromeWhite)
                    }
                    Column {
                        Text("CAREER MISSIONS", fontFamily = OrbitronFamily, fontWeight = FontWeight.Black, fontSize = 20.sp, color = ChromeWhite)
                        Text(
                            "${saveData.completedMissionIds.size} OF ${GameCatalog.careerMissions.size} COMPLETED",
                            fontFamily = RajdhaniFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = TrophyGold, letterSpacing = 1.sp
                        )
                    }
                }
                CoinBadge(coins = saveData.coins)
            }

            Spacer(Modifier.height(10.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(GameCatalog.careerMissions) { mission ->
                    val completed = mission.id in saveData.completedMissionIds
                    val tierColor = when (mission.tier) {
                        MissionTier.BEGINNER -> EmeraldNitro
                        MissionTier.INTERMEDIATE -> ElectricCyan
                        MissionTier.ADVANCED -> TrophyGold
                        MissionTier.PROFESSIONAL -> RacingCrimson
                    }
                    GlassPanel(
                        borderColor = if (completed) EmeraldNitro.copy(alpha = 0.65f) else tierColor.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("career_mission_${mission.id}")
                            .clickable { onStartMission(mission) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${mission.id}. ${mission.tier.title}",
                                    fontFamily = OrbitronFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = tierColor
                                )
                                if (completed) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Cleared", tint = EmeraldNitro, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("CLEARED", fontFamily = OrbitronFamily, fontSize = 9.sp, color = EmeraldNitro)
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("+${mission.rewardCoins}", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = TrophyGold)
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(mission.title, fontFamily = OrbitronFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ChromeWhite)
                            Spacer(Modifier.height(2.dp))
                            Text(mission.description, fontFamily = RajdhaniFamily, fontSize = 12.sp, color = MutedSlate, lineHeight = 15.sp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${mission.environment.title}  •  ${mission.timeOfDay.title}  •  +${mission.rewardXp} XP",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = ElectricCyan
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ModeSetupScreen(
    mode: GameMode,
    saveData: SaveData,
    onBack: () -> Unit,
    onStart: (EnvironmentType, TimeOfDay) -> Unit,
    modifier: Modifier = Modifier
) {
    var env by remember { mutableStateOf(EnvironmentType.CITY) }
    var tod by remember { mutableStateOf(saveData.settings.preferredTimeOfDay) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xDA070A12))
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("mode_setup_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = ChromeWhite)
                    }
                    Column {
                        Text(mode.title, fontFamily = OrbitronFamily, fontWeight = FontWeight.Black, fontSize = 20.sp, color = ChromeWhite)
                        Text(mode.subtitle.uppercase(), fontFamily = RajdhaniFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = ElectricCyan, letterSpacing = 1.sp)
                    }
                }
                CoinBadge(coins = saveData.coins)
            }

            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                EnvironmentType.entries.forEach { option ->
                    val selected = env == option
                    val bestTrial = saveData.bestTimeTrialSec[option.name]
                    GlassPanel(
                        borderColor = if (selected) ElectricCyan else CarbonBorder,
                        backgroundColor = if (selected) Color(0xE013223A) else CarbonSurface,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("env_${option.name.lowercase()}")
                            .clickable { env = option }
                    ) {
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxSize().padding(14.dp)
                        ) {
                            Column {
                                Text(
                                    text = if (selected) "SELECTED" else "TRACK",
                                    fontFamily = OrbitronFamily,
                                    fontSize = 10.sp,
                                    color = if (selected) ElectricCyan else MutedSlate
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = option.title,
                                    fontFamily = OrbitronFamily,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 15.sp,
                                    color = ChromeWhite
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = option.description,
                                    fontFamily = RajdhaniFamily,
                                    fontSize = 13.sp,
                                    color = MutedSlate
                                )
                            }
                            Column {
                                Text(
                                    text = "${option.laneCount} LANES",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    color = TrophyGold
                                )
                                if (mode == GameMode.TIME_TRIAL && bestTrial != null) {
                                    Text(
                                        text = "BEST ${formatTime(bestTrial)}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        color = EmeraldNitro
                                    )
                                } else if (mode == GameMode.ENDLESS && saveData.bestEndlessDistance > 0f) {
                                    Text(
                                        text = "RECORD ${formatNumber(saveData.bestEndlessDistance.toInt())}m",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        color = EmeraldNitro
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeOfDay.entries.forEach { t ->
                        val active = tod == t
                        RacingButton(
                            label = t.title,
                            icon = if (t == TimeOfDay.DAY) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                            primary = false,
                            accentColor = if (active) TrophyGold else MutedSlate,
                            onClick = { tod = t },
                            testTag = "tod_${t.name.lowercase()}"
                        )
                    }
                }
                RacingButton(
                    label = "START ${mode.title}",
                    icon = Icons.Rounded.PlayArrow,
                    primary = true,
                    onClick = { onStart(env, tod) },
                    testTag = "mode_start_button",
                    modifier = Modifier.width(240.dp).height(52.dp)
                )
            }
        }
    }
}
