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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AgentSkin
import com.example.data.EmoteDef
import com.example.data.GameCatalog
import com.example.data.MissionDef
import com.example.data.OutfitDef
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

/**
 * VAULT (ভল্ট): Equip your owned Characters, Outfits (জামাকাপড়), Emotes, and Weapon Skins.
 */
@Composable
fun VaultTab(
    profile: UserProfile,
    language: AppLanguage,
    onEquipSkin: (String) -> Unit,
    onEquipOutfit: (String) -> Unit,
    onEquipEmote: (String) -> Unit,
    onEquipWeaponSkin: (String) -> Unit
) {
    val isBn = language == AppLanguage.BN
    var subTab by remember { mutableIntStateOf(0) } // 0=Characters, 1=Outfits, 2=Emotes, 3=Weapons
    var emoteNonce by remember { mutableIntStateOf(0) }

    val skin = GameCatalog.skinById(profile.selectedSkin)
    val outfit = GameCatalog.outfitById(profile.selectedOutfit)
    val weaponSkin = GameCatalog.weaponSkinById(profile.selectedWeaponSkin)
    val emote = GameCatalog.emoteById(profile.selectedEmote)

    Row(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Left live character dressing-room preview
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF0C1E35),
            modifier = Modifier
                .width(190.dp)
                .fillMaxHeight()
                .border(1.dp, outfit.badgeColor.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF0284C7).copy(alpha = 0.35f), Color(0xFF0F172A))))
            ) {
                CharacterPreviewCanvas(
                    skin = skin,
                    outfit = outfit,
                    weaponSkin = weaponSkin,
                    emote = emote,
                    emoteNonce = emoteNonce,
                    modifier = Modifier.fillMaxSize().padding(bottom = 36.dp)
                )
                Surface(
                    onClick = { emoteNonce++ },
                    shape = RoundedCornerShape(10.dp),
                    color = emote.accentColor.copy(alpha = 0.25f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .border(1.dp, emote.accentColor, RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = "${emote.emoji} ${if (isBn) "ইমোট" else "Emote"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val tabs = if (isBn) listOf("ক্যারেক্টার", "জামাকাপড়", "ইমোট", "অস্ত্র")
                else listOf("Characters", "Outfits", "Emotes", "Weapons")
                tabs.forEachIndexed { idx, label ->
                    val active = subTab == idx
                    Surface(
                        onClick = { subTab = idx },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) DeltaEmerald else TacticalSurface,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .border(1.dp, if (active) Color(0xFF6EE7B7) else TacticalBorder, RoundedCornerShape(10.dp))
                            .testTag("vault_subtab_$idx")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (active) TacticalBgDeep else Color.White)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                when (subTab) {
                    0 -> {
                        val owned = GameCatalog.agentSkins.filter { it.id in profile.unlockedSkins || it.price == 0 }
                        items(owned, key = { it.id }) { s ->
                            CharacterCatalogCard(s, isBn, owned = true, equipped = profile.selectedSkin == s.id, coins = profile.coins) {
                                onEquipSkin(s.id)
                            }
                        }
                    }
                    1 -> {
                        val owned = GameCatalog.outfits.filter { it.id in profile.unlockedOutfits || it.priceGems == 0 }
                        items(owned, key = { it.id }) { o ->
                            OutfitCatalogCard(o, isBn, owned = true, equipped = profile.selectedOutfit == o.id, gems = profile.gems) {
                                onEquipOutfit(o.id)
                            }
                        }
                    }
                    2 -> {
                        val owned = GameCatalog.emotes.filter { it.id in profile.unlockedEmotes || it.priceGems == 0 }
                        items(owned, key = { it.id }) { e ->
                            EmoteCatalogCard(e, isBn, owned = true, equipped = profile.selectedEmote == e.id, gems = profile.gems) {
                                onEquipEmote(e.id)
                                emoteNonce++
                            }
                        }
                    }
                    else -> {
                        val owned = GameCatalog.weaponSkins.filter { it.id in profile.unlockedWeaponSkins || it.price == 0 }
                        items(owned, key = { it.id }) { w ->
                            WeaponSkinCatalogCard(w, isBn, owned = true, equipped = profile.selectedWeaponSkin == w.id, coins = profile.coins) {
                                onEquipWeaponSkin(w.id)
                            }
                        }
                        item { SectionHeader(if (isBn) "অস্ত্রের বিবরণ" else "Weapon Specs") }
                        items(WeaponId.entries) { wp -> WeaponSpecCard(wp, isBn) }
                    }
                }
            }
        }
    }
}

