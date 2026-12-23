package com.example.data

import androidx.compose.ui.graphics.Color

enum class GameMode(val teamSize: Int, val displayCode: String) {
    SOLO(1, "BR RANK"),
    DUO(2, "DUO"),
    SQUAD(4, "SQUAD")
}

enum class GraphicsQuality(val labelKey: String) {
    LOW("LOW"),
    MEDIUM("MEDIUM"),
    HIGH("HIGH")
}

enum class WeaponId(
    val title: String,
    val titleBn: String,
    val category: String,
    val damage: Float,
    val fireInterval: Float,
    val magSize: Int,
    val reloadSeconds: Float,
    val bulletSpeed: Float,
    val spreadRad: Float,
    val pellets: Int,
    val range: Float,
    val tracerColorHex: Long,
    val ammoPickupAmount: Int,
    val barrelLength: Float,
    val recoilKick: Float,
    val isSidearm: Boolean = false
) {
    A71_RIFLE(
        title = "A71 AK-Rifle",
        titleBn = "A71 রাইফেল",
        category = "AR",
        damage = 22f,
        fireInterval = 0.125f,
        magSize = 30,
        reloadSeconds = 1.65f,
        bulletSpeed = 1150f,
        spreadRad = 0.045f,
        pellets = 1,
        range = 620f,
        tracerColorHex = 0xFFFFB038,
        ammoPickupAmount = 45,
        barrelLength = 26f,
        recoilKick = 2.6f
    ),
    BENGAL_SMG(
        title = "MP71 SMG",
        titleBn = "MP71 SMG",
        category = "SMG",
        damage = 14f,
        fireInterval = 0.075f,
        magSize = 36,
        reloadSeconds = 1.35f,
        bulletSpeed = 980f,
        spreadRad = 0.09f,
        pellets = 1,
        range = 430f,
        tracerColorHex = 0xFF34D399,
        ammoPickupAmount = 54,
        barrelLength = 20f,
        recoilKick = 1.8f
    ),
    SUNDARBAN_SHOTGUN(
        title = "M1887 Shotgun",
        titleBn = "M1887 শটগান",
        category = "SG",
        damage = 12f,
        fireInterval = 0.72f,
        magSize = 6,
        reloadSeconds = 2.0f,
        bulletSpeed = 860f,
        spreadRad = 0.24f,
        pellets = 6,
        range = 270f,
        tracerColorHex = 0xFFFF6B00,
        ammoPickupAmount = 12,
        barrelLength = 24f,
        recoilKick = 5.5f
    ),
    PADMA_SNIPER(
        title = "AWM-71 Sniper",
        titleBn = "AWM-71 স্নাইপার",
        category = "SR",
        damage = 74f,
        fireInterval = 1.15f,
        magSize = 5,
        reloadSeconds = 2.3f,
        bulletSpeed = 1650f,
        spreadRad = 0.009f,
        pellets = 1,
        range = 920f,
        tracerColorHex = 0xFFFFF0A6,
        ammoPickupAmount = 10,
        barrelLength = 34f,
        recoilKick = 6.5f
    ),
    DELTA_PISTOL(
        title = "G18 Pistol",
        titleBn = "G18 পিস্তল",
        category = "PISTOL",
        damage = 16f,
        fireInterval = 0.24f,
        magSize = 15,
        reloadSeconds = 1.1f,
        bulletSpeed = 940f,
        spreadRad = 0.055f,
        pellets = 1,
        range = 390f,
        tracerColorHex = 0xFF38BDF8,
        ammoPickupAmount = 30,
        barrelLength = 15f,
        recoilKick = 2.0f,
        isSidearm = true
    )
}

/**
 * Character (purchased with COINS).
 */
data class AgentSkin(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val price: Int,
    val rarity: String,
    val bodyHex: Long,
    val vestHex: Long,
    val helmetHex: Long,
    val visorHex: Long,
    val accentHex: Long,
    val skinToneHex: Long = 0xFFD9A077,
    val hairHex: Long = 0xFF1F2937,
    val perkEn: String = "Balanced",
    val perkBn: String = "ব্যালেন্সড",
    val speedBonus: Float = 0f,
    val bonusHp: Float = 0f,
    val reloadFactor: Float = 1f,
    val starterArmor: Float = 0f
) {
    val bodyColor get() = Color(bodyHex)
    val vestColor get() = Color(vestHex)
    val helmetColor get() = Color(helmetHex)
    val visorColor get() = Color(visorHex)
    val accentColor get() = Color(accentHex)
    val skinToneColor get() = Color(skinToneHex)
    val hairColor get() = Color(hairHex)
}

/**
 * Outfit / Clothes (জামাকাপড়) — purchased with GEMS in the Store!
 */
