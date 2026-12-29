package dev.openrune.tables.skills

import dev.openrune.definition.util.VarType
import dev.openrune.tables.production.productionTable

object Cooking {

    const val COL_BURNT = 7
    const val COL_LOW = 8
    const val COL_HIGH = 9
    const val COL_RANGE_LOW = 10
    const val COL_RANGE_HIGH = 11
    const val COL_LUMBRIDGE_LOW = 12
    const val COL_LUMBRIDGE_HIGH = 13
    const val COL_GAUNTLETS_LOW = 14
    const val COL_GAUNTLETS_HIGH = 15
    const val COL_COOK_TICKS = 16
    const val COL_SUCCESS_ARTICLE = 17
    const val COL_SUCCESS_MESSAGE = 18
    const val COL_BURN_MESSAGE = 19
    const val COL_RUMOURS = 20
    const val COL_SPIT_MEAT = 21
    const val COL_XP_EXTRA_TENTHS = 22

    const val COL_VAT_OFFSET = 7
    const val COL_BARREL_OFFSET = 8
    const val COL_KEG = 9

    fun crabCuts() = productionTable("dbtable.cooking_crab_cuts", serverOnly = true) {
        row("dbrow.cooking_cut_red_crab") {
            production {
                input("obj.red_crab")
                statReq("stat.cooking", 21)
                xp(5)
                output("obj.raw_red_crab_meat")
            }
        }
        row("dbrow.cooking_cut_blue_crab") {
            production {
                input("obj.blue_crab")
                statReq("stat.cooking", 48)
                xp(8)
                output("obj.raw_blue_crab_meat")
            }
        }
        row("dbrow.cooking_cut_rainbow_crab_a") {
            production {
                input("obj.rainbow_crab_a")
                statReq("stat.cooking", 77)
                xp(12)
                output("obj.raw_rainbow_crab_meat")
            }
        }
        row("dbrow.cooking_cut_rainbow_crab_b") {
            production {
                input("obj.rainbow_crab_b")
                statReq("stat.cooking", 77)
                xp(12)
                output("obj.raw_rainbow_crab_meat")
            }
        }
        row("dbrow.cooking_cut_rainbow_crab_c") {
            production {
                input("obj.rainbow_crab_c")
                statReq("stat.cooking", 77)
                xp(12)
                output("obj.raw_rainbow_crab_meat")
            }
        }
    }

