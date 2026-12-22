package com.example.game

import com.example.data.WeaponId
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

object MapGenerator {

    fun generate(seed: Long = System.currentTimeMillis()): WorldMap {
        val rng = Random(seed)
        val w = WORLD_SIZE
        val h = WORLD_SIZE
        val riverHalfW = 102f
        val beachTopY = h - 410f

        // Gently winding Padma River crossing west-to-east across the center delta
        val riverPoints = (0..24).map { i ->
            val x = (w / 24f) * i
            val y = h * 0.48f + sin(i * 0.45).toFloat() * 145f - (i - 12) * 10f
            RiverPoint(x, y)
        }

        val tempMap = WorldMap(
            width = w, height = h, riverCenter = riverPoints, riverHalfWidth = riverHalfW,
            bridges = emptyList(), roads = emptyList(), buildings = emptyList(),
            obstacles = emptyList(), grassTufts = emptyList(), zoneLabels = emptyList(),
            beachTopY = beachTopY, zoneRects = emptyList()
        )

        // 3 Tactical Steel Truss Bridges spanning the river
        val bridgeXs = listOf(w * 0.23f, w * 0.50f, w * 0.77f)
        val bridges = bridgeXs.map { bx ->
            val ry = tempMap.riverYAt(bx)
            Bridge(
                rect = RectF(bx - 62f, ry - riverHalfW - 44f, bx + 62f, ry + riverHalfW + 44f),
                horizontal = false
            )
        }

        // Major Zone regions
        val zoneRects = listOf(
            RectF(140f, 140f, 1180f, 1180f) to ZoneType.MODERN_CITY,
            RectF(2120f, 140f, 3260f, 1180f) to ZoneType.MILITARY_BASE,
            RectF(1220f, 200f, 2080f, 1080f) to ZoneType.SMALL_VILLAGE,
            RectF(140f, 1820f, 1120f, beachTopY - 20f) to ZoneType.FOREST,
            RectF(1180f, 1820f, 2120f, beachTopY - 20f) to ZoneType.OPEN_FIELDS,
            RectF(2180f, 1780f, 2760f, 2420f) to ZoneType.WAREHOUSES,
            RectF(2760f, 1780f, 3260f, beachTopY - 20f) to ZoneType.INDUSTRIAL,
            RectF(2180f, 2440f, 2760f, beachTopY - 20f) to ZoneType.SMALL_VILLAGE
        )

        val zoneLabels = listOf(
            ZoneLabel(660f, 660f, ZoneType.MODERN_CITY),
            ZoneLabel(1650f, 620f, ZoneType.SMALL_VILLAGE),
            ZoneLabel(2690f, 660f, ZoneType.MILITARY_BASE),
            ZoneLabel(620f, 2380f, ZoneType.FOREST),
            ZoneLabel(1650f, 2380f, ZoneType.OPEN_FIELDS),
            ZoneLabel(2470f, 2100f, ZoneType.WAREHOUSES),
            ZoneLabel(3010f, 2340f, ZoneType.INDUSTRIAL),
            ZoneLabel(1650f, beachTopY + 145f, ZoneType.BEACH),
            ZoneLabel(w * 0.37f, tempMap.riverYAt(w * 0.37f), ZoneType.RIVER)
        )

        // Roads connecting bridges, city, base, warehouses, beach
        val roads = buildList {
            add(RoadSegment(180f, 760f, 3200f, 760f, 68f, isPaved = true))
            add(RoadSegment(260f, 2260f, 3180f, 2260f, 58f, isPaved = false))
            for (bx in bridgeXs) {
                add(RoadSegment(bx, 180f, bx, beachTopY + 40f, 64f, isPaved = true))
            }
            add(RoadSegment(640f, 240f, 640f, 1200f, 62f, isPaved = true))
            add(RoadSegment(2560f, 240f, 2560f, 1180f, 54f, isPaved = true))
            add(RoadSegment(2470f, 1820f, 2470f, beachTopY, 56f, isPaved = true))
        }

        // Buildings with real wall segments & wide open doorways
        val buildings = mutableListOf<Building>()

        // Modern City (NW) — Concrete high-rise blocks
        buildings += createBuilding(280f, 260f, 260f, 180f, 0xFF334155, 0xFF1E293B, ZoneType.MODERN_CITY, doorSide = 2, secondDoor = 1)
        buildings += createBuilding(860f, 270f, 240f, 200f, 0xFF3B4A5E, 0xFF212C3C, ZoneType.MODERN_CITY, doorSide = 2, secondDoor = 3)
        buildings += createBuilding(290f, 880f, 230f, 175f, 0xFF2F3E50, 0xFF1C2634, ZoneType.MODERN_CITY, doorSide = 0, secondDoor = 1)
        buildings += createBuilding(880f, 880f, 220f, 180f, 0xFF404E63, 0xFF243144, ZoneType.MODERN_CITY, doorSide = 0, secondDoor = 3)

        // North Delta Village — Warm terracotta & tin huts
        buildings += createBuilding(1340f, 310f, 155f, 125f, 0xFF7A3E2E, 0xFF4A3D31, ZoneType.SMALL_VILLAGE, doorSide = 2)
        buildings += createBuilding(1800f, 360f, 165f, 130f, 0xFF6B5344, 0xFF4A3D31, ZoneType.SMALL_VILLAGE, doorSide = 2)
        buildings += createBuilding(1400f, 890f, 150f, 120f, 0xFF5D6D7E, 0xFF4A3D31, ZoneType.SMALL_VILLAGE, doorSide = 0)
        buildings += createBuilding(1840f, 900f, 155f, 120f, 0xFF834736, 0xFF4A3D31, ZoneType.SMALL_VILLAGE, doorSide = 0)

        // Military Base (NE) — Barracks & Command Bunker
        buildings += createBuilding(2220f, 280f, 240f, 165f, 0xFF4A5344, 0xFF2D332B, ZoneType.MILITARY_BASE, doorSide = 2, secondDoor = 1)
        buildings += createBuilding(2770f, 270f, 300f, 195f, 0xFF3E4A3C, 0xFF283027, ZoneType.MILITARY_BASE, doorSide = 2, secondDoor = 3)
        buildings += createBuilding(2250f, 880f, 220f, 155f, 0xFF525A48, 0xFF2F352C, ZoneType.MILITARY_BASE, doorSide = 0, secondDoor = 1)
        buildings += createBuilding(2820f, 880f, 260f, 165f, 0xFF475041, 0xFF2C3229, ZoneType.MILITARY_BASE, doorSide = 0, secondDoor = 3)

        // Warehouses (Center-E)
        buildings += createBuilding(2230f, 1870f, 210f, 175f, 0xFF475569, 0xFF28303B, ZoneType.WAREHOUSES, doorSide = 2, secondDoor = 0)
        buildings += createBuilding(2485f, 1870f, 215f, 175f, 0xFF525C68, 0xFF2B333D, ZoneType.WAREHOUSES, doorSide = 2, secondDoor = 0)
        buildings += createBuilding(2250f, 2320f, 180f, 140f, 0xFF64748B, 0xFF2D3540, ZoneType.WAREHOUSES, doorSide = 0)

        // South Delta Village
        buildings += createBuilding(2270f, 2590f, 155f, 125f, 0xFF7D4533, 0xFF4A3D31, ZoneType.SMALL_VILLAGE, doorSide = 0)
        buildings += createBuilding(2510f, 2680f, 160f, 130f, 0xFF5B6D7A, 0xFF463B30, ZoneType.SMALL_VILLAGE, doorSide = 3)

        // Industrial Area (E)
        buildings += createBuilding(2860f, 1880f, 260f, 180f, 0xFF3F4650, 0xFF262B31, ZoneType.INDUSTRIAL, doorSide = 2, secondDoor = 3)
        buildings += createBuilding(2870f, 2450f, 245f, 175f, 0xFF49505C, 0xFF272C33, ZoneType.INDUSTRIAL, doorSide = 0, secondDoor = 3)

        // Small outpost cabin in Open Fields & Forest ranger hut
        buildings += createBuilding(1580f, 2440f, 160f, 130f, 0xFF6E5A46, 0xFF3E352B, ZoneType.OPEN_FIELDS, doorSide = 0, secondDoor = 2)
        buildings += createBuilding(510f, 2150f, 155f, 130f, 0xFF3B523E, 0xFF2E3529, ZoneType.FOREST, doorSide = 2, secondDoor = 1)

        // Obstacles (trees, rocks, containers, fuel tanks, watchtowers)
        val obstacles = mutableListOf<Obstacle>()

        // Industrial tanks & containers
        obstacles += Obstacle(2940f, 2180f, 44f, ObstacleKind.FUEL_TANK)
        obstacles += Obstacle(3060f, 2180f, 44f, ObstacleKind.FUEL_TANK)
        obstacles += Obstacle(2940f, 2750f, 38f, ObstacleKind.FUEL_TANK)
        obstacles += Obstacle(2340f, 2140f, 24f, ObstacleKind.CONTAINER_ORANGE, isRect = true, halfW = 54f, halfH = 22f)
        obstacles += Obstacle(2600f, 2140f, 24f, ObstacleKind.CONTAINER_BLUE, isRect = true, halfW = 54f, halfH = 22f)
        obstacles += Obstacle(2850f, 2320f, 24f, ObstacleKind.CONTAINER_GREEN, isRect = true, halfW = 52f, halfH = 22f)
        obstacles += Obstacle(2680f, 520f, 24f, ObstacleKind.CONTAINER_GREEN, isRect = true, halfW = 54f, halfH = 22f)
        obstacles += Obstacle(2400f, 650f, 24f, ObstacleKind.CONTAINER_ORANGE, isRect = true, halfW = 50f, halfH = 22f)

        // Military watchtowers
        obstacles += Obstacle(2170f, 230f, 30f, ObstacleKind.WATCHTOWER)
        obstacles += Obstacle(3160f, 230f, 30f, ObstacleKind.WATCHTOWER)
        obstacles += Obstacle(3160f, 1110f, 30f, ObstacleKind.WATCHTOWER)

        fun isClearForProp(x: Float, y: Float, pad: Float): Boolean {
            if (x < 90f || x > w - 90f || y < 90f || y > h - 140f) return false
            if (abs(y - tempMap.riverYAt(x)) < riverHalfW + 38f) return false
            if (bridges.any { it.rect.contains(x, y) }) return false
            if (buildings.any {
                x in (it.rect.left - pad)..(it.rect.right + pad) &&
                    y in (it.rect.top - pad)..(it.rect.bottom + pad)
            }) return false
            if (obstacles.any { hypotDist(it.x - x, it.y - y) < it.radius + pad }) return false
            return true
        }

        // Dense Sundarban Forest trees
        var tries = 0
        var placedTrees = 0
        while (placedTrees < 95 && tries < 900) {
            tries++
            val tx = rng.nextFloat() * 980f + 130f
            val ty = rng.nextFloat() * (beachTopY - 1900f) + 1840f
            if (isClearForProp(tx, ty, 38f)) {
                obstacles += Obstacle(tx, ty, 24f + rng.nextFloat() * 12f, ObstacleKind.TREE)
                placedTrees++
            }
        }

        // Scattered island trees (villages, riverbanks, fields)
        tries = 0
        var extraTrees = 0
        while (extraTrees < 110 && tries < 900) {
            tries++
            val tx = rng.nextFloat() * (w - 220f) + 110f
            val ty = rng.nextFloat() * (beachTopY - 180f) + 120f
            val inIndustrial = tx > 2180f && ty > 1780f && ty < 2450f
            val inMilBase = tx > 2140f && ty < 1140f
            if (!inIndustrial && !inMilBase && isClearForProp(tx, ty, 44f)) {
                obstacles += Obstacle(tx, ty, 20f + rng.nextFloat() * 11f, ObstacleKind.TREE)
                extraTrees++
            }
        }

        // Tactical rocks & hay bales in open fields & beach
        for (i in 0 until 65) {
            val rx = rng.nextFloat() * (w - 240f) + 120f
            val ry = rng.nextFloat() * (h - 320f) + 120f
            if (isClearForProp(rx, ry, 34f)) {
                val isHay = ry in 1860f..2860f && rx in 1200f..2100f && rng.nextFloat() < 0.48f
                obstacles += Obstacle(
                    rx, ry,
                    radius = if (isHay) 21f else 18f + rng.nextFloat() * 14f,
                    kind = if (isHay) ObstacleKind.HAY_BALE else ObstacleKind.ROCK,
                    rotation = rng.nextFloat() * 360f
                )
            }
        }

        // Swaying grass tufts for lush delta texture
        val grassTufts = buildList {
            repeat(280) {
                val gx = rng.nextFloat() * (w - 160f) + 80f
                val gy = rng.nextFloat() * (beachTopY - 120f) + 60f
                if (abs(gy - tempMap.riverYAt(gx)) > riverHalfW + 18f) {
                    add(GrassTuft(gx, gy, 7f + rng.nextFloat() * 7f, rng.nextFloat() * 6.28f))
                }
            }
        }

        return WorldMap(
            width = w,
            height = h,
            riverCenter = riverPoints,
            riverHalfWidth = riverHalfW,
            bridges = bridges,
            roads = roads,
            buildings = buildings,
            obstacles = obstacles,
            grassTufts = grassTufts,
            zoneLabels = zoneLabels,
            beachTopY = beachTopY,
            zoneRects = zoneRects
        )
    }