data class OutfitDef(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val priceGems: Int,
    val rarity: String,
    val topHex: Long,
    val pantsHex: Long,
    val trimHex: Long,
    val shoeHex: Long,
    val badgeHex: Long
) {
    val topColor get() = Color(topHex)
    val pantsColor get() = Color(pantsHex)
    val trimColor get() = Color(trimHex)
    val shoeColor get() = Color(shoeHex)
    val badgeColor get() = Color(badgeHex)
}

/**
 * Emote — purchased with GEMS in the Store and animated in the Lobby & match!
 */
data class EmoteDef(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val priceGems: Int,
    val rarity: String,
    val accentHex: Long,
    val emoji: String
) {
    val accentColor get() = Color(accentHex)
}

data class WeaponSkin(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val price: Int,
    val primaryHex: Long,
    val accentHex: Long,
    val tracerTintHex: Long? = null
) {
    val primaryColor get() = Color(primaryHex)
    val accentColor get() = Color(accentHex)
}

enum class MissionMetric {
    DAILY_KILLS,
    DAILY_MATCHES,
    DAILY_DAMAGE,
    DAILY_TOP_TEN,
    TOTAL_WINS,
    TOTAL_KILLS,
    TOTAL_MATCHES,
    TOTAL_DAMAGE
}

data class MissionDef(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val isDaily: Boolean,
    val metric: MissionMetric,
    val target: Int,
    val rewardCoins: Int,
    val rewardGems: Int,
    val rewardXp: Int
)

enum class RankTier(
    val nameEn: String,
    val nameBn: String,
    val minRp: Long,
    val colorHex: Long
) {
    BRONZE("Bronze", "ব্রোঞ্জ", 0L, 0xFFCD7F32),
    SILVER("Silver", "সিলভার", 1100L, 0xFFCBD5E1),
    GOLD("Gold", "গোল্ড", 1300L, 0xFFFFB800),
    PLATINUM("Platinum", "প্ল্যাটিনাম", 1600L, 0xFF38BDF8),
    DIAMOND("Diamond", "ডায়মন্ড", 2000L, 0xFFA855F7),
    HEROIC("Heroic", "হিরোয়িক", 2500L, 0xFFEF4444),
    GRANDMASTER("Grandmaster", "গ্র্যান্ডমাস্টার", 3200L, 0xFFFF6B00);

    val color get() = Color(colorHex)
}

object GameCatalog {
    const val DEFAULT_SKIN_ID = "ranger_classic"
    const val DEFAULT_OUTFIT_ID = "outfit_street"
    const val DEFAULT_EMOTE_ID = "emote_salute"
    const val DEFAULT_WEAPON_SKIN_ID = "std_matte"
    const val ADMIN_EMAIL = "majedbhuya@gmail.com"
    const val BR_RANK_PLAYER_COUNT = 20
    const val NAME_CHANGE_COOLDOWN_DAYS = 7L
    const val NAME_CHANGE_COOLDOWN_MS = 7L * 24L * 60L * 60L * 1000L