    fun ales() = productionTable(
        "dbtable.cooking_ales",
        serverOnly = true,
        defaultCategory = "Brew",
        extraColumns = {
            column("vat_offset", COL_VAT_OFFSET, VarType.INT)
            column("barrel_offset", COL_BARREL_OFFSET, VarType.INT)
            column("keg", COL_KEG, VarType.OBJ)
        },
    ) {
        row("dbrow.ale_dwarven_stout") {
            production {
                input("obj.hammerstone_hops", 4)
                statReq("stat.cooking", 19)
                xp(215)
                output("obj.dwarven_stout")
                output("obj.mature_dwarven_stout")
            }
            column(COL_VAT_OFFSET, 4)
            column(COL_BARREL_OFFSET, 4)
            columnRSCM(COL_KEG, "obj.keg_dwarven_stout_4", "obj.keg_mature_dwarven_stout_4")
        }
        row("dbrow.ale_asgarnian_ale") {
            production {
                input("obj.hammerstone_hops", 4)
                statReq("stat.cooking", 24)
                xp(248)
                output("obj.asgarnian_ale")
                output("obj.mature_asgarnian_ale")
            }
            column(COL_VAT_OFFSET, 10)
            column(COL_BARREL_OFFSET, 6)
            columnRSCM(COL_KEG, "obj.keg_asgarnian_ale_4", "obj.keg_mature_asgarnian_ale_4")
        }
        row("dbrow.ale_greenmans_ale") {
            production {
                input("obj.hammerstone_hops", 4)
                statReq("stat.cooking", 29)
                xp(281)
                output("obj.greenmans_ale")
                output("obj.mature_greenmans_ale")
            }
            column(COL_VAT_OFFSET, 16)
            column(COL_BARREL_OFFSET, 8)
            columnRSCM(COL_KEG, "obj.keg_greenmans_ale_4", "obj.keg_mature_greenmans_ale_4")
        }
        row("dbrow.ale_wizards_mind_bomb") {
            production {
                input("obj.yanillian_hops", 4)
                statReq("stat.cooking", 34)
                xp(314)
                output("obj.wizards_mind_bomb")
                output("obj.mature_wizards_mind_bomb")
            }
            column(COL_VAT_OFFSET, 22)
            column(COL_BARREL_OFFSET, 10)
            columnRSCM(COL_KEG, "obj.keg_wizards_mind_bomb_4", "obj.keg_mature_wizards_mind_bomb_4")
        }
        row("dbrow.ale_dragon_bitter") {
            production {
                input("obj.krandorian_hops", 4)
                statReq("stat.cooking", 39)
                xp(347)
                output("obj.dragon_bitter")
                output("obj.mature_dragon_bitter")
            }
            column(COL_VAT_OFFSET, 28)
            column(COL_BARREL_OFFSET, 12)
            columnRSCM(COL_KEG, "obj.keg_dragon_bitter_4", "obj.keg_mature_dragon_bitter_4")
        }
        row("dbrow.ale_moonlight_mead") {
            production {
                input("obj.bittercap_mushroom", 4)
                statReq("stat.cooking", 44)
                xp(380)
                output("obj.moonlight_mead")
                output("obj.mature_moonlight_mead")
            }
            column(COL_VAT_OFFSET, 34)
            column(COL_BARREL_OFFSET, 14)
            columnRSCM(COL_KEG, "obj.keg_moonlight_mead_4", "obj.keg_mature_moonlight_mead_4")
        }
        row("dbrow.ale_axemans_folly") {
            production {
                input("obj.oak_roots", 1)
                statReq("stat.cooking", 49)
                xp(413)
                output("obj.axemans_folly")
                output("obj.mature_axemans_folly")
            }
            column(COL_VAT_OFFSET, 40)
            column(COL_BARREL_OFFSET, 16)
            columnRSCM(COL_KEG, "obj.keg_axemans_folly_4", "obj.keg_mature_axemans_folly_4")
        }
        row("dbrow.ale_chefs_delight") {
            production {
                input("obj.chocolate_dust", 2)
                statReq("stat.cooking", 54)
                xp(446)
                output("obj.chefs_delight")
                output("obj.mature_chefs_delight")
            }
            column(COL_VAT_OFFSET, 46)
            column(COL_BARREL_OFFSET, 18)
            columnRSCM(COL_KEG, "obj.keg_chefs_delight_4", "obj.keg_mature_chefs_delight_4")
        }
        row("dbrow.ale_slayers_respite") {
            production {
                input("obj.wildblood_hops", 4)
                statReq("stat.cooking", 59)
                xp(479)
                output("obj.slayers_respite")
                output("obj.mature_slayers_respite")
            }
            column(COL_VAT_OFFSET, 52)
            column(COL_BARREL_OFFSET, 20)
            columnRSCM(COL_KEG, "obj.keg_slayers_respite_4", "obj.keg_mature_slayers_respite_4")
        }
        row("dbrow.ale_cider") {
            production {
                input("obj.apple_mush", 4)
                statReq("stat.cooking", 14)
                xp(182)
                output("obj.cider")
                output("obj.mature_cider")
            }
            column(COL_VAT_OFFSET, 58)
            column(COL_BARREL_OFFSET, 22)
            columnRSCM(COL_KEG, "obj.keg_cider_4", "obj.keg_mature_cider_4")
        }
    }