    private fun createBuilding(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        roofColor: Long,
        floorColor: Long,
        zone: ZoneType,
        doorSide: Int, // 0=top, 1=right, 2=bottom, 3=left
        secondDoor: Int = -1
    ): Building {
        val t = 14f
        val doorW = 62f
        val walls = mutableListOf<RectF>()
        // Top wall
        if (doorSide == 0 || secondDoor == 0) {
            val leftW = (w - doorW) * 0.5f
            walls += RectF(x, y, x + leftW, y + t)
            walls += RectF(x + leftW + doorW, y, x + w, y + t)
        } else {
            walls += RectF(x, y, x + w, y + t)
        }
        // Bottom wall
        if (doorSide == 2 || secondDoor == 2) {
            val leftW = (w - doorW) * 0.5f
            walls += RectF(x, y + h - t, x + leftW, y + h)
            walls += RectF(x + leftW + doorW, y + h - t, x + w, y + h)
        } else {
            walls += RectF(x, y + h - t, x + w, y + h)
        }
        // Left wall
        if (doorSide == 3 || secondDoor == 3) {
            val topH = (h - doorW) * 0.5f
            walls += RectF(x, y, x + t, y + topH)
            walls += RectF(x, y + topH + doorW, x + t, y + h)
        } else {
            walls += RectF(x, y, x + t, y + h)
        }
        // Right wall
        if (doorSide == 1 || secondDoor == 1) {
            val topH = (h - doorW) * 0.5f
            walls += RectF(x + w - t, y, x + w, y + topH)
            walls += RectF(x + w - t, y + topH + doorW, x + w, y + h)
        } else {
            walls += RectF(x + w - t, y, x + w, y + h)
        }

        return Building(
            rect = RectF(x, y, x + w, y + h),
            walls = walls,
            roofColor = roofColor,
            floorColor = floorColor,
            zone = zone
        )
    }

