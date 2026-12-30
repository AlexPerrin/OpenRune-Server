package org.rsmod.content.skills.fishing.pack

import dev.openrune.definition.dbtables.dbTable
import dev.openrune.definition.util.VarType

object FishingTable {
    const val COL_FISH = 0
    const val COL_SPOT = 1
    const val COL_METHOD = 2
    const val COL_LEVEL = 3
    const val COL_XP = 4
    const val COL_LOW = 5
    const val COL_HIGH = 6
    const val COL_STR_XP = 7
    const val COL_AGI_XP = 8
    const val COL_COUNT = 9
    const val COL_STR_REQ = 10
    const val COL_AGI_REQ = 11
    const val COL_LOOT_SOURCE = 12
    const val COL_BIG_FISH = 13
    const val COL_BIG_FISH_RATE = 14
    const val COL_MESSAGE = 15
    const val COL_COUNT_LEVELS = 16
    const val COL_RAW_FISH = 17
    const val COL_CATCH_ANIM = 18
    const val COL_CATCH_ANIM_ALT = 19

    fun fishingSpot() = dbTable("dbtable.fishing_spot", serverOnly = true) {
        column("fish", COL_FISH, VarType.OBJ)
        column("spot", COL_SPOT, VarType.INT)
        column("method", COL_METHOD, VarType.INT)
        column("level", COL_LEVEL, VarType.INT)
        column("xp", COL_XP, VarType.INT)
        column("low", COL_LOW, VarType.INT)
        column("high", COL_HIGH, VarType.INT)
        column("str_xp", COL_STR_XP, VarType.INT)
        column("agi_xp", COL_AGI_XP, VarType.INT)
        column("count", COL_COUNT, VarType.INT)
        column("str_req", COL_STR_REQ, VarType.INT)
        column("agi_req", COL_AGI_REQ, VarType.INT)
        column("loot_source", COL_LOOT_SOURCE, VarType.INT)
        column("big_fish", COL_BIG_FISH, VarType.OBJ)
        column("big_fish_rate", COL_BIG_FISH_RATE, VarType.INT)
        column("message", COL_MESSAGE, VarType.STRING)
        column("count_levels", COL_COUNT_LEVELS, VarType.INT)
        column("raw_fish", COL_RAW_FISH, VarType.BOOLEAN)
        column("catch_anim", COL_CATCH_ANIM, VarType.STRING)
        column("catch_anim_alt", COL_CATCH_ANIM_ALT, VarType.STRING)

        fun fish(
            name: String,
            obj: String,
            spot: Int,
            method: Int,
            level: Int,
            xp10: Int,
            low: Int,
            high: Int,
            message: String,
            strXp10: Int = 0,
            agiXp10: Int = 0,
            count: Int = 1,
            strReq: Int = 0,
            agiReq: Int = 0,
            bigFish: String? = null,
            bigFishRate: Int? = null,
            countLevels: Int? = null,
            rawFish: Boolean = true,
            catchAnim: String? = null,
            catchAnimAlt: String? = null,
            lootSource: Int? = null,
        ) =
            row(name) {
                columnRSCM(COL_FISH, obj)
                column(COL_SPOT, spot)
                column(COL_METHOD, method)
                column(COL_LEVEL, level)
                column(COL_XP, xp10)
                column(COL_LOW, low)
                column(COL_HIGH, high)
                column(COL_STR_XP, strXp10)
                column(COL_AGI_XP, agiXp10)
                column(COL_COUNT, count)
                column(COL_STR_REQ, strReq)
                column(COL_AGI_REQ, agiReq)
                if (lootSource != null) column(COL_LOOT_SOURCE, lootSource)
                bigFish?.let { columnRSCM(COL_BIG_FISH, it) }
                bigFishRate?.let { column(COL_BIG_FISH_RATE, it) }
                column(COL_MESSAGE, message)
                if (countLevels != null) column(COL_COUNT_LEVELS, countLevels)
                column(COL_RAW_FISH, rawFish)
                if (catchAnim != null) column(COL_CATCH_ANIM, catchAnim)
                if (catchAnimAlt != null) column(COL_CATCH_ANIM_ALT, catchAnimAlt)
            }

        fish("dbrow.fishing_raw_shrimps", "obj.raw_shrimp", 0, 0, 1, 100, 48, 256, "You catch some raw shrimps.", lootSource = 82)
        fish("dbrow.fishing_raw_anchovies", "obj.raw_anchovies", 0, 0, 15, 400, 24, 128, "You catch some raw anchovies.", lootSource = 82)
        fish("dbrow.fishing_raw_sardine", "obj.raw_sardine", 0, 1, 5, 200, 32, 192, "You catch a raw sardine.", lootSource = 83)
        fish("dbrow.fishing_raw_herring", "obj.raw_herring", 0, 1, 10, 300, 24, 128, "You catch a raw herring.", lootSource = 83)
        fish("dbrow.fishing_raw_trout", "obj.raw_trout", 1, 2, 20, 500, 32, 192, "You catch a raw trout", lootSource = 84)
        fish("dbrow.fishing_raw_salmon", "obj.raw_salmon", 1, 2, 30, 700, 16, 96, "You catch a raw salmon", lootSource = 84)
        fish("dbrow.fishing_raw_pike", "obj.raw_pike", 1, 1, 25, 600, 16, 96, "You catch a pike.", lootSource = 85)
        fish("dbrow.fishing_raw_lobster", "obj.raw_lobster", 2, 3, 40, 900, 6, 95, "You catch a lobster.", lootSource = 88)
        fish("dbrow.fishing_raw_tuna", "obj.raw_tuna", 2, 4, 35, 800, 8, 64, "You catch a raw tuna.", lootSource = 89)
        fish("dbrow.fishing_raw_swordfish", "obj.raw_swordfish", 2, 4, 50, 1000, 4, 48, "You catch a raw swordfish.", bigFish = "obj.poh_trophydrop_swordfish", bigFishRate = 2500, lootSource = 89)
        fish("dbrow.fishing_raw_mackerel", "obj.raw_mackerel", 3, 5, 16, 200, 5, 65, "You catch a raw mackerel.", lootSource = 90)
        fish("dbrow.fishing_raw_cod", "obj.raw_cod", 3, 5, 23, 450, 4, 55, "You catch a raw cod.", lootSource = 90)
        fish("dbrow.fishing_raw_bass", "obj.raw_bass", 3, 5, 46, 1000, 3, 40, "You catch a raw bass.", bigFish = "obj.poh_trophydrop_bass", bigFishRate = 1000, lootSource = 90)
        fish("dbrow.fishing_raw_shark", "obj.raw_shark", 3, 4, 76, 1100, 3, 40, "You catch a shark!", bigFish = "obj.poh_trophydrop_shark", bigFishRate = 5000, lootSource = 91)
        // UNVERIFIED: the line of this catch (no recording and no wiki page has it)
        fish("dbrow.fishing_raw_monkfish", "obj.raw_monkfish", 4, 0, 62, 1200, 48, 90, "You catch a monkfish.", lootSource = 108)
        // UNVERIFIED: the line of this catch (no recording and no wiki page has it)
        fish("dbrow.fishing_raw_rainbow_fish", "obj.hunting_raw_fish_special", 1, 2, 38, 800, 8, 64, "You catch a raw rainbow fish", lootSource = 84)
        // UNVERIFIED: slimy eels have no source of their own in enum 4976, so none is sent (guess)
        fish("dbrow.fishing_raw_slimy_eel", "obj.mort_slimey_eel", 5, 1, 28, 650, 10, 80, "You catch a raw slimy eel.")
        // UNVERIFIED: enum 4976 names a cave's sources Net and Harpoon, and its spots' second option is Bait (guess)
        fish("dbrow.fishing_raw_cave_eel", "obj.raw_cave_eel", 6, 1, 38, 800, 10, 80, "You catch a raw cave eel.", lootSource = 87)
        fish("dbrow.fishing_cave_slimy_eel", "obj.mort_slimey_eel", 6, 1, 28, 800, 10, 80, "You catch a raw slimy eel.", lootSource = 87)
        // UNVERIFIED: the lines of frog spawn and swamp weed (no recording and no wiki page has them)
        fish("dbrow.fishing_cave_frog_spawn", "obj.giant_frogspawn", 6, 0, 33, 750, 16, 96, "You catch some frog spawn.", rawFish = false, lootSource = 86)
        fish("dbrow.fishing_cave_swamp_weed", "obj.dorgesh_swamp_weed", 6, 0, 33, 10, 10, 10, "You catch some swamp weed.", rawFish = false, lootSource = 86)
        fish("dbrow.fishing_raw_lava_eel", "obj.raw_lava_eel", 7, 6, 53, 300, 16, 96, "You catch a lava eel.", lootSource = 96)
        // UNVERIFIED: the line of this catch (no recording and no wiki page has it)
        fish("dbrow.fishing_raw_anglerfish", "obj.raw_anglerfish", 8, 7, 82, 1200, 3, 36, "You catch an anglerfish.", lootSource = 103)
        // UNVERIFIED: the line of this catch (no recording and no wiki page has it)
        fish("dbrow.fishing_raw_dark_crab", "obj.raw_dark_crab", 9, 8, 85, 1300, 3, 40, "You catch a dark crab.", lootSource = 92)
        // UNVERIFIED: the line of this catch (no recording and no wiki page has it)
        fish("dbrow.fishing_raw_infernal_eel", "obj.infernal_eel", 10, 6, 80, 950, 30, 93, "You catch an infernal eel.", lootSource = 107)
        fish("dbrow.fishing_raw_karambwanji", "obj.tbwt_raw_karambwanji", 11, 0, 5, 50, 100, 250, "You catch %d Karambwanji.", countLevels = 5, lootSource = 100)
        fish("dbrow.fishing_leaping_trout", "obj.brut_spawning_trout", 12, 9, 48, 500, 32, 192, "You catch a leaping trout.", 50, 50, strReq = 15, agiReq = 15, lootSource = 101)
        fish("dbrow.fishing_leaping_salmon", "obj.brut_spawning_salmon", 12, 9, 58, 700, 16, 96, "You catch a leaping salmon.", 60, 60, strReq = 30, agiReq = 30, lootSource = 101)
        fish("dbrow.fishing_leaping_sturgeon", "obj.brut_sturgeon", 12, 9, 70, 800, 8, 64, "You catch a leaping sturgeon.", 70, 70, strReq = 45, agiReq = 45, lootSource = 101)
        // UNVERIFIED: the line of this catch (no recording and no wiki page has it)
        fish("dbrow.fishing_minnow", "obj.minnow", 13, 0, 82, 261, 140, 280, "You catch %d minnows.", count = 10, lootSource = 95)
        // UNVERIFIED: enum 4976 has "Harpoon fishing (Barbarian)" and no other bare-handed source (guess)
        fish("dbrow.fishing_barehand_tuna", "obj.raw_tuna", 2, 10, 55, 800, 8, 64, "You catch a raw tuna.", 80, 0, 1, strReq = 35, catchAnim = "seq.brut_player_hand_fishing_end_tuna_1", catchAnimAlt = "seq.brut_player_hand_fishing_end_tuna_2", lootSource = 102)
        fish("dbrow.fishing_barehand_swordfish", "obj.raw_swordfish", 2, 10, 70, 1000, 4, 48, "You catch a raw swordfish.", 100, 0, 1, strReq = 50, catchAnim = "seq.brut_player_hand_fishing_end_swordfish_1", catchAnimAlt = "seq.brut_player_hand_fishing_end_swordfish_2", bigFish = "obj.poh_trophydrop_swordfish", bigFishRate = 2500, lootSource = 102)
        fish("dbrow.fishing_barehand_shark", "obj.raw_shark", 3, 10, 96, 1100, 3, 40, "You catch a shark!", 110, 0, 1, strReq = 76, catchAnim = "seq.brut_player_hand_fishing_end_shark_1", catchAnimAlt = "seq.brut_player_hand_fishing_end_shark_2", bigFish = "obj.poh_trophydrop_shark", bigFishRate = 5000, lootSource = 102)
    }
}
