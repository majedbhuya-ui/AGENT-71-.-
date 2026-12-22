package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AgentSkin
import com.example.data.GameCatalog
import com.example.data.MissionDef
import com.example.data.UserProfile
import com.example.data.WeaponId
import com.example.data.WeaponSkin
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.theme.ArmorCyan
import com.example.ui.theme.DeltaEmerald
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RewardGold
import com.example.ui.theme.TacticalBgDeep
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalOrange
import com.example.ui.theme.TacticalSurface

@Composable
fun ArmoryTab(
    profile: UserProfile,
    language: AppLanguage,
    onEquipSkin: (String) -> Unit,
    onEquipWeaponSkin: (String) -> Unit,
    onBuyAgentSkin: (AgentSkin) -> Unit,
    onBuyWeaponSkin: (WeaponSkin) -> Unit
) {
    val strings = LocalStrings.current
    val isBn = language == AppLanguage.BN
    var subTab by remember { mutableIntStateOf(0) } // 0=Skins, 1=Shop, 2=Loadout

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(strings.tabSkins, strings.tabShop, strings.tabLoadout).forEachIndexed { idx, label ->
                val active = subTab == idx
                Surface(
                    onClick = { subTab = idx },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) TacticalOrange else TacticalSurface,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .border(1.dp, if (active) RewardGold else TacticalBorder, RoundedCornerShape(10.dp))
                        .testTag("armory_subtab_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            when (subTab) {
                0 -> {
                    item { SectionHeader(strings.agentSkins) }
                    items(GameCatalog.agentSkins.filter { it.id in profile.unlockedSkins || it.price == 0 }) { skin ->
                        AgentSkinCard(
                            skin = skin,
                            isBn = isBn,
                            owned = true,
                            equipped = profile.selectedSkin == skin.id,
                            coins = profile.coins,
                            onAction = { onEquipSkin(skin.id) }
                        )
                    }
                    item { SectionHeader(strings.weaponSkins) }
                    items(GameCatalog.weaponSkins.filter { it.id in profile.unlockedWeaponSkins || it.price == 0 }) { wSkin ->
                        WeaponSkinCard(
                            skin = wSkin,
                            isBn = isBn,
                            owned = true,
                            equipped = profile.selectedWeaponSkin == wSkin.id,
                            coins = profile.coins,
                            onAction = { onEquipWeaponSkin(wSkin.id) }
                        )
                    }
                }
                1 -> {
                    item { SectionHeader(strings.agentSkins) }
                    items(GameCatalog.agentSkins) { skin ->
                        val owned = skin.id in profile.unlockedSkins || skin.price == 0
                        AgentSkinCard(
                            skin = skin,
                            isBn = isBn,
                            owned = owned,
                            equipped = profile.selectedSkin == skin.id,
                            coins = profile.coins,
                            onAction = { if (owned) onEquipSkin(skin.id) else onBuyAgentSkin(skin) }
                        )
                    }
                    item { SectionHeader(strings.weaponSkins) }
                    items(GameCatalog.weaponSkins) { wSkin ->
                        val owned = wSkin.id in profile.unlockedWeaponSkins || wSkin.price == 0
                        WeaponSkinCard(
                            skin = wSkin,
                            isBn = isBn,
                            owned = owned,
                            equipped = profile.selectedWeaponSkin == wSkin.id,
                            coins = profile.coins,
                            onAction = { if (owned) onEquipWeaponSkin(wSkin.id) else onBuyWeaponSkin(wSkin) }
                        )
                    }
                }
                else -> {
                    item { SectionHeader(strings.weaponsGuide) }
                    items(WeaponId.entries) { weapon ->
                        WeaponSpecCard(weapon, isBn)
                    }
                }
            }
        }
    }
}