    fun foods() = productionTable(
        "dbtable.cooking_foods",
        serverOnly = true,
        extraColumns = {
            column("burnt", COL_BURNT, VarType.OBJ)
            column("low", COL_LOW, VarType.INT)
            column("high", COL_HIGH, VarType.INT)
            column("range_low", COL_RANGE_LOW, VarType.INT)
            column("range_high", COL_RANGE_HIGH, VarType.INT)
            column("lumbridge_low", COL_LUMBRIDGE_LOW, VarType.INT)
            column("lumbridge_high", COL_LUMBRIDGE_HIGH, VarType.INT)
            column("gauntlets_low", COL_GAUNTLETS_LOW, VarType.INT)
            column("gauntlets_high", COL_GAUNTLETS_HIGH, VarType.INT)
            column("cook_ticks", COL_COOK_TICKS, VarType.INT)
            column("success_article", COL_SUCCESS_ARTICLE, VarType.STRING)
            // UNVERIFIED: the pies' and the cake's (seen: a redberry pie's)
            column("success_message", COL_SUCCESS_MESSAGE, VarType.STRING)
            column("burn_message", COL_BURN_MESSAGE, VarType.STRING)
            column("rumours", COL_RUMOURS, VarType.INT)
            column("spit_meat", COL_SPIT_MEAT, VarType.OBJ)
            column("xp_extra_tenths", COL_XP_EXTRA_TENTHS, VarType.INT)
        },
    ) {
        row("dbrow.cooking_shrimp") {
            production {
                input("obj.raw_shrimp")
                statReq("stat.cooking", 1)
                xp(30)
                output("obj.shrimp")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burnt_shrimp")
            column(COL_LOW, 128)
            column(COL_HIGH, 512)
            column(COL_LUMBRIDGE_LOW, 138)
            column(COL_LUMBRIDGE_HIGH, 532)
            column(COL_SUCCESS_ARTICLE, "some")
        }
        row("dbrow.cooking_anchovies") {
            production {
                input("obj.raw_anchovies")
                statReq("stat.cooking", 1)
                xp(30)
                output("obj.anchovies")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burntfish1")
            column(COL_LOW, 128)
            column(COL_HIGH, 512)
            column(COL_LUMBRIDGE_LOW, 138)
            column(COL_LUMBRIDGE_HIGH, 532)
            column(COL_SUCCESS_ARTICLE, "some")
        }
        row("dbrow.cooking_sardine") {
            production {
                input("obj.raw_sardine")
                statReq("stat.cooking", 1)
                xp(40)
                output("obj.sardine")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burntfish1")
            column(COL_LOW, 118)
            column(COL_HIGH, 492)
            column(COL_LUMBRIDGE_LOW, 128)
            column(COL_LUMBRIDGE_HIGH, 512)
        }
        row("dbrow.cooking_herring") {
            production {
                input("obj.raw_herring")
                statReq("stat.cooking", 5)
                xp(50)
                output("obj.herring")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burntfish2")
            column(COL_LOW, 108)
            column(COL_HIGH, 472)
            column(COL_LUMBRIDGE_LOW, 118)
            column(COL_LUMBRIDGE_HIGH, 492)
        }
        row("dbrow.cooking_mackerel") {
            production {
                input("obj.raw_mackerel")
                statReq("stat.cooking", 10)
                xp(60)
                output("obj.mackerel")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burntfish3")
            column(COL_LOW, 98)
            column(COL_HIGH, 452)
            column(COL_LUMBRIDGE_LOW, 108)
            column(COL_LUMBRIDGE_HIGH, 472)
        }
        row("dbrow.cooking_trout") {
            production {
                input("obj.raw_trout")
                statReq("stat.cooking", 15)
                xp(70)
                output("obj.trout")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burntfish3")
            column(COL_LOW, 88)
            column(COL_HIGH, 432)
            column(COL_LUMBRIDGE_LOW, 98)
            column(COL_LUMBRIDGE_HIGH, 452)
        }
        row("dbrow.cooking_cod") {
            production {
                input("obj.raw_cod")
                statReq("stat.cooking", 18)
                xp(75)
                output("obj.cod")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burntfish3")
            column(COL_LOW, 83)
            column(COL_HIGH, 422)
            column(COL_RANGE_LOW, 88)
            column(COL_RANGE_HIGH, 432)
            column(COL_LUMBRIDGE_LOW, 93)
            column(COL_LUMBRIDGE_HIGH, 442)
        }
        row("dbrow.cooking_pike") {
            production {
                input("obj.raw_pike")
                statReq("stat.cooking", 20)
                xp(80)
                output("obj.pike")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burntfish3")
            column(COL_LOW, 78)
            column(COL_HIGH, 412)
            column(COL_LUMBRIDGE_LOW, 88)
            column(COL_LUMBRIDGE_HIGH, 432)
        }
        row("dbrow.cooking_salmon") {
            production {
                input("obj.raw_salmon")
                statReq("stat.cooking", 25)
                xp(90)
                output("obj.salmon")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burntfish3")
            column(COL_LOW, 68)
            column(COL_HIGH, 392)
            column(COL_LUMBRIDGE_LOW, 78)
            column(COL_LUMBRIDGE_HIGH, 402)
        }
        row("dbrow.cooking_tuna") {
            production {
                input("obj.raw_tuna")
                statReq("stat.cooking", 30)
                xp(100)
                output("obj.tuna")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burntfish4")
            column(COL_LOW, 58)
            column(COL_HIGH, 372)
            column(COL_SUCCESS_MESSAGE, "You manage to cook a tuna.")
        }
        row("dbrow.cooking_lobster") {
            production {
                input("obj.raw_lobster")
                statReq("stat.cooking", 40)
                xp(120)
                output("obj.lobster")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burnt_lobster")
            column(COL_LOW, 38)
            column(COL_HIGH, 332)
            column(COL_GAUNTLETS_LOW, 55)
            column(COL_GAUNTLETS_HIGH, 368)
        }
        row("dbrow.cooking_bass") {
            production {
                input("obj.raw_bass")
                statReq("stat.cooking", 43)
                xp(130)
                output("obj.bass")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burntfish4")
            column(COL_LOW, 33)
            column(COL_HIGH, 312)
            column(COL_SUCCESS_MESSAGE, "You cook a bass.")
        }
        row("dbrow.cooking_swordfish") {
            production {
                input("obj.raw_swordfish")
                statReq("stat.cooking", 45)
                xp(140)
                output("obj.swordfish")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burnt_swordfish")
            column(COL_LOW, 18)
            column(COL_HIGH, 292)
            column(COL_RANGE_LOW, 30)
            column(COL_RANGE_HIGH, 310)
            column(COL_GAUNTLETS_LOW, 30)
            column(COL_GAUNTLETS_HIGH, 310)
        }
        row("dbrow.cooking_monkfish") {
            production {
                input("obj.raw_monkfish")
                statReq("stat.cooking", 62)
                xp(150)
                output("obj.monkfish")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burnt_monkfish")
            column(COL_LOW, 11)
            column(COL_HIGH, 275)
            column(COL_RANGE_LOW, 13)
            column(COL_RANGE_HIGH, 280)
            column(COL_GAUNTLETS_LOW, 24)
            column(COL_GAUNTLETS_HIGH, 290)
        }
        row("dbrow.cooking_shark") {
            production {
                input("obj.raw_shark")
                statReq("stat.cooking", 80)
                xp(210)
                output("obj.shark")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burnt_shark")
            column(COL_LOW, 1)
            column(COL_HIGH, 202)
            column(COL_RANGE_LOW, 1)
            column(COL_RANGE_HIGH, 232)
            column(COL_GAUNTLETS_LOW, 15)
            column(COL_GAUNTLETS_HIGH, 270)
        }
        row("dbrow.cooking_manta_ray") {
            production {
                input("obj.raw_mantaray")
                statReq("stat.cooking", 91)
                xp(216)
                output("obj.mantaray")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burnt_mantaray")
            column(COL_LOW, 1)
            column(COL_HIGH, 202)
            column(COL_RANGE_LOW, 1)
            column(COL_RANGE_HIGH, 222)
        }
        row("dbrow.cooking_sea_turtle") {
            production {
                input("obj.raw_seaturtle")
                statReq("stat.cooking", 82)
                xp(211)
                output("obj.seaturtle")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burnt_seaturtle")
            column(COL_LOW, 1)
            column(COL_HIGH, 202)
            column(COL_RANGE_LOW, 1)
            column(COL_RANGE_HIGH, 222)
        }
        row("dbrow.cooking_dark_crab") {
            production {
                input("obj.raw_dark_crab")
                statReq("stat.cooking", 90)
                xp(215)
                output("obj.dark_crab")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burnt_dark_crab")
            column(COL_LOW, 10)
            column(COL_HIGH, 222)
        }
        row("dbrow.cooking_anglerfish") {
            production {
                input("obj.raw_anglerfish")
                statReq("stat.cooking", 84)
                xp(230)
                output("obj.anglerfish")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burnt_anglerfish")
            column(COL_LOW, 1)
            column(COL_HIGH, 200)
            column(COL_RANGE_LOW, 1)
            column(COL_RANGE_HIGH, 220)
            column(COL_GAUNTLETS_LOW, 12)
            column(COL_GAUNTLETS_HIGH, 260)
            column(COL_SUCCESS_ARTICLE, "an")
        }
        row("dbrow.cooking_chicken") {
            production {
                input("obj.raw_chicken")
                statReq("stat.cooking", 1)
                xp(30)
                output("obj.cooked_chicken")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.burnt_chicken")
            column(COL_LOW, 128)
            column(COL_HIGH, 512)
            column(COL_LUMBRIDGE_LOW, 138)
            column(COL_LUMBRIDGE_HIGH, 532)
        }
        row("dbrow.cooking_meat") {
            production {
                input("obj.raw_beef")
                statReq("stat.cooking", 1)
                xp(30)
                output("obj.cooked_meat")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.burnt_meat")
            column(COL_LOW, 128)
            column(COL_HIGH, 512)
            column(COL_LUMBRIDGE_LOW, 138)
            column(COL_LUMBRIDGE_HIGH, 532)
            column(COL_SUCCESS_ARTICLE, "some")
        }
        row("dbrow.cooking_bear_meat") {
            production {
                input("obj.raw_bear_meat")
                statReq("stat.cooking", 1)
                xp(30)
                output("obj.cooked_meat")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.burnt_meat")
            column(COL_LOW, 128)
            column(COL_HIGH, 512)
            column(COL_LUMBRIDGE_LOW, 138)
            column(COL_LUMBRIDGE_HIGH, 532)
            column(COL_SUCCESS_ARTICLE, "some")
        }
        row("dbrow.cooking_rat_meat") {
            production {
                input("obj.raw_rat_meat")
                statReq("stat.cooking", 1)
                xp(30)
                output("obj.cooked_meat")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.burnt_meat")
            column(COL_LOW, 128)
            column(COL_HIGH, 512)
            column(COL_LUMBRIDGE_LOW, 138)
            column(COL_LUMBRIDGE_HIGH, 532)
            column(COL_SUCCESS_ARTICLE, "some")
        }
        row("dbrow.cooking_rabbit") {
            production {
                input("obj.raw_rabbit")
                statReq("stat.cooking", 1)
                xp(30)
                output("obj.cooked_rabbit")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.burnt_meat")
            column(COL_LOW, 128)
            column(COL_HIGH, 512)
            column(COL_SUCCESS_MESSAGE, "You cook the rabbit.")
        }
        row("dbrow.cooking_wild_kebbit") {
            production {
                input("obj.huntingbeast_wild_meat")
                statReq("stat.cooking", 23)
                xp(73)
                output("obj.wildkebbit_cooked")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.burnt_kebbit")
            column(COL_LOW, 84)
            column(COL_HIGH, 428)
        }
        row("dbrow.cooking_larupia") {
            production {
                input("obj.hunting_larupia_meat")
                statReq("stat.cooking", 31)
                xp(92)
                output("obj.larupia_cooked")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.burnt_largebeast")
            column(COL_LOW, 65)
            column(COL_HIGH, 390)
        }
        row("dbrow.cooking_barb_tailed_kebbit") {
            production {
                input("obj.huntingbeast_barbed_meat")
                statReq("stat.cooking", 32)
                xp(106)
                output("obj.barbkebbit_cooked")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.burnt_kebbit")
            column(COL_LOW, 56)
            column(COL_HIGH, 370)
        }
        row("dbrow.cooking_graahk") {
            production {
                input("obj.hunting_graahk_meat")
                statReq("stat.cooking", 41)
                xp(124)
                output("obj.graahk_cooked")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.burnt_largebeast")
            column(COL_LOW, 32)
            column(COL_HIGH, 328)
            column(COL_RUMOURS, 25)
        }
        row("dbrow.cooking_kyatt") {
            production {
                input("obj.hunting_kyatt_meat")
                statReq("stat.cooking", 51)
                xp(143)
                output("obj.kyatt_cooked")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.burnt_largebeast")
            column(COL_LOW, 18)
            column(COL_HIGH, 292)
            column(COL_RANGE_LOW, 30)
            column(COL_RANGE_HIGH, 310)
            column(COL_GAUNTLETS_LOW, 30)
            column(COL_GAUNTLETS_HIGH, 310)
            column(COL_RUMOURS, 25)
        }
        row("dbrow.cooking_pyre_fox") {
            production {
                input("obj.hunting_fennecfox_meat")
                statReq("stat.cooking", 59)
                xp(154)
                output("obj.fennecfox_cooked")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.burnt_foxmeat")
            column(COL_LOW, 10)
            column(COL_HIGH, 273)
            column(COL_RANGE_LOW, 11)
            column(COL_RANGE_HIGH, 276)
            column(COL_RUMOURS, 25)
        }
        row("dbrow.cooking_sunlight_antelope") {
            production {
                input("obj.hunting_antelopesun_meat")
                statReq("stat.cooking", 68)
                xp(175)
                output("obj.antelopesun_cooked")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.burnt_antelope")
            column(COL_LOW, 8)
            column(COL_HIGH, 254)
            column(COL_RANGE_LOW, 8)
            column(COL_RANGE_HIGH, 265)
            column(COL_RUMOURS, 50)
        }
        row("dbrow.cooking_dashing_kebbit") {
            production {
                input("obj.huntingbeast_speedy2_meat")
                statReq("stat.cooking", 82)
                xp(215)
                output("obj.dashingkebbit_cooked")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.burnt_kebbit")
            column(COL_LOW, 1)
            column(COL_HIGH, 194)
            column(COL_RANGE_LOW, 1)
            column(COL_RANGE_HIGH, 224)
            column(COL_RUMOURS, 50)
        }
        row("dbrow.cooking_moonlight_antelope") {
            production {
                input("obj.hunting_antelopemoon_meat")
                statReq("stat.cooking", 92)
                xp(220)
                output("obj.antelopemoon_cooked")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.burnt_antelope")
            column(COL_LOW, 1)
            column(COL_HIGH, 185)
            column(COL_RANGE_LOW, 1)
            column(COL_RANGE_HIGH, 200)
            column(COL_RUMOURS, 50)
        }
        row("dbrow.cooking_cave_eel") {
            production {
                input("obj.raw_cave_eel")
                statReq("stat.cooking", 38)
                xp(115)
                output("obj.cave_eel")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burnt_cave_eel")
            column(COL_LOW, 38)
            column(COL_HIGH, 332)
        }
        row("dbrow.cooking_lava_eel") {
            production {
                input("obj.raw_lava_eel")
                statReq("stat.cooking", 53)
                xp(30)
                output("obj.lava_eel")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.burnt_eel")
            column(COL_LOW, 256)
            column(COL_HIGH, 256)
        }
        row("dbrow.cooking_red_crab_meat") {
            production {
                input("obj.raw_red_crab_meat")
                statReq("stat.cooking", 21)
                xp(85)
                output("obj.red_crab_meat")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.burnt_crab_meat")
            column(COL_LOW, 36)
            column(COL_HIGH, 426)
            column(COL_RANGE_LOW, 36)
            column(COL_RANGE_HIGH, 466)
            column(COL_SUCCESS_ARTICLE, "some")
        }
        row("dbrow.cooking_blue_crab_meat") {
            production {
                input("obj.raw_blue_crab_meat")
                statReq("stat.cooking", 48)
                xp(145)
                output("obj.blue_crab_meat")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.burnt_crab_meat")
            column(COL_LOW, -80)
            column(COL_HIGH, 320)
            column(COL_RANGE_LOW, -80)
            column(COL_RANGE_HIGH, 352)
            column(COL_SUCCESS_ARTICLE, "some")
        }
        row("dbrow.cooking_rainbow_crab_meat") {
            production {
                input("obj.raw_rainbow_crab_meat")
                statReq("stat.cooking", 77)
                xp(200)
                output("obj.rainbow_crab_meat")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.burnt_rainbow_crab_meat")
            column(COL_LOW, -325)
            column(COL_HIGH, 230)
            column(COL_RANGE_LOW, -325)
            column(COL_RANGE_HIGH, 250)
            column(COL_SUCCESS_ARTICLE, "some")
        }
        row("dbrow.cooking_karambwan") {
            production {
                input("obj.tbwt_raw_karambwan")
                statReq("stat.cooking", 30)
                xp(190)
                output("obj.tbwt_cooked_karambwan")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.tbwt_burnt_karambwan")
            column(COL_LOW, 70)
            column(COL_HIGH, 255)
        }
        row("dbrow.cooking_bread") {
            production {
                input("obj.bread_dough")
                statReq("stat.cooking", 1)
                xp(40)
                output("obj.bread")
                category("Bread")
            }
            columnRSCM(COL_BURNT, "obj.burnt_bread")
            column(COL_RANGE_LOW, 118)
            column(COL_RANGE_HIGH, 492)
            column(COL_LUMBRIDGE_LOW, 128)
            column(COL_LUMBRIDGE_HIGH, 512)
            column(COL_SUCCESS_ARTICLE, "some")
            column(COL_SUCCESS_MESSAGE, "You successfully bake some bread.")
        }
        row("dbrow.cooking_redberry_pie") {
            production {
                input("obj.uncooked_redberry_pie")
                statReq("stat.cooking", 10)
                xp(78)
                output("obj.redberry_pie")
                category("Pie")
            }
            columnRSCM(COL_BURNT, "obj.burnt_pie")
            column(COL_RANGE_LOW, 98)
            column(COL_RANGE_HIGH, 452)
            column(COL_LUMBRIDGE_LOW, 108)
            column(COL_LUMBRIDGE_HIGH, 462)
            column(COL_SUCCESS_MESSAGE, "You successfully bake a delicious redberry pie.")
            column(COL_BURN_MESSAGE, "You accidentally burn the pie.")
        }
        row("dbrow.cooking_meat_pie") {
            production {
                input("obj.uncooked_meat_pie")
                statReq("stat.cooking", 20)
                xp(110)
                output("obj.meat_pie")
                category("Pie")
            }
            columnRSCM(COL_BURNT, "obj.burnt_pie")
            column(COL_RANGE_LOW, 78)
            column(COL_RANGE_HIGH, 412)
            column(COL_LUMBRIDGE_LOW, 88)
            column(COL_LUMBRIDGE_HIGH, 432)
            column(COL_SUCCESS_MESSAGE, "You successfully bake a delicious meat pie.")
            column(COL_BURN_MESSAGE, "You accidentally burn the pie.")
        }
        row("dbrow.cooking_apple_pie") {
            production {
                input("obj.uncooked_apple_pie")
                statReq("stat.cooking", 30)
                xp(130)
                output("obj.apple_pie")
                category("Pie")
            }
            columnRSCM(COL_BURNT, "obj.burnt_pie")
            column(COL_RANGE_LOW, 58)
            column(COL_RANGE_HIGH, 372)
            column(COL_SUCCESS_ARTICLE, "an")
            column(COL_SUCCESS_MESSAGE, "You successfully bake a delicious apple pie.")
            column(COL_BURN_MESSAGE, "You accidentally burn the pie.")
        }
        row("dbrow.cooking_pizza") {
            production {
                input("obj.uncooked_pizza")
                statReq("stat.cooking", 35)
                xp(143)
                output("obj.plain_pizza")
                category("Pizza")
            }
            columnRSCM(COL_BURNT, "obj.burnt_pizza")
            column(COL_RANGE_LOW, 48)
            column(COL_RANGE_HIGH, 352)
            column(COL_SUCCESS_MESSAGE, "You successfully bake a pizza.")
            column(COL_BURN_MESSAGE, "You accidentally burn the pizza.")
        }
        row("dbrow.cooking_mud_pie") {
            production {
                input("obj.uncooked_mud_pie")
                statReq("stat.cooking", 29)
                xp(128)
                output("obj.mud_pie")
                category("Pie")
            }
            columnRSCM(COL_BURNT, "obj.burnt_pie")
            column(COL_RANGE_LOW, 58)
            column(COL_RANGE_HIGH, 372)
            column(COL_SUCCESS_MESSAGE, "You successfully bake a delicious mud pie.")
            column(COL_BURN_MESSAGE, "You accidentally burn the pie.")
        }
        row("dbrow.cooking_garden_pie") {
            production {
                input("obj.uncooked_garden_pie")
                statReq("stat.cooking", 34)
                xp(138)
                output("obj.garden_pie")
                category("Pie")
            }
            columnRSCM(COL_BURNT, "obj.burnt_pie")
            column(COL_RANGE_LOW, 48)
            column(COL_RANGE_HIGH, 352)
            column(COL_SUCCESS_MESSAGE, "You successfully bake a delicious garden pie.")
            column(COL_BURN_MESSAGE, "You accidentally burn the pie.")
        }
        row("dbrow.cooking_fish_pie") {
            production {
                input("obj.uncooked_fish_pie")
                statReq("stat.cooking", 47)
                xp(164)
                output("obj.fish_pie")
                category("Pie")
            }
            columnRSCM(COL_BURNT, "obj.burnt_pie")
            column(COL_RANGE_LOW, 38)
            column(COL_RANGE_HIGH, 332)
            column(COL_SUCCESS_MESSAGE, "You successfully bake a delicious fish pie.")
            column(COL_BURN_MESSAGE, "You accidentally burn the pie.")
        }
        row("dbrow.cooking_botanical_pie") {
            production {
                input("obj.uncooked_botanical_pie")
                statReq("stat.cooking", 52)
                xp(180)
                output("obj.botanical_pie")
                category("Pie")
            }
            columnRSCM(COL_BURNT, "obj.burnt_pie")
            column(COL_RANGE_LOW, 20)
            column(COL_RANGE_HIGH, 300)
            column(COL_LUMBRIDGE_LOW, 108)
            column(COL_LUMBRIDGE_HIGH, 462)
            column(COL_SUCCESS_MESSAGE, "You successfully bake a delicious botanical pie.")
            column(COL_BURN_MESSAGE, "You accidentally burn the pie.")
        }
        row("dbrow.cooking_mushroom_pie") {
            production {
                input("obj.uncooked_mushroom_pie")
                statReq("stat.cooking", 60)
                xp(200)
                output("obj.mushroom_pie")
                category("Pie")
            }
            columnRSCM(COL_BURNT, "obj.burnt_pie")
            column(COL_RANGE_LOW, 17)
            column(COL_RANGE_HIGH, 285)
            column(COL_LUMBRIDGE_LOW, 140)
            column(COL_LUMBRIDGE_HIGH, 450)
            column(COL_SUCCESS_MESSAGE, "You successfully bake a delicious mushroom pie.")
            column(COL_BURN_MESSAGE, "You accidentally burn the pie.")
        }
        row("dbrow.cooking_admiral_pie") {
            production {
                input("obj.uncooked_admiral_pie")
                statReq("stat.cooking", 70)
                xp(210)
                output("obj.admiral_pie")
                category("Pie")
            }
            columnRSCM(COL_BURNT, "obj.burnt_pie")
            column(COL_RANGE_LOW, 15)
            column(COL_RANGE_HIGH, 270)
            column(COL_SUCCESS_ARTICLE, "an")
            column(COL_SUCCESS_MESSAGE, "You successfully bake a delicious admiral pie.")
            column(COL_BURN_MESSAGE, "You accidentally burn the pie.")
        }
        row("dbrow.cooking_dragonfruit_pie") {
            production {
                input("obj.uncooked_dragonfruit_pie")
                statReq("stat.cooking", 73)
                xp(210)
                output("obj.dragonfruit_pie")
                category("Pie")
            }
            columnRSCM(COL_BURNT, "obj.burnt_pie")
            column(COL_RANGE_LOW, 8)
            column(COL_RANGE_HIGH, 250)
            column(COL_SUCCESS_MESSAGE, "You successfully bake a delicious dragonfruit pie.")
            column(COL_BURN_MESSAGE, "You accidentally burn the pie.")
        }
        row("dbrow.cooking_wild_pie") {
            production {
                input("obj.uncooked_wild_pie")
                statReq("stat.cooking", 85)
                xp(240)
                output("obj.wild_pie")
                category("Pie")
            }
            columnRSCM(COL_BURNT, "obj.burnt_pie")
            column(COL_RANGE_LOW, 1)
            column(COL_RANGE_HIGH, 222)
            column(COL_SUCCESS_MESSAGE, "You successfully bake a delicious wild pie.")
            column(COL_BURN_MESSAGE, "You accidentally burn the pie.")
        }
        row("dbrow.cooking_summer_pie") {
            production {
                input("obj.uncooked_summer_pie")
                statReq("stat.cooking", 95)
                xp(260)
                output("obj.summer_pie")
                category("Pie")
            }
            columnRSCM(COL_BURNT, "obj.burnt_pie")
            column(COL_RANGE_LOW, 1)
            column(COL_RANGE_HIGH, 212)
            column(COL_SUCCESS_MESSAGE, "You successfully bake a delicious summer pie.")
            column(COL_BURN_MESSAGE, "You accidentally burn the pie.")
        }
        row("dbrow.cooking_stew") {
            production {
                input("obj.uncooked_stew")
                statReq("stat.cooking", 25)
                xp(117)
                output("obj.stew")
                category("Stew")
            }
            columnRSCM(COL_BURNT, "obj.burnt_stew")
            column(COL_LOW, 68)
            column(COL_HIGH, 392)
            column(COL_LUMBRIDGE_LOW, 78)
            column(COL_LUMBRIDGE_HIGH, 412)
        }
        row("dbrow.cooking_roast_bird_meat") {
            production {
                input("obj.spit_skewered_bird_meat")
                statReq("stat.cooking", 11)
                statReq("stat.firemaking", 20)
                xp(62)
                output("obj.spit_roasted_bird_meat")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.spit_burned_bird_meat")
            column(COL_LOW, 155)
            column(COL_HIGH, 255)
            columnRSCM(COL_SPIT_MEAT, "obj.spit_raw_bird_meat")
            column(COL_XP_EXTRA_TENTHS, 5)
        }
        row("dbrow.cooking_roast_beast_meat") {
            production {
                input("obj.spit_skewered_beast_meat")
                statReq("stat.cooking", 21)
                statReq("stat.firemaking", 20)
                xp(82)
                output("obj.spit_roasted_beast_meat")
                category("Meat")
            }
            columnRSCM(COL_BURNT, "obj.spit_burned_beast_meat")
            column(COL_LOW, 180)
            column(COL_HIGH, 255)
            columnRSCM(COL_SPIT_MEAT, "obj.spit_raw_beast_meat")
            column(COL_XP_EXTRA_TENTHS, 5)
        }
        row("dbrow.cooking_paddlefish") {
            production {
                input("obj.gauntlet_raw_food")
                statReq("stat.cooking", 1)
                xp(15)
                output("obj.gauntlet_food")
                category("Fish")
            }
            columnRSCM(COL_BURNT, "obj.gauntlet_burnt_food")
            column(COL_RANGE_LOW, 155)
            column(COL_RANGE_HIGH, 368)
            column(COL_COOK_TICKS, 1)
        }
        row("dbrow.cooking_cake") {
            production {
                input("obj.uncooked_cake")
                statReq("stat.cooking", 40)
                xp(180)
                output("obj.cake")
                category("Cake")
            }
            columnRSCM(COL_BURNT, "obj.burnt_cake")
            column(COL_RANGE_LOW, 38)
            column(COL_RANGE_HIGH, 332)
            column(COL_SUCCESS_MESSAGE, "You successfully bake a cake.")
        }
    }
}