    fun generateLoot(map: WorldMap, seed: Long = System.currentTimeMillis() + 99): Pair<List<LootItem>, List<SupplyCrate>> {
        val rng = Random(seed)
        val loot = mutableListOf<LootItem>()
        val crates = mutableListOf<SupplyCrate>()
        var lootId = 1
        var crateId = 1

        // High-value loot inside buildings
        for (b in map.buildings) {
            val cx = b.rect.centerX
            val cy = b.rect.centerY
            val weaponPool = when (b.zone) {
                ZoneType.MILITARY_BASE -> listOf(WeaponId.A71_RIFLE, WeaponId.PADMA_SNIPER, WeaponId.BENGAL_SMG, WeaponId.SUNDARBAN_SHOTGUN)
                ZoneType.MODERN_CITY -> listOf(WeaponId.A71_RIFLE, WeaponId.BENGAL_SMG, WeaponId.SUNDARBAN_SHOTGUN)
                else -> WeaponId.entries.filter { !it.isSidearm }
            }
            loot += LootItem(lootId++, cx - 28f, cy - 12f, LootKind.WEAPON, weapon = weaponPool.random(rng))
            loot += LootItem(lootId++, cx + 26f, cy + 10f, LootKind.AMMO, amount = 35)
            val roll = rng.nextFloat()
            val utility = when {
                roll < 0.34f -> LootKind.MEDKIT
                roll < 0.56f -> LootKind.ARMOR_LV2
                roll < 0.72f -> LootKind.ARMOR_LV3
                roll < 0.86f -> LootKind.BACKPACK
                else -> LootKind.ARMOR_LV1
            }
            loot += LootItem(lootId++, cx, cy - 28f, utility)

            if (b.zone == ZoneType.MILITARY_BASE || b.zone == ZoneType.WAREHOUSES || rng.nextFloat() < 0.32f) {
                crates += SupplyCrate(
                    id = crateId++,
                    x = cx + rng.nextFloat() * 40f - 20f,
                    y = cy + rng.nextFloat() * 24f + 16f,
                    tier = if (b.zone == ZoneType.MILITARY_BASE) 3 else 2,
                    sparklePhase = rng.nextFloat() * 6.28f
                )
            }
        }

        // Open world floor loot & field supply drops
        repeat(90) {
            val lx = rng.nextFloat() * (map.width - 280f) + 140f
            val ly = rng.nextFloat() * (map.height - 320f) + 140f
            if (!map.isInWater(lx, ly)) {
                val r = rng.nextFloat()
                val item = when {
                    r < 0.28f -> LootItem(lootId++, lx, ly, LootKind.WEAPON, weapon = WeaponId.entries.filter { !it.isSidearm }.random(rng))
                    r < 0.50f -> LootItem(lootId++, lx, ly, LootKind.AMMO, amount = 30)
                    r < 0.66f -> LootItem(lootId++, lx, ly, LootKind.MEDKIT)
                    r < 0.80f -> LootItem(lootId++, lx, ly, LootKind.ARMOR_LV1)
                    r < 0.90f -> LootItem(lootId++, lx, ly, LootKind.ARMOR_LV2)
                    else -> LootItem(lootId++, lx, ly, LootKind.BACKPACK)
                }
                loot += item
            }
        }

        // Extra glittering supply crates near bridges & landmarks
        repeat(8) { idx ->
            val bx = map.bridges[idx % map.bridges.size].rect.centerX + (rng.nextFloat() * 260f - 130f)
            val by = if (idx % 2 == 0) map.riverYAt(bx) - 180f else map.riverYAt(bx) + 180f
            crates += SupplyCrate(
                id = crateId++,
                x = bx.coerceIn(180f, map.width - 180f),
                y = by.coerceIn(180f, map.height - 260f),
                tier = 3,
                sparklePhase = rng.nextFloat() * 6.28f
            )
        }

        return loot to crates
    }

    private fun hypotDist(dx: Float, dy: Float): Float = kotlin.math.sqrt(dx * dx + dy * dy)
}