@Composable
private fun AgentSkinCard(
    skin: AgentSkin,
    isBn: Boolean,
    owned: Boolean,
    equipped: Boolean,
    coins: Long,
    onAction: () -> Unit
) {
    val strings = LocalStrings.current
    val canAfford = coins >= skin.price

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TacticalSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (equipped) DeltaEmerald else TacticalBorder, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Live miniature top-down Canvas preview of the skin!
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(TacticalBgDeep)
                    .border(1.dp, skin.visorColor.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(48.dp)) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    drawRoundRect(skin.bodyColor, Offset(cx - 10f, cy - 16f), Size(20f, 32f), CornerRadius(9f, 9f))
                    drawRoundRect(skin.vestColor, Offset(cx - 7f, cy - 12f), Size(14f, 24f), CornerRadius(5f, 5f))
                    drawRect(skin.accentColor, Offset(cx - 2f, cy - 15f), Size(4f, 6f))
                    drawRect(skin.accentColor, Offset(cx - 2f, cy + 9f), Size(4f, 6f))
                    drawCircle(skin.helmetColor, 10f, Offset(cx, cy))
                    drawRoundRect(skin.visorColor, Offset(cx + 4f, cy - 5.5f), Size(5f, 11f), CornerRadius(2f, 2f))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(if (isBn) skin.nameBn else skin.nameEn, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(skin.rarity, style = MaterialTheme.typography.labelSmall, color = skin.visorColor)
            }
            Button(
                onClick = onAction,
                enabled = !equipped && (owned || canAfford),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        equipped -> DeltaEmerald
                        owned -> TacticalOrange
                        else -> RewardGold
                    },
                    contentColor = if (owned && !equipped) Color.White else TacticalBgDeep
                ),
                modifier = Modifier.height(48.dp).testTag("skin_btn_${skin.id}")
            ) {
                when {
                    equipped -> Text(strings.equipped, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    owned -> Text(strings.equip, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    else -> {
                        Icon(Icons.Filled.ShoppingBag, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${skin.price}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaponSkinCard(
    skin: WeaponSkin,
    isBn: Boolean,
    owned: Boolean,
    equipped: Boolean,
    coins: Long,
    onAction: () -> Unit
) {
    val strings = LocalStrings.current
    val canAfford = coins >= skin.price

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TacticalSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (equipped) DeltaEmerald else TacticalBorder, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 68.dp, height = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(TacticalBgDeep),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(56.dp, 24.dp)) {
                    drawRoundRect(skin.primaryColor, Offset(4f, 6f), Size(48f, 10f), CornerRadius(3f, 3f))
                    drawRect(skin.accentColor, Offset(16f, 8f), Size(20f, 5f))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(if (isBn) skin.nameBn else skin.nameEn, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(if (owned) strings.owned else "${skin.price} COINS", style = MaterialTheme.typography.labelSmall, color = skin.accentColor)
            }
            Button(
                onClick = onAction,
                enabled = !equipped && (owned || canAfford),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (equipped) DeltaEmerald else if (owned) TacticalOrange else RewardGold,
                    contentColor = if (owned && !equipped) Color.White else TacticalBgDeep
                ),
                modifier = Modifier.height(48.dp).testTag("wskin_btn_${skin.id}")
            ) {
                Text(
                    text = when {
                        equipped -> strings.equipped
                        owned -> strings.equip
                        else -> "${skin.price}"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun WeaponSpecCard(weapon: WeaponId, isBn: Boolean) {
    val strings = LocalStrings.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TacticalSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TacticalBorder, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isBn) weapon.titleBn else weapon.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Surface(
                    color = Color(weapon.tracerColorHex).copy(alpha = 0.22f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (weapon.isSidearm) strings.sidearm else weapon.category,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(weapon.tracerColorHex),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatMiniBar(strings.dmg, (weapon.damage * weapon.pellets) / 72f, "${(weapon.damage * weapon.pellets).toInt()}", TacticalOrange, Modifier.weight(1f))
                StatMiniBar(strings.fireRate, (1f / weapon.fireInterval) / 14f, "${(1f / weapon.fireInterval).toInt()}/s", DeltaEmerald, Modifier.weight(1f))
                StatMiniBar(strings.mag, weapon.magSize / 36f, "${weapon.magSize}", RewardGold, Modifier.weight(1f))
                StatMiniBar(strings.reload, (2.4f - weapon.reloadSeconds) / 1.5f, "${weapon.reloadSeconds}s", ArmorCyan, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatMiniBar(label: String, progress: Float, value: String, color: Color, modifier: Modifier) {
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = Color.White)
        }
        Spacer(Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0.12f, 1f) },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = Color.White.copy(alpha = 0.12f)
        )
    }
}

@Composable
fun MissionsTab(
    profile: UserProfile,
    todayKey: String,
    language: AppLanguage,
    onClaimMission: (MissionDef) -> Unit
) {
    val strings = LocalStrings.current
    val isBn = language == AppLanguage.BN
    val dailies = GameCatalog.missions.filter { it.isDaily }
    val achievements = GameCatalog.missions.filter { !it.isDaily }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
    ) {
        item { SectionHeader(strings.dailyMissions) }
        items(dailies) { m ->
            MissionCard(m, profile, todayKey, isBn, onClaimMission)
        }
        item { SectionHeader(strings.achievements) }
        items(achievements) { m ->
            MissionCard(m, profile, todayKey, isBn, onClaimMission)
        }
    }
}

@Composable
private fun MissionCard(
    mission: MissionDef,
    profile: UserProfile,
    todayKey: String,
    isBn: Boolean,
    onClaim: (MissionDef) -> Unit
) {
    val strings = LocalStrings.current
    val progress = profile.missionProgress(mission, todayKey).coerceAtMost(mission.target)
    val claimed = profile.missionClaimKey(mission, todayKey) in profile.claimedMissions
    val complete = progress >= mission.target

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TacticalSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (complete && !claimed) RewardGold else TacticalBorder, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (isBn) mission.titleBn else mission.titleEn, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.MonetizationOn, null, tint = RewardGold, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("+${mission.rewardCoins}", style = MaterialTheme.typography.labelSmall, color = RewardGold)
                        }
                        Text("+${mission.rewardXp} XP", style = MaterialTheme.typography.labelSmall, color = DeltaEmerald)
                    }
                }
                Button(
                    onClick = { onClaim(mission) },
                    enabled = complete && !claimed,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (claimed) Color(0xFF1E293B) else if (complete) RewardGold else TacticalBgDeep,
                        contentColor = if (complete && !claimed) TacticalBgDeep else Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp).testTag("claim_mission_${mission.id}")
                ) {
                    if (claimed) {
                        Icon(Icons.Filled.CheckCircle, null, tint = DeltaEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.claimed, style = MaterialTheme.typography.labelSmall)
                    } else {
                        Text(
                            if (complete) strings.claimReward else "$progress/${mission.target}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (progress.toFloat() / mission.target).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                color = if (complete) DeltaEmerald else TacticalOrange,
                trackColor = Color.White.copy(alpha = 0.12f)
            )
        }
    }
}

@Composable
internal fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = DeltaEmerald,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}