    // Characters — buy with COINS
    val agentSkins: List<AgentSkin> = listOf(
        AgentSkin(
            id = "ranger_classic",
            nameEn = "Arif",
            nameBn = "আরিফ",
            price = 0,
            rarity = "STANDARD",
            bodyHex = 0xFF2563EB,
            vestHex = 0xFF1E293B,
            helmetHex = 0xFF1D4ED8,
            visorHex = 0xFFFFB800,
            accentHex = 0xFF38BDF8,
            skinToneHex = 0xFFE0A980,
            hairHex = 0xFF1C1917,
            perkEn = "+5% Sprint Speed",
            perkBn = "+৫% দৌড়ের গতি",
            speedBonus = 0.05f
        ),
        AgentSkin(
            id = "sundarban_ghost",
            nameEn = "Nila",
            nameBn = "নীলা",
            price = 400,
            rarity = "RARE",
            bodyHex = 0xFF059669,
            vestHex = 0xFF064E3B,
            helmetHex = 0xFF047857,
            visorHex = 0xFFA3E635,
            accentHex = 0xFF34D399,
            skinToneHex = 0xFFEDBA96,
            hairHex = 0xFF3B1F2B,
            perkEn = "+15 Max HP",
            perkBn = "+১৫ সর্বোচ্চ HP",
            bonusHp = 15f
        ),
        AgentSkin(
            id = "padma_phantom",
            nameEn = "Kabir",
            nameBn = "কবির",
            price = 650,
            rarity = "RARE",
            bodyHex = 0xFF0284C7,
            vestHex = 0xFF0C4A6E,
            helmetHex = 0xFF0369A1,
            visorHex = 0xFF67E8F9,
            accentHex = 0xFF38BDF8,
            skinToneHex = 0xFFD99B72,
            hairHex = 0xFF0F172A,
            perkEn = "20% Faster Reload",
            perkBn = "২০% দ্রুত রিলোড",
            reloadFactor = 0.8f
        ),
        AgentSkin(
            id = "bengal_striker",
            nameEn = "Sadia",
            nameBn = "সাদিয়া",
            price = 900,
            rarity = "EPIC",
            bodyHex = 0xFFEA580C,
            vestHex = 0xFF431407,
            helmetHex = 0xFFC2410C,
            visorHex = 0xFFFFD54F,
            accentHex = 0xFFFFB800,
            skinToneHex = 0xFFE6AC83,
            hairHex = 0xFF451A03,
            perkEn = "+25 Starter Armor",
            perkBn = "+২৫ শুরুর আর্মার",
            starterArmor = 25f
        ),
        AgentSkin(
            id = "monsoon_shadow",
            nameEn = "Rafiq",
            nameBn = "রফিক",
            price = 1200,
            rarity = "EPIC",
            bodyHex = 0xFF7C3AED,
            vestHex = 0xFF2E1065,
            helmetHex = 0xFF5B21B6,
            visorHex = 0xFF22D3EE,
            accentHex = 0xFFC084FC,
            skinToneHex = 0xFFCA8E66,
            hairHex = 0xFF18181B,
            perkEn = "+10% Speed & Reload",
            perkBn = "+১০% গতি ও রিলোড",
            speedBonus = 0.10f,
            reloadFactor = 0.9f
        ),
        AgentSkin(
            id = "golden_hero_71",
            nameEn = "Legend 71",
            nameBn = "লিজেন্ড ৭১",
            price = 2000,
            rarity = "LEGENDARY",
            bodyHex = 0xFFD97706,
            vestHex = 0xFF78350F,
            helmetHex = 0xFFB45309,
            visorHex = 0xFFFFF0A6,
            accentHex = 0xFFFFD54F,
            skinToneHex = 0xFFE2A87E,
            hairHex = 0xFF292524,
            perkEn = "+15 HP & +8% Speed",
            perkBn = "+১৫ HP ও +৮% গতি",
            bonusHp = 15f,
            speedBonus = 0.08f
        )
    )

    // Outfits (জামাকাপড়) — buy with GEMS in Store
    val outfits: List<OutfitDef> = listOf(
        OutfitDef(
            id = "outfit_street",
            nameEn = "Street Jacket",
            nameBn = "স্ট্রিট জ্যাকেট",
            priceGems = 0,
            rarity = "STANDARD",
            topHex = 0xFF2563EB,
            pantsHex = 0xFF1E293B,
            trimHex = 0xFFFFFFFF,
            shoeHex = 0xFF0F172A,
            badgeHex = 0xFF38BDF8
        ),
        OutfitDef(
            id = "outfit_crimson_hood",
            nameEn = "Crimson Hoodie",
            nameBn = "ক্রিমসন হুডি",
            priceGems = 60,
            rarity = "RARE",
            topHex = 0xFFDC2626,
            pantsHex = 0xFF111827,
            trimHex = 0xFFFFD54F,
            shoeHex = 0xFFEF4444,
            badgeHex = 0xFFFCA5A5
        ),
        OutfitDef(
            id = "outfit_cyber_jacket",
            nameEn = "Neon Cyber Coat",
            nameBn = "নিয়ন সাইবার কোট",
            priceGems = 100,
            rarity = "EPIC",
            topHex = 0xFF0891B2,
            pantsHex = 0xFF0F172A,
            trimHex = 0xFF22D3EE,
            shoeHex = 0xFF06B6D4,
            badgeHex = 0xFF67E8F9
        ),
        OutfitDef(
            id = "outfit_cobra_vest",
            nameEn = "Cobra Battle Set",
            nameBn = "কোবরা ব্যাটল সেট",
            priceGems = 150,
            rarity = "EPIC",
            topHex = 0xFF7C3AED,
            pantsHex = 0xFF1E1B4B,
            trimHex = 0xFFFACC15,
            shoeHex = 0xFF6D28D9,
            badgeHex = 0xFFE879F9
        ),
        OutfitDef(
            id = "outfit_royal_sherwani",
            nameEn = "Royal Gold Bundle",
            nameBn = "রয়্যাল গোল্ড বান্ডেল",
            priceGems = 220,
            rarity = "LEGENDARY",
            topHex = 0xFFF59E0B,
            pantsHex = 0xFF451A03,
            trimHex = 0xFFFEF08A,
            shoeHex = 0xFFB45309,
            badgeHex = 0xFFFFFBEB
        )
    )

