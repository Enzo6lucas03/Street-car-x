package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameCatalog
import com.example.data.GameMode
import com.example.data.SaveData
import com.example.ui.components.CoinBadge
import com.example.ui.components.LevelBadge
import com.example.ui.components.RacingButton
import com.example.ui.theme.ChromeWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TrophyGold

@Composable
fun MainMenuScreen(
    saveData: SaveData,
    dailyRewardAvailable: Boolean,
    dailyRewardAmount: Int,
    onQuickPlay: () -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onOpenGarage: () -> Unit,
    onOpenSettings: () -> Unit,
    onClaimDailyReward: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedCar = GameCatalog.carById(saveData.selectedCarId)
    val xpNeeded = GameCatalog.xpRequiredForLevel(saveData.level).coerceAtLeast(1)
    val xpRatio = saveData.xp.toFloat() / xpNeeded

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    0.0f to Color(0x9E070A12),
                    0.42f to Color(0x40070A12),
                    1.0f to Color(0xC2070A12)
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // TOP BAR: Logo on left, Profile / Level / Coins / Daily Reward on right
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "STREET RACING",
                        fontFamily = OrbitronFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 24.sp,
                        letterSpacing = 2.sp,
                        color = ChromeWhite
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(RacingCrimson)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "X",
                            fontFamily = OrbitronFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 22.sp,
                            color = ChromeWhite
                        )
                    }
                }
                Text(
                    text = "${selectedCar.name.uppercase()}  •  ${selectedCar.category.uppercase()}",
                    fontFamily = RajdhaniFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.6.sp,
                    color = ElectricCyan
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedVisibility(visible = dailyRewardAvailable, enter = fadeIn()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(TrophyGold.copy(alpha = 0.22f))
                            .border(1.dp, TrophyGold, RoundedCornerShape(24.dp))
                            .testTag("daily_reward_button")
                            .clickable(onClick = onClaimDailyReward)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = "Claim daily reward",
                            tint = TrophyGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "+$dailyRewardAmount",
                            fontFamily = OrbitronFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = TrophyGold
                        )
                    }
                }
                LevelBadge(level = saveData.level, xpRatio = xpRatio)
                CoinBadge(coins = saveData.coins)
            }
        }

        // BOTTOM-LEFT: Active car & quick profile readout over live 3D car showcase
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x9E0B101D))
                .border(1.dp, Color(0x55283552), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column {
                Text("CAREER", fontFamily = RajdhaniFamily, fontSize = 10.sp, color = MutedSlate, letterSpacing = 1.sp)
                Text(
                    "${saveData.completedMissionIds.size}/${GameCatalog.careerMissions.size}",
                    fontFamily = OrbitronFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ChromeWhite
                )
            }
            Box(Modifier.width(1.dp).height(26.dp).background(Color(0xFF283552)))
            Column {
                Text("GARAGE", fontFamily = RajdhaniFamily, fontSize = 10.sp, color = MutedSlate, letterSpacing = 1.sp)
                Text(
                    "${saveData.ownedCarIds.size}/${GameCatalog.cars.size}",
                    fontFamily = OrbitronFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ElectricCyan
                )
            }
            Box(Modifier.width(1.dp).height(26.dp).background(Color(0xFF283552)))
            Column {
                Text("BEST RUN", fontFamily = RajdhaniFamily, fontSize = 10.sp, color = MutedSlate, letterSpacing = 1.sp)
                Text(
                    "${saveData.bestEndlessDistance.toInt()}m",
                    fontFamily = OrbitronFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TrophyGold
                )
            }
        }

        // RIGHT RAIL: Complete Functional Menu Buttons
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(248.dp)
                .fillMaxHeight()
                .padding(top = 42.dp, bottom = 6.dp)
        ) {
            RacingButton(
                label = "PLAY NOW",
                icon = Icons.Rounded.PlayArrow,
                primary = true,
                onClick = onQuickPlay,
                testTag = "menu_play_button",
                modifier = Modifier.fillMaxWidth().height(50.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RacingButton(
                    label = "CAREER",
                    icon = Icons.Rounded.EmojiEvents,
                    accentColor = TrophyGold,
                    onClick = { onSelectMode(GameMode.CAREER) },
                    testTag = "menu_career_button",
                    modifier = Modifier.weight(1f)
                )
                RacingButton(
                    label = "FREE",
                    icon = Icons.Rounded.Explore,
                    accentColor = ElectricCyan,
                    onClick = { onSelectMode(GameMode.FREE_DRIVE) },
                    testTag = "menu_free_drive_button",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RacingButton(
                    label = "TRIAL",
                    icon = Icons.Rounded.Timer,
                    accentColor = ElectricCyan,
                    onClick = { onSelectMode(GameMode.TIME_TRIAL) },
                    testTag = "menu_time_trial_button",
                    modifier = Modifier.weight(1f)
                )
                RacingButton(
                    label = "ENDLESS",
                    icon = Icons.Rounded.AllInclusive,
                    accentColor = RacingCrimson,
                    onClick = { onSelectMode(GameMode.ENDLESS) },
                    testTag = "menu_endless_button",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RacingButton(
                    label = "GARAGE",
                    icon = Icons.Rounded.DirectionsCar,
                    accentColor = ChromeWhite,
                    onClick = onOpenGarage,
                    testTag = "menu_garage_button",
                    modifier = Modifier.weight(1.35f)
                )
                RacingButton(
                    label = "SETUP",
                    icon = Icons.Rounded.Settings,
                    accentColor = MutedSlate,
                    onClick = onOpenSettings,
                    testTag = "menu_settings_button",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
