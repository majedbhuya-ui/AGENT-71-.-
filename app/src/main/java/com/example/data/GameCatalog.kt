package com.example.data

import androidx.compose.ui.graphics.Color

enum class GameMode(val teamSize: Int, val displayCode: String) {
    SOLO(1, "SOLO"),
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
        title = "A71 Rifle",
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
        title = "Bengal SMG",
        titleBn = "বেঙ্গল SMG",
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
        title = "Sundarban Shotgun",
        titleBn = "সুন্দরবন শটগান",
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
        title = "Padma Sniper",
        titleBn = "পদ্মা স্নাইপার",
        category = "SR",
        damage = 72f,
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
        title = "Delta Pistol",
        titleBn = "ডেল্টা পিস্তল",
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
    val accentHex: Long
) {
    val bodyColor get() = Color(bodyHex)
    val vestColor get() = Color(vestHex)
    val helmetColor get() = Color(helmetHex)
    val visorColor get() = Color(visorHex)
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
    val rewardXp: Int
)

object GameCatalog {
    const val DEFAULT_SKIN_ID = "ranger_classic"
    const val DEFAULT_WEAPON_SKIN_ID = "std_matte"
    const val ADMIN_EMAIL = "majedbhuya@gmail.com"

    val agentSkins: List<AgentSkin> = listOf(
        AgentSkin(
            id = "ranger_classic",
            nameEn = "Delta Ranger",
            nameBn = "ডেল্টা রেঞ্জার",
            price = 0,
            rarity = "STANDARD",
            bodyHex = 0xFF283747,
            vestHex = 0xFF17202A,
            helmetHex = 0xFF1F2D3D,
            visorHex = 0xFFFF6B00,
            accentHex = 0xFF10B981
        ),
        AgentSkin(
            id = "sundarban_ghost",
            nameEn = "Sundarban Ghost",
            nameBn = "সুন্দরবন ঘোস্ট",
            price = 400,
            rarity = "RARE",
            bodyHex = 0xFF14532D,
            vestHex = 0xFF0F291E,
            helmetHex = 0xFF052E16,
            visorHex = 0xFF34D399,
            accentHex = 0xFFA3E635
        ),
        AgentSkin(
            id = "padma_phantom",
            nameEn = "Padma Phantom",
            nameBn = "পদ্মা ফ্যান্টম",
            price = 650,
            rarity = "RARE",
            bodyHex = 0xFF0C4A6E,
            vestHex = 0xFF082F49,
            helmetHex = 0xFF164E63,
            visorHex = 0xFF38BDF8,
            accentHex = 0xFF67E8F9
        ),
        AgentSkin(
            id = "bengal_striker",
            nameEn = "Bengal Striker",
            nameBn = "বেঙ্গল স্ট্রাইকার",
            price = 900,
            rarity = "EPIC",
            bodyHex = 0xFF7C2D12,
            vestHex = 0xFF1C1917,
            helmetHex = 0xFF292524,
            visorHex = 0xFFFF8833,
            accentHex = 0xFFFFB800
        ),
        AgentSkin(
            id = "monsoon_shadow",
            nameEn = "Monsoon Shadow",
            nameBn = "মনসুন শ্যাডো",
            price = 1200,
            rarity = "EPIC",
            bodyHex = 0xFF312E81,
            vestHex = 0xFF1E1B4B,
            helmetHex = 0xFF0F172A,
            visorHex = 0xFF22D3EE,
            accentHex = 0xFF818CF8
        ),
        AgentSkin(
            id = "golden_hero_71",
            nameEn = "Heritage Gold 71",
            nameBn = "হেরিটেজ গোল্ড ৭১",
            price = 2000,
            rarity = "LEGENDARY",
            bodyHex = 0xFF451A03,
            vestHex = 0xFF92400E,
            helmetHex = 0xFFB45309,
            visorHex = 0xFFFFD54F,
            accentHex = 0xFFFFB800
        )
    )

    val weaponSkins: List<WeaponSkin> = listOf(
        WeaponSkin(
            id = "std_matte",
            nameEn = "Gunmetal Matte",
            nameBn = "গানমেটাল ম্যাট",
            price = 0,
            primaryHex = 0xFF334155,
            accentHex = 0xFF94A3B8
        ),
        WeaponSkin(
            id = "delta_camo",
            nameEn = "Delta Emerald",
            nameBn = "ডেল্টা এমেরাল্ড",
            price = 250,
            primaryHex = 0xFF065F46,
            accentHex = 0xFF34D399,
            tracerTintHex = 0xFF34D399
        ),
        WeaponSkin(
            id = "hazard_orange",
            nameEn = "Hazard Orange",
            nameBn = "হ্যাজার্ড অরেঞ্জ",
            price = 400,
            primaryHex = 0xFFC2410C,
            accentHex = 0xFFFF6B00,
            tracerTintHex = 0xFFFF6B00
        ),
        WeaponSkin(
            id = "arctic_steel",
            nameEn = "River Titanium",
            nameBn = "রিভার টাইটানিয়াম",
            price = 600,
            primaryHex = 0xFF475569,
            accentHex = 0xFF38BDF8,
            tracerTintHex = 0xFF7DD3FC
        ),
        WeaponSkin(
            id = "royal_gold",
            nameEn = "Champion Gold",
            nameBn = "চ্যাম্পিয়ন গোল্ড",
            price = 1100,
            primaryHex = 0xFFB45309,
            accentHex = 0xFFFFD54F,
            tracerTintHex = 0xFFFFE082
        )
    )

    val missions: List<MissionDef> = listOf(
        MissionDef("d_play_1", "Deploy into 1 Match", "১টি ম্যাচে নামুন", true, MissionMetric.DAILY_MATCHES, 1, 100, 120),
        MissionDef("d_kills_3", "Eliminate 3 Enemies", "৩ জন শত্রু পরাজিত করুন", true, MissionMetric.DAILY_KILLS, 3, 180, 200),
        MissionDef("d_dmg_500", "Deal 500 Total Damage", "মোট ৫০০ ড্যামেজ দিন", true, MissionMetric.DAILY_DAMAGE, 500, 220, 240),
        MissionDef("d_top10_1", "Finish in Top 10", "শীর্ষ ১০-এ শেষ করুন", true, MissionMetric.DAILY_TOP_TEN, 1, 260, 280),
        MissionDef("a_kills_15", "Delta Marksman: 15 Kills", "ডেল্টা মার্কসম্যান: ১৫ কিল", false, MissionMetric.TOTAL_KILLS, 15, 350, 400),
        MissionDef("a_matches_5", "Island Veteran: 5 Matches", "অভিজ্ঞ সৈনিক: ৫ ম্যাচ", false, MissionMetric.TOTAL_MATCHES, 5, 300, 350),
        MissionDef("a_dmg_3000", "Heavy Striker: 3,000 Damage", "হেভি স্ট্রাইকার: ৩,০০০ ড্যামেজ", false, MissionMetric.TOTAL_DAMAGE, 3000, 450, 500),
        MissionDef("a_win_1", "First Victory: #1 Finish", "প্রথম জয়: #১ স্থান", false, MissionMetric.TOTAL_WINS, 1, 600, 650)
    )

    fun skinById(id: String): AgentSkin = agentSkins.firstOrNull { it.id == id } ?: agentSkins.first()
    fun weaponSkinById(id: String): WeaponSkin = weaponSkins.firstOrNull { it.id == id } ?: weaponSkins.first()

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
