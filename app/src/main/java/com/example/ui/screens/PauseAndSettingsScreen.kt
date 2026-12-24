package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.CameraMode
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.TimeOfDay
import com.example.ui.components.GlassPanel
import com.example.ui.components.RacingButton
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ChromeWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.RajdhaniFamily

@Composable
fun PauseOverlayScreen(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onSettings: () -> Unit,
    onMainMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xB8070A12))
            .safeDrawingPadding()
    ) {
        GlassPanel(
            borderColor = ElectricCyan.copy(alpha = 0.55f),
            modifier = Modifier.width(340.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(22.dp)
            ) {
                Text("PAUSED", fontFamily = OrbitronFamily, fontWeight = FontWeight.Black, fontSize = 24.sp, color = ChromeWhite, letterSpacing = 2.sp)
                Spacer(Modifier.height(2.dp))
                RacingButton("RESUME RACE", onResume, icon = Icons.Rounded.PlayArrow, primary = true, testTag = "pause_resume_button", modifier = Modifier.fillMaxWidth())
                RacingButton("RESTART", onRestart, icon = Icons.Rounded.Refresh, accentColor = ElectricCyan, testTag = "pause_restart_button", modifier = Modifier.fillMaxWidth())
                RacingButton("SETTINGS", onSettings, icon = Icons.Rounded.Settings, accentColor = ChromeWhite, testTag = "pause_settings_button", modifier = Modifier.fillMaxWidth())
                RacingButton("MAIN MENU", onMainMenu, icon = Icons.Rounded.Home, accentColor = MutedSlate, testTag = "pause_menu_button", modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onBack: () -> Unit,
    onUpdateSettings: (GameSettings) -> Unit,
    onResetProgress: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showResetDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xE2070A12))
            .safeDrawingPadding()
            .padding(horizontal = 22.dp, vertical = 14.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = ChromeWhite)
                }
                Text("SETTINGS", fontFamily = OrbitronFamily, fontWeight = FontWeight.Black, fontSize = 20.sp, color = ChromeWhite, letterSpacing = 1.5.sp)
            }

            Spacer(Modifier.height(10.dp))

            GlassPanel(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize().padding(18.dp)
                ) {
                    item {
                        SettingChoiceRow(
                            label = "GRAPHICS QUALITY",
                            options = GraphicsQuality.entries.map { it.title },
                            selectedIndex = settings.graphicsQuality.ordinal,
                            onSelect = { idx -> onUpdateSettings(settings.copy(graphicsQuality = GraphicsQuality.entries[idx])) }
                        )
                    }
                    item {
                        SettingSliderRow(
                            label = "SOUND EFFECTS VOLUME",
                            valueText = "${(settings.sfxVolume * 100).toInt()}%",
                            value = settings.sfxVolume,
                            range = 0f..1f,
                            onValueChange = { onUpdateSettings(settings.copy(sfxVolume = it)) }
                        )
                    }
                    item {
                        SettingSliderRow(
                            label = "MUSIC VOLUME",
                            valueText = "${(settings.musicVolume * 100).toInt()}%",
                            value = settings.musicVolume,
                            range = 0f..1f,
                            onValueChange = { onUpdateSettings(settings.copy(musicVolume = it)) }
                        )
                    }
                    item {
                        SettingSliderRow(
                            label = "STEERING SENSITIVITY",
                            valueText = "${(settings.steeringSensitivity * 100).toInt()}%",
                            value = settings.steeringSensitivity,
                            range = 0.6f..1.5f,
                            onValueChange = { onUpdateSettings(settings.copy(steeringSensitivity = it)) }
                        )
                    }
                    item {
                        SettingChoiceRow(
                            label = "DEFAULT CAMERA",
                            options = CameraMode.entries.map { it.shortLabel },
                            selectedIndex = settings.cameraMode.ordinal,
                            onSelect = { idx -> onUpdateSettings(settings.copy(cameraMode = CameraMode.entries[idx])) }
                        )
                    }
                    item {
                        SettingChoiceRow(
                            label = "DEFAULT TIME OF DAY",
                            options = TimeOfDay.entries.map { it.title },
                            selectedIndex = settings.preferredTimeOfDay.ordinal,
                            onSelect = { idx -> onUpdateSettings(settings.copy(preferredTimeOfDay = TimeOfDay.entries[idx])) }
                        )
                    }
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("VIBRATION FEEDBACK", fontFamily = OrbitronFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = ChromeWhite)
                            Switch(
                                checked = settings.vibrationEnabled,
                                onCheckedChange = { onUpdateSettings(settings.copy(vibrationEnabled = it)) },
                                colors = SwitchDefaults.colors(checkedThumbColor = ChromeWhite, checkedTrackColor = ElectricCyan)
                            )
                        }
                    }
                    item {
                        Spacer(Modifier.height(4.dp))
                        RacingButton(
                            label = "RESET ALL PROGRESS",
                            icon = Icons.Rounded.DeleteForever,
                            accentColor = RacingCrimson,
                            onClick = { showResetDialog = true },
                            testTag = "settings_reset_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = Color(0xFF121A2C),
            title = { Text("Reset Progress?", fontFamily = OrbitronFamily, color = ChromeWhite, fontSize = 16.sp) },
            text = {
                Text(
                    "This will permanently clear all coins, unlocked vehicles, upgrades, mission completions, and best records.",
                    fontFamily = RajdhaniFamily, color = MutedSlate, fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    }
                ) {
                    Text("RESET", fontFamily = OrbitronFamily, color = RacingCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("CANCEL", fontFamily = OrbitronFamily, color = ChromeWhite)
                }
            }
        )
    }
}

@Composable
private fun SettingSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(label, fontFamily = OrbitronFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = ChromeWhite)
            Text(valueText, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = ElectricCyan)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ElectricCyan,
                activeTrackColor = ElectricCyan,
                inactiveTrackColor = CarbonBorder
            )
        )
    }
}

@Composable
private fun SettingChoiceRow(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, fontFamily = OrbitronFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = ChromeWhite)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEachIndexed { idx, title ->
                val active = idx == selectedIndex
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) RacingCrimson else CarbonSurface)
                        .border(1.dp, if (active) Color(0xFFFF6E7F) else CarbonBorder, RoundedCornerShape(8.dp))
                        .clickable { onSelect(idx) }
                        .padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = title,
                        fontFamily = OrbitronFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = if (active) ChromeWhite else MutedSlate
                    )
                }
            }
        }
    }
}
