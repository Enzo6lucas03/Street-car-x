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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CarSpec
import com.example.data.GameCatalog
import com.example.data.SaveData
import com.example.data.SpoilerStyle
import com.example.data.UpgradeType
import com.example.data.WheelStyle
import com.example.ui.components.CoinBadge
import com.example.ui.components.GlassPanel
import com.example.ui.components.RacingButton
import com.example.ui.components.StatBarRow
import com.example.ui.components.formatNumber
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
fun GarageScreen(
    saveData: SaveData,
    viewingCar: CarSpec,
    statusMessage: String?,
    onBack: () -> Unit,
    onPrevCar: () -> Unit,
    onNextCar: () -> Unit,
    onSelectOrBuyCar: (CarSpec) -> Unit,
    onPaintSelected: (String) -> Unit,
    onWheelSelected: (WheelStyle) -> Unit,
    onSpoilerSelected: (SpoilerStyle) -> Unit,
    onUpgradeClicked: (UpgradeType) -> Unit,
    onRaceWithCar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val owned = viewingCar.id in saveData.ownedCarIds
    val selected = saveData.selectedCarId == viewingCar.id
    val custom = saveData.customizations[viewingCar.id] ?: GameCatalog.defaultCustomizationFor(viewingCar)
    val stats = GameCatalog.computeStats(viewingCar, custom)
    val levelMet = saveData.level >= viewingCar.requiredLevel
    val canAffordCar = saveData.coins >= viewingCar.price

    var activeTab by remember { mutableIntStateOf(0) } // 0=SPECS, 1=STYLE, 2=UPGRADES

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    0.0f to Color(0x28070A12),
                    0.52f to Color(0x18070A12),
                    0.62f to Color(0xC8070A12),
                    1.0f to Color(0xEE070A12)
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // TOP BAR
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(0.55f).align(Alignment.TopStart)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("garage_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = ChromeWhite
                    )
                }
                Column {
                    Text(
                        text = viewingCar.name.uppercase(),
                        fontFamily = OrbitronFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = ChromeWhite
                    )
                    Text(
                        text = "${viewingCar.category.uppercase()}  •  DRAG TO ROTATE 360°",
                        fontFamily = RajdhaniFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                        color = ElectricCyan
                    )
                }
            }
        }

        CoinBadge(
            coins = saveData.coins,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp)
        )

        // LEFT BOTTOM: Car carousel switcher + quick status pill
        Column(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(0.53f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!statusMessage.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xD6111A2E))
                        .border(1.dp, TrophyGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = statusMessage,
                        fontFamily = RajdhaniFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = TrophyGold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onPrevCar,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xC0111829))
                        .border(1.dp, CarbonBorder, CircleShape)
                        .testTag("garage_prev_car")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous car", tint = ChromeWhite)
                }

                RacingButton(
                    label = when {
                        selected -> "SELECTED • RACE"
                        owned -> "SELECT CAR"
                        !levelMet -> "REQ LVL ${viewingCar.requiredLevel}"
                        else -> "BUY ${formatNumber(viewingCar.price)}"
                    },
                    icon = when {
                        selected -> Icons.Rounded.PlayArrow
                        owned -> Icons.Rounded.Check
                        !levelMet -> Icons.Rounded.Lock
                        else -> Icons.Rounded.Speed
                    },
                    primary = selected || (!owned && levelMet && canAffordCar),
                    enabled = owned || (levelMet && canAffordCar),
                    onClick = {
                        if (selected) onRaceWithCar() else onSelectOrBuyCar(viewingCar)
                    },
                    testTag = "garage_primary_action",
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onNextCar,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xC0111829))
                        .border(1.dp, CarbonBorder, CircleShape)
                        .testTag("garage_next_car")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next car", tint = ChromeWhite)
                }
            }
        }

        // RIGHT SIDE: Specs, Customization & Performance Upgrades Panel
        GlassPanel(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .fillMaxWidth(0.44f)
                .fillMaxHeight()
                .padding(top = 46.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                // Tabs
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val tabs = listOf(
                        Triple(0, "SPECS", Icons.Rounded.Speed),
                        Triple(1, "STYLE", Icons.Rounded.Palette),
                        Triple(2, "TUNE", Icons.Rounded.Tune)
                    )
                    tabs.forEach { (idx, label, icon) ->
                        val active = activeTab == idx
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) RacingCrimson else CarbonSurface)
                                .border(1.dp, if (active) Color(0xFFFF6E7F) else CarbonBorder, RoundedCornerShape(10.dp))
                                .testTag("garage_tab_${label.lowercase()}")
                                .clickable { activeTab = idx }
                        ) {
                            Icon(icon, contentDescription = null, tint = if (active) ChromeWhite else MutedSlate, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = label,
                                fontFamily = OrbitronFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = if (active) ChromeWhite else MutedSlate
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                when (activeTab) {
                    0 -> {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            item {
                                StatBarRow("TOP SPEED", "${stats.topSpeedKmh.toInt()} KM/H", stats.topSpeedKmh / 400f, RacingCrimson)
                            }
                            item {
                                StatBarRow("ACCELERATION", "${stats.accelRating.toInt()}/100", stats.accelRating / 100f, ElectricCyan)
                            }
                            item {
                                StatBarRow("HANDLING", "${stats.handlingRating.toInt()}/100", stats.handlingRating / 100f, EmeraldNitro)
                            }
                            item {
                                StatBarRow("BRAKING", "${stats.brakingRating.toInt()}/100", stats.brakingRating / 100f, TrophyGold)
                            }
                            item {
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CarbonSurface)
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Text("STATUS", fontFamily = RajdhaniFamily, fontSize = 10.sp, color = MutedSlate)
                                        Text(
                                            if (owned) "OWNED" else "PRICE: ${formatNumber(viewingCar.price)}",
                                            fontFamily = OrbitronFamily,
                                            fontSize = 11.sp,
                                            color = if (owned) EmeraldNitro else TrophyGold
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("UNLOCK", fontFamily = RajdhaniFamily, fontSize = 10.sp, color = MutedSlate)
                                        Text(
                                            "LEVEL ${viewingCar.requiredLevel}",
                                            fontFamily = OrbitronFamily,
                                            fontSize = 11.sp,
                                            color = if (levelMet) ElectricCyan else RacingCrimson
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            item {
                                Text("PAINT FINISH", fontFamily = OrbitronFamily, fontSize = 10.sp, color = MutedSlate, letterSpacing = 1.sp)
                                Spacer(Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(GameCatalog.paints) { paint ->
                                        val isUnlocked = paint.id in custom.unlockedPaints
                                        val isActive = custom.paintId == paint.id
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF000000 or paint.colorRgb.toLong()))
                                                    .border(
                                                        width = if (isActive) 3.dp else 1.5.dp,
                                                        color = if (isActive) ElectricCyan else Color(0x88FFFFFF),
                                                        shape = CircleShape
                                                    )
                                                    .clickable(enabled = owned) { onPaintSelected(paint.id) }
                                            ) {
                                                if (isActive) {
                                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                                } else if (!isUnlocked) {
                                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(14.dp))
                                                }
                                            }
                                            Text(
                                                text = if (isUnlocked) "" else "${paint.price}",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 9.sp,
                                                color = TrophyGold
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                Text("WHEELS", fontFamily = OrbitronFamily, fontSize = 10.sp, color = MutedSlate, letterSpacing = 1.sp)
                                Spacer(Modifier.height(4.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    WheelStyle.entries.forEach { ws ->
                                        val isUnlocked = ws in custom.unlockedWheels
                                        val isActive = custom.wheelStyle == ws
                                        OptionRowItem(
                                            title = ws.title,
                                            badge = when {
                                                isActive -> "EQUIPPED"
                                                isUnlocked -> "OWNED"
                                                else -> "${formatNumber(ws.price)} C"
                                            },
                                            active = isActive,
                                            enabled = owned,
                                            onClick = { onWheelSelected(ws) }
                                        )
                                    }
                                }
                            }

                            item {
                                Text("SPOILER", fontFamily = OrbitronFamily, fontSize = 10.sp, color = MutedSlate, letterSpacing = 1.sp)
                                Spacer(Modifier.height(4.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SpoilerStyle.entries.forEach { sp ->
                                        val isUnlocked = sp in custom.unlockedSpoilers
                                        val isActive = custom.spoilerStyle == sp
                                        OptionRowItem(
                                            title = sp.title,
                                            badge = when {
                                                isActive -> "EQUIPPED"
                                                isUnlocked -> "OWNED"
                                                else -> "${formatNumber(sp.price)} C"
                                            },
                                            active = isActive,
                                            enabled = owned,
                                            onClick = { onSpoilerSelected(sp) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(UpgradeType.entries) { type ->
                                val lvl = custom.upgrades.levelOf(type)
                                val maxed = lvl >= type.maxLevel
                                val price = GameCatalog.upgradePrice(type, lvl, viewingCar.price)
                                val canBuy = owned && !maxed && saveData.coins >= price
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CarbonSurface)
                                        .border(1.dp, CarbonBorder, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = type.title.uppercase(),
                                            fontFamily = OrbitronFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = ChromeWhite
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            for (pip in 1..type.maxLevel) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(18.dp)
                                                        .height(6.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(if (pip <= lvl) ElectricCyan else Color(0xFF283552))
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    RacingButton(
                                        label = if (maxed) "MAX" else "${formatNumber(price)}",
                                        enabled = canBuy,
                                        primary = canBuy,
                                        onClick = { onUpgradeClicked(type) },
                                        testTag = "upgrade_${type.name.lowercase()}",
                                        modifier = Modifier.height(40.dp)
                                    )
                                }
                            }
                            if (!owned) {
                                item {
                                    Text(
                                        text = "Purchase this vehicle first to unlock upgrades & customization.",
                                        fontFamily = RajdhaniFamily,
                                        fontSize = 12.sp,
                                        color = TrophyGold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionRowItem(
    title: String,
    badge: String,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) ElectricCyan.copy(alpha = 0.16f) else CarbonSurface)
            .border(1.dp, if (active) ElectricCyan else CarbonBorder, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp)
    ) {
        Text(title, fontFamily = RajdhaniFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = ChromeWhite)
        Text(
            badge,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = if (active) ElectricCyan else TrophyGold
        )
    }
}