/**
 * STORE (স্টোর):
 * - Characters & Weapon Skins → COINS (কয়েন)
 * - Outfits (জামাকাপড়) & Emotes → GEMS (জেমস)
 */
@Composable
fun StoreTab(
    profile: UserProfile,
    language: AppLanguage,
    onBuyCharacter: (AgentSkin) -> Unit,
    onBuyOutfit: (OutfitDef) -> Unit,
    onBuyEmote: (EmoteDef) -> Unit,
    onBuyWeaponSkin: (WeaponSkin) -> Unit,
    onEquipCharacter: (String) -> Unit,
    onEquipOutfit: (String) -> Unit,
    onEquipEmote: (String) -> Unit,
    onEquipWeaponSkin: (String) -> Unit
) {
    val isBn = language == AppLanguage.BN
    var subTab by remember { mutableIntStateOf(0) } // 0=Outfits(Gems), 1=Emotes(Gems), 2=Characters(Coins), 3=Weapons(Coins)

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp)) {
        // Currency guide header
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF3A2900),
                modifier = Modifier.weight(1f).border(1.dp, RewardGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.MonetizationOn, null, tint = RewardGold, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (isBn) "কয়েন = ক্যারেক্টার ও অস্ত্র" else "COINS = Characters & Guns",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = RewardGold,
                        maxLines = 1
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF082F49),
                modifier = Modifier.weight(1f).border(1.dp, GemsCyan.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GemDiamondIcon(size = 16.dp)
                    Text(
                        text = if (isBn) "জেমস = জামাকাপড় ও ইমোট" else "GEMS = Outfits & Emotes",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = GemsCyan,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val tabs = if (isBn) listOf("জামাকাপড় (💎)", "ইমোট (💎)", "ক্যারেক্টার (🪙)", "অস্ত্র স্কিন (🪙)")
            else listOf("Outfits (Gems)", "Emotes (Gems)", "Characters (Coins)", "Gun Skins (Coins)")
            tabs.forEachIndexed { idx, label ->
                val active = subTab == idx
                val activeBg = if (idx <= 1) GemsDeep else Color(0xFFB45309)
                Surface(
                    onClick = { subTab = idx },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) activeBg else TacticalSurface,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .border(1.dp, if (active) (if (idx <= 1) GemsCyan else RewardGold) else TacticalBorder, RoundedCornerShape(10.dp))
                        .testTag("store_subtab_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            when (subTab) {
                0 -> items(GameCatalog.outfits, key = { it.id }) { o ->
                    val owned = o.id in profile.unlockedOutfits || o.priceGems == 0
                    OutfitCatalogCard(o, isBn, owned, profile.selectedOutfit == o.id, profile.gems) {
                        if (owned) onEquipOutfit(o.id) else onBuyOutfit(o)
                    }
                }
                1 -> items(GameCatalog.emotes, key = { it.id }) { e ->
                    val owned = e.id in profile.unlockedEmotes || e.priceGems == 0
                    EmoteCatalogCard(e, isBn, owned, profile.selectedEmote == e.id, profile.gems) {
                        if (owned) onEquipEmote(e.id) else onBuyEmote(e)
                    }
                }
                2 -> items(GameCatalog.agentSkins, key = { it.id }) { s ->
                    val owned = s.id in profile.unlockedSkins || s.price == 0
                    CharacterCatalogCard(s, isBn, owned, profile.selectedSkin == s.id, profile.coins) {
                        if (owned) onEquipCharacter(s.id) else onBuyCharacter(s)
                    }
                }
                else -> items(GameCatalog.weaponSkins, key = { it.id }) { w ->
                    val owned = w.id in profile.unlockedWeaponSkins || w.price == 0
                    WeaponSkinCatalogCard(w, isBn, owned, profile.selectedWeaponSkin == w.id, profile.coins) {
                        if (owned) onEquipWeaponSkin(w.id) else onBuyWeaponSkin(w)
                    }
                }
            }
        }
    }
}

