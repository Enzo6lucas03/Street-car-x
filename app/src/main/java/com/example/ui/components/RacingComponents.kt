package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ChromeWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.RacingCrimsonDark
import com.example.ui.theme.TrophyGold
import java.util.Locale

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    borderColor: Color = CarbonBorder,
    backgroundColor: Color = CarbonPanel,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
    ) {
        content()
    }
}

@Composable
fun RacingButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = false,
    accentColor: Color = if (primary) RacingCrimson else ElectricCyan,
    enabled: Boolean = true,
    testTag: String = ""
) {
    val bgBrush = when {
        !enabled -> Brush.horizontalGradient(listOf(Color(0xFF232A38), Color(0xFF1D2330)))
        primary -> Brush.horizontalGradient(listOf(RacingCrimson, RacingCrimsonDark))
        else -> Brush.horizontalGradient(listOf(CarbonSurface, Color(0xE6101828)))
    }
    val borderCol = when {
        !enabled -> CarbonBorder
        primary -> Color(0xFFFF6678)
        else -> accentColor.copy(alpha = 0.65f)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgBrush)
            .border(1.2.dp, borderCol, RoundedCornerShape(12.dp))
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (!enabled) MutedSlate else if (primary) ChromeWhite else accentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = label,
            fontFamily = OrbitronFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            letterSpacing = 1.1.sp,
            color = if (enabled) ChromeWhite else MutedSlate,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CoinBadge(coins: Int, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xE0111726),
        modifier = modifier.border(1.dp, TrophyGold.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = "Coins",
                tint = TrophyGold,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = formatNumber(coins),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = TrophyGold
            )
        }
    }
}

@Composable
fun LevelBadge(level: Int, xpRatio: Float, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xE0111726),
        modifier = modifier.border(1.dp, ElectricCyan.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(ElectricCyan)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "Level",
                    tint = Color(0xFF070A12),
                    modifier = Modifier.size(13.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            Column {
                Text(
                    text = "LVL $level",
                    fontFamily = OrbitronFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = ChromeWhite
                )
                Box(
                    modifier = Modifier
                        .width(46.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF283552))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(xpRatio.coerceIn(0f, 1f))
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(ElectricCyan)
                    )
                }
            }
        }
    }
}

@Composable
fun StatBarRow(
    label: String,
    valueText: String,
    fraction: Float,
    color: Color = ElectricCyan,
    modifier: Modifier = Modifier
) {
    val animFrac by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 260f),
        label = "stat_bar"
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate
            )
            Text(
                text = valueText,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = ChromeWhite
            )
        }
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF1D273D))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animFrac)
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.72f), color)))
            )
        }
    }
}

fun formatNumber(value: Int): String = String.format(Locale.US, "%,d", value)

fun formatTime(seconds: Float): String {
    val clamped = seconds.coerceAtLeast(0f)
    val mins = (clamped / 60f).toInt()
    val secs = (clamped % 60f).toInt()
    val tenths = ((clamped - clamped.toInt()) * 10f).toInt()
    return if (mins > 0) {
        String.format(Locale.US, "%d:%02d.%d", mins, secs, tenths)
    } else {
        String.format(Locale.US, "%02d.%ds", secs, tenths)
    }
}