    // Emotes — buy with GEMS in Store
    val emotes: List<EmoteDef> = listOf(
        EmoteDef("emote_salute", "Victory Salute", "স্যালুট", 0, "STANDARD", 0xFF38BDF8, "🫡"),
        EmoteDef("emote_wave", "Friendly Wave", "হাত নাড়া", 40, "RARE", 0xFF34D399, "👋"),
        EmoteDef("emote_dance", "Booyah Dance", "বুইয়া ডান্স", 80, "EPIC", 0xFFFF6B00, "🕺"),
        EmoteDef("emote_flex", "Champion Flex", "চ্যাম্পিয়ন ফ্লেক্স", 120, "EPIC", 0xFFA855F7, "💪"),
        EmoteDef("emote_crown", "King Crown", "রাজকীয় মুকুট", 180, "LEGENDARY", 0xFFFFB800, "👑")
    )

    val weaponSkins: List<WeaponSkin> = listOf(
        WeaponSkin("std_matte", "Gunmetal Matte", "গানমেটাল ম্যাট", 0, 0xFF334155, 0xFF94A3B8),
        WeaponSkin("delta_camo", "Jungle Emerald", "জাঙ্গল এমেরাল্ড", 250, 0xFF059669, 0xFF34D399, 0xFF34D399),
        WeaponSkin("hazard_orange", "Flame Dragon", "ফ্লেম ড্রাগন", 400, 0xFFEA580C, 0xFFFFD54F, 0xFFFF6B00),
        WeaponSkin("arctic_steel", "Sky Titanium", "স্কাই টাইটানিয়াম", 600, 0xFF0284C7, 0xFF67E8F9, 0xFF7DD3FC),
        WeaponSkin("royal_gold", "Champion Gold", "চ্যাম্পিয়ন গোল্ড", 1100, 0xFFD97706, 0xFFFFF0A6, 0xFFFFE082)
    )

    val missions: List<MissionDef> = listOf(
        MissionDef("d_play_1", "Play 1 BR Rank Match", "১টি BR Rank ম্যাচ খেলুন", true, MissionMetric.DAILY_MATCHES, 1, 100, 15, 120),
        MissionDef("d_kills_3", "Eliminate 3 Players", "৩ জন প্লেয়ারকে হারান", true, MissionMetric.DAILY_KILLS, 3, 180, 25, 200),
        MissionDef("d_dmg_500", "Deal 500 Total Damage", "মোট ৫০০ ড্যামেজ দিন", true, MissionMetric.DAILY_DAMAGE, 500, 220, 20, 240),
        MissionDef("d_top10_1", "Finish in Top 5", "শীর্ষ ৫-এ শেষ করুন", true, MissionMetric.DAILY_TOP_TEN, 1, 260, 35, 280),
        MissionDef("a_kills_15", "Marksman: 15 Kills", "মার্কসম্যান: ১৫ কিল", false, MissionMetric.TOTAL_KILLS, 15, 350, 40, 400),
        MissionDef("a_matches_5", "Survivor: 5 Matches", "সারভাইভার: ৫ ম্যাচ", false, MissionMetric.TOTAL_MATCHES, 5, 300, 30, 350),
        MissionDef("a_dmg_3000", "Striker: 3,000 Damage", "স্ট্রাইকার: ৩,০০০ ড্যামেজ", false, MissionMetric.TOTAL_DAMAGE, 3000, 450, 50, 500),
        MissionDef("a_win_1", "First Booyah: #1 Win", "প্রথম জয়: #১ স্থান", false, MissionMetric.TOTAL_WINS, 1, 600, 100, 650)
    )

    fun skinById(id: String): AgentSkin = agentSkins.firstOrNull { it.id == id } ?: agentSkins.first()
    fun outfitById(id: String): OutfitDef = outfits.firstOrNull { it.id == id } ?: outfits.first()
    fun emoteById(id: String): EmoteDef = emotes.firstOrNull { it.id == id } ?: emotes.first()
    fun weaponSkinById(id: String): WeaponSkin = weaponSkins.firstOrNull { it.id == id } ?: weaponSkins.first()

    fun rankTierFor(rp: Long): RankTier {
        var result = RankTier.BRONZE
        for (tier in RankTier.entries) {
            if (rp >= tier.minRp) result = tier
        }
        return result
    }

    fun shortUidFrom(firebaseUid: String): String {
        val hash = firebaseUid.fold(71L) { acc, ch -> (acc * 31L + ch.code) and 0x7FFFFFFFL }
        val num = 10_000_000L + (hash % 89_999_999L)
        return num.toString()
    }

    fun levelFromXp(xp: Long): Int {
        var lvl = 1
        var threshold = 0L
        while (lvl < 500) {
            val next = threshold + 250L + (lvl - 1) * 75L
            if (xp < next) break
            threshold = next
            lvl++
        }
        return lvl
    }

    fun xpBoundsForLevel(level: Int): Pair<Long, Long> {
        var threshold = 0L
        for (l in 1 until level) {
            threshold += 250L + (l - 1) * 75L
        }
        val next = threshold + 250L + (level - 1) * 75L
        return threshold to next
    }
}