@Composable
private fun CharacterCatalogCard(
    skin: AgentSkin,
    isBn: Boolean,
    owned: Boolean,
    equipped: Boolean,
    coins: Long,
    onAction: () -> Unit
) {
    val canAfford = coins >= skin.price
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TacticalSurface,
        modifier = Modifier.fillMaxWidth().border(1.dp, if (equipped) DeltaEmerald else TacticalBorder, RoundedCornerShape(14.dp))
    ) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0C1E35))
                    .border(1.5.dp, skin.accentColor, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(44.dp)) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    drawCircle(skin.bodyColor, 17f, Offset(cx, cy + 12f))
                    drawCircle(skin.skinToneColor, 12f, Offset(cx, cy - 5f))
                    drawArc(skin.hairColor, 180f, 180f, true, Offset(cx - 12f, cy - 18f), Size(24f, 16f))
                    drawRoundRect(skin.visorColor, Offset(cx - 8f, cy - 8f), Size(16f, 5f), CornerRadius(2f))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(if (isBn) skin.nameBn else skin.nameEn, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text("${skin.rarity} • ${if (isBn) skin.perkBn else skin.perkEn}", style = MaterialTheme.typography.labelSmall, color = DeltaEmerald)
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
                    equipped -> Text(if (isBn) "ব্যবহৃত" else "EQUIPPED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    owned -> Text(if (isBn) "ব্যবহার" else "EQUIP", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    else -> {
                        Icon(Icons.Filled.MonetizationOn, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${skin.price}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun OutfitCatalogCard(
    outfit: OutfitDef,
    isBn: Boolean,
    owned: Boolean,
    equipped: Boolean,
    gems: Long,
    onAction: () -> Unit
) {
    val canAfford = gems >= outfit.priceGems
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TacticalSurface,
        modifier = Modifier.fillMaxWidth().border(1.dp, if (equipped) DeltaEmerald else outfit.badgeColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
    ) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0C1E35))
                    .border(1.5.dp, outfit.badgeColor, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(44.dp)) {
                    val cx = size.width * 0.5f
                    // Mini jacket + pants preview
                    drawRoundRect(outfit.topColor, Offset(cx - 13f, 6f), Size(26f, 20f), CornerRadius(5f))
                    drawRect(outfit.trimColor, Offset(cx - 2f, 6f), Size(4f, 20f))
                    drawRoundRect(outfit.pantsColor, Offset(cx - 10f, 27f), Size(8f, 14f), CornerRadius(3f))
                    drawRoundRect(outfit.pantsColor, Offset(cx + 2f, 27f), Size(8f, 14f), CornerRadius(3f))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(if (isBn) outfit.nameBn else outfit.nameEn, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text("${outfit.rarity} • ${if (isBn) "জামাকাপড় বান্ডেল" else "Outfit Bundle"}", style = MaterialTheme.typography.labelSmall, color = outfit.badgeColor)
            }
            Button(
                onClick = onAction,
                enabled = !equipped && (owned || canAfford),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        equipped -> DeltaEmerald
                        owned -> TacticalOrange
                        else -> GemsCyan
                    },
                    contentColor = if (owned && !equipped) Color.White else TacticalBgDeep
                ),
                modifier = Modifier.height(48.dp).testTag("outfit_btn_${outfit.id}")
            ) {
                when {
                    equipped -> Text(if (isBn) "ব্যবহৃত" else "EQUIPPED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    owned -> Text(if (isBn) "ব্যবহার" else "EQUIP", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    else -> {
                        GemDiamondIcon(size = 14.dp, tint = Color(0xFF0369A1))
                        Spacer(Modifier.width(4.dp))
                        Text("${outfit.priceGems}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun EmoteCatalogCard(
    emote: EmoteDef,
    isBn: Boolean,
    owned: Boolean,
    equipped: Boolean,
    gems: Long,
    onAction: () -> Unit
) {
    val canAfford = gems >= emote.priceGems
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TacticalSurface,
        modifier = Modifier.fillMaxWidth().border(1.dp, if (equipped) DeltaEmerald else emote.accentColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
    ) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(emote.accentColor.copy(alpha = 0.16f))
                    .border(1.5.dp, emote.accentColor, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(emote.emoji, fontSize = 26.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(if (isBn) emote.nameBn else emote.nameEn, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text("${emote.rarity} • ${if (isBn) "লবি ও গেম ইমোট" else "Lobby & Match Emote"}", style = MaterialTheme.typography.labelSmall, color = emote.accentColor)
            }
            Button(
                onClick = onAction,
                enabled = !equipped && (owned || canAfford),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        equipped -> DeltaEmerald
                        owned -> TacticalOrange
                        else -> GemsCyan
                    },
                    contentColor = if (owned && !equipped) Color.White else TacticalBgDeep
                ),
                modifier = Modifier.height(48.dp).testTag("emote_btn_${emote.id}")
            ) {
                when {
                    equipped -> Text(if (isBn) "ব্যবহৃত" else "EQUIPPED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    owned -> Text(if (isBn) "ব্যবহার" else "EQUIP", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    else -> {
                        GemDiamondIcon(size = 14.dp, tint = Color(0xFF0369A1))
                        Spacer(Modifier.width(4.dp))
                        Text("${emote.priceGems}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaponSkinCatalogCard(
    skin: WeaponSkin,
    isBn: Boolean,
    owned: Boolean,
    equipped: Boolean,
    coins: Long,
    onAction: () -> Unit
) {
    val canAfford = coins >= skin.price
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TacticalSurface,
        modifier = Modifier.fillMaxWidth().border(1.dp, if (equipped) DeltaEmerald else TacticalBorder, RoundedCornerShape(14.dp))
    ) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(width = 64.dp, height = 46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(TacticalBgDeep),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(54.dp, 22.dp)) {
                    drawRoundRect(skin.primaryColor, Offset(4f, 6f), Size(46f, 10f), CornerRadius(3f))
                    drawRect(skin.accentColor, Offset(16f, 8f), Size(18f, 5f))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(if (isBn) skin.nameBn else skin.nameEn, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(if (owned) (if (isBn) "মালিকানাধীন" else "OWNED") else "${skin.price} COINS", style = MaterialTheme.typography.labelSmall, color = skin.accentColor)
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
                        equipped -> if (isBn) "ব্যবহৃত" else "EQUIPPED"
                        owned -> if (isBn) "ব্যবহার" else "EQUIP"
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
        modifier = Modifier.fillMaxWidth().border(1.dp, TacticalBorder, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isBn) weapon.titleBn else weapon.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Surface(color = Color(weapon.tracerColorHex).copy(alpha = 0.22f), shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = if (weapon.isSidearm) strings.sidearm else weapon.category,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(weapon.tracerColorHex),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
        items(dailies) { m -> MissionCard(m, profile, todayKey, isBn, onClaimMission) }
        item { SectionHeader(strings.achievements) }
        items(achievements) { m -> MissionCard(m, profile, todayKey, isBn, onClaimMission) }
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
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.MonetizationOn, null, tint = RewardGold, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("+${mission.rewardCoins}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = RewardGold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GemDiamondIcon(size = 13.dp)
                            Spacer(Modifier.width(3.dp))
                            Text("+${mission.rewardGems}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = GemsCyan)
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
