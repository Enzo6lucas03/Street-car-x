package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.ControlInput
import com.example.ui.theme.ChromeWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNitro
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.WarningAmber

/**
 * Landscape multi-touch racing controls supporting simultaneous multi-finger presses
 * (e.g., steer left + accelerate + handbrake drift) without page scroll or missed release events.
 */
@Composable
fun DrivingControlsOverlay(
    controls: ControlInput,
    modifier: Modifier = Modifier
) {
    var leftDown by remember { mutableStateOf(false) }
    var rightDown by remember { mutableStateOf(false) }
    var gasDown by remember { mutableStateOf(false) }
    var brakeDown by remember { mutableStateOf(false) }
    var driftDown by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        // LEFT SIDE: Steering buttons
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.align(Alignment.BottomStart)
        ) {
            HoldControlButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                label = "LEFT",
                contentDescription = stringResource(R.string.cd_steer_left),
                pressed = leftDown,
                accent = ElectricCyan,
                widthDp = 82,
                heightDp = 76,
                testTag = "control_steer_left",
                onPressChanged = { down ->
                    leftDown = down
                    controls.steerLeft = down
                }
            )
            HoldControlButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                label = "RIGHT",
                contentDescription = stringResource(R.string.cd_steer_right),
                pressed = rightDown,
                accent = ElectricCyan,
                widthDp = 82,
                heightDp = 76,
                testTag = "control_steer_right",
                onPressChanged = { down ->
                    rightDown = down
                    controls.steerRight = down
                }
            )
        }

        // RIGHT SIDE: Handbrake/Drift, Brake/Reverse, Accelerator pedal
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.align(Alignment.BottomEnd)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HoldControlButton(
                    icon = Icons.Rounded.ElectricBolt,
                    label = "DRIFT",
                    contentDescription = stringResource(R.string.cd_handbrake),
                    pressed = driftDown,
                    accent = WarningAmber,
                    widthDp = 78,
                    heightDp = 56,
                    testTag = "control_drift",
                    onPressChanged = { down ->
                        driftDown = down
                        controls.handbrake = down
                    }
                )
                HoldControlButton(
                    icon = Icons.Rounded.PauseCircleOutline,
                    label = "BRAKE",
                    contentDescription = stringResource(R.string.cd_brake),
                    pressed = brakeDown,
                    accent = RacingCrimson,
                    widthDp = 78,
                    heightDp = 72,
                    testTag = "control_brake",
                    onPressChanged = { down ->
                        brakeDown = down
                        controls.brake = down
                    }
                )
            }
            HoldControlButton(
                icon = Icons.Rounded.KeyboardDoubleArrowUp,
                label = "GAS",
                contentDescription = stringResource(R.string.cd_accelerate),
                pressed = gasDown,
                accent = EmeraldNitro,
                widthDp = 84,
                heightDp = 138,
                testTag = "control_gas",
                onPressChanged = { down ->
                    gasDown = down
                    controls.throttle = down
                }
            )
        }
    }
}

@Composable
private fun HoldControlButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    pressed: Boolean,
    accent: Color,
    widthDp: Int,
    heightDp: Int,
    testTag: String,
    onPressChanged: (Boolean) -> Unit
) {
    val bgBrush = if (pressed) {
        Brush.verticalGradient(listOf(accent.copy(alpha = 0.65f), accent.copy(alpha = 0.35f)))
    } else {
        Brush.verticalGradient(listOf(Color(0x9C111829), Color(0xBD090E1A)))
    }
    val borderColor = if (pressed) accent else accent.copy(alpha = 0.45f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(widthDp.dp)
            .height(heightDp.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgBrush)
            .border(if (pressed) 2.dp else 1.2.dp, borderColor, RoundedCornerShape(16.dp))
            .testTag(testTag)
            .pointerInput(testTag) {
                awaitEachGesture {
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val anyDown = event.changes.any { it.pressed }
                            onPressChanged(anyDown)
                            event.changes.forEach { it.consume() }
                            if (!anyDown) break
                        }
                    } finally {
                        onPressChanged(false)
                    }
                }
            }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (pressed) Color.White else accent,
                modifier = Modifier.size(30.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                fontFamily = OrbitronFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.9.sp,
                color = if (pressed) Color.White else ChromeWhite.copy(alpha = 0.85f)
            )
        }
    }
}
