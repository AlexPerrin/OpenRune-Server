package org.rsmod.content.skills.hunter.pack

import dev.openrune.definition.constants.ConstantProvider
import dev.openrune.definition.dbtables.dbTable
import dev.openrune.definition.util.VarType
import org.rsmod.map.CoordGrid

object HunterActivityTables {
    fun monkeyTrap() =
        dbTable("dbtable.hunter_monkey_trap", serverOnly = true) {
            column("level", 0, VarType.INT)
            column("xp_tenths", 1, VarType.INT)
            column("low", 2, VarType.INT)
            column("high", 3, VarType.INT)
            column("collapse_ticks", 4, VarType.INT)
            column("regrow_ticks", 5, VarType.INT)
            column("loot_source", 6, VarType.INT)
            column("shed_tails", 7, VarType.NPC)

            row("dbrow.hunter_monkey_trap") {
                column(0, 60)
                column(1, 10000)
                column(2, -79)
                column(3, 227)
                // UNVERIFIED: how long the trap stands (recorded for a deadfall)
                column(4, 100)
                // UNVERIFIED: how long each stage of the tail takes to grow (guess)
                column(5, 50)
                // UNVERIFIED: the loot tracker's source (Deadfall Trapping in enum 4976; the wiki calls it a deadfall trap)
                column(6, 49)
                columnRSCM(
                    7,
                    "npc.hunting_monkey_sans_tail_1",
                    "npc.hunting_monkey_sans_tail_2",
                    "npc.hunting_monkey_sans_tail_3",
                )
            }
        }

    fun crystalImpling() =
        dbTable("dbtable.hunter_crystal_impling", serverOnly = true) {
            column("level", 0, VarType.INT)
            column("xp", 1, VarType.INT)
            column("net_low", 2, VarType.INT)
            column("net_high", 3, VarType.INT)
            column("bonus_low", 4, VarType.INT)
            column("bonus_high", 5, VarType.INT)
            column("visible_after_minutes", 6, VarType.INT)
            column("jar", 7, VarType.OBJ)
            column("npc", 8, VarType.NPC)

            row("dbrow.hunter_crystal_impling") {
                column(0, 80)
                column(1, 280)
                column(2, 8)
                column(3, 141)
                column(4, 28)
                column(5, 161)
                column(6, 3)
                columnRSCM(7, "obj.ii_captured_impling_12")
                columnRSCM(8, "npc.ii_impling_type_12_johnny")
            }
        }

    fun stymphike() =
        dbTable("dbtable.hunter_stymphike", serverOnly = true) {
            column("level", 0, VarType.INT)
            column("peek_xp_tenths", 1, VarType.INT)
            column("kill_xp_tenths", 2, VarType.INT)
            column("alerted_xp_tenths", 3, VarType.INT)
            column("pile_take", 4, VarType.INT)
            column("bait_extra_rate", 5, VarType.INT)
            column("spawn_ticks", 6, VarType.INT)
            column("peek_ticks", 7, VarType.INT)
            column("bird_ticks", 8, VarType.INT)
            column("alerted_damage", 9, VarType.INT)
            column("loot_duration", 10, VarType.INT)
            column("trees", 11, VarType.LOC)

            row("dbrow.hunter_stymphike") {
                column(0, 82)
                column(1, 1250)
                column(2, 13500)
                column(3, 8910)
                column(4, 10)
                // UNVERIFIED: one, two and three letvek are as likely (guess; the wiki gives no odds)
                column(5, 3)
                column(6, 65)
                // UNVERIFIED: the ticks between two peeks (three fit in the wiki's 65)
                column(7, 20)
                // UNVERIFIED: how long the bird stays (guess)
                column(8, 100)
                column(9, 6)
                column(10, 200)
                columnRSCM(
                    11,
                    "loc.hunting_stymphike_tree_0",
                    "loc.hunting_stymphike_tree_1",
                    "loc.hunting_stymphike_tree_2",
                    "loc.hunting_stymphike_tree_3",
                    "loc.hunting_stymphike_tree_4",
                )
            }
        }

    fun aerialRates() =
        dbTable("dbtable.hunter_aerial_rates", serverOnly = true) {
            column("tench_pearls", 0, VarType.INT)
            column("whole_fish_cost", 1, VarType.INT)
            column("golden_tench_rate", 2, VarType.INT)
            column("heron_rate", 3, VarType.INT)
            column("spirit_flakes_chance", 4, VarType.INT)
            column("pearl_base_tenths", 5, VarType.INT)
            column("pearl_x_offset", 6, VarType.INT)
            column("pearl_slope", 7, VarType.INT)
            column("pearl_slope_divisor", 8, VarType.INT)
            column("move_min", 9, VarType.INT)
            column("move_max", 10, VarType.INT)
            column("frenzy_chance", 11, VarType.INT)
            column("frenzy_ticks", 12, VarType.INT)
            column("offcut_every_min", 13, VarType.INT)
            column("offcut_every_max", 14, VarType.INT)

            row("dbrow.hunter_aerial_rates") {
                column(0, 100)
                column(1, 20)
                column(2, 20_000)
                column(3, 636_833)
                column(4, 50)
                column(5, 666)
                column(6, 40)
                column(7, 25)
                column(8, 59)
                column(9, 12)
                column(10, 20)
                column(11, 50)
                column(12, 28)
                column(13, 3)
                column(14, 4)
            }
        }

    fun herbiboar() =
        dbTable("dbtable.hunter_herbiboar", serverOnly = true) {
            column("level", 0, VarType.INT)
            column("herb_level", 1, VarType.INT)
            column("inspect_xp_tenths", 2, VarType.INT)
            column("herb_xp_tenths", 3, VarType.INT)
            column("horn_chance", 4, VarType.INT)
            column("horn_charge_catches", 5, VarType.INT)
            column("pet_rate", 6, VarType.INT)
            column("min_legs", 7, VarType.INT)
            column("max_legs", 8, VarType.INT)
            column("loot_source", 9, VarType.INT)
            column("start_locs", 10, VarType.LOC)

            row("dbrow.hunter_herbiboar") {
                column(0, 80)
                column(1, 31)
                column(2, 500)
                column(3, 250)
                column(4, 10)
                column(5, 25)
                column(6, 6500)
                // UNVERIFIED: 3 to 7 sets of tracks (fits the wiki's average of 2.56 fossil rolls).
                column(7, 3)
                column(8, 7)
                // UNVERIFIED: the loot tracker's source (its name in enum 4976).
                column(9, 57)
                columnRSCM(
                    10,
                    "loc.hunting_trail_spawn_fossil1",
                    "loc.hunting_trail_spawn_fossil2",
                    "loc.hunting_trail_spawn_fossil3",
                    "loc.hunting_trail_spawn_fossil4",
                    "loc.hunting_trail_spawn_fossil5",
                )
            }
        }

    fun falconryFees() =
        dbTable("dbtable.hunter_falconry_fees", serverOnly = true) {
            column("fee", 0, VarType.INT)
            column("investment", 1, VarType.INT)

            row("dbrow.hunter_falconry_fees") {
                column(0, 500)
                column(1, 500_000)
            }
        }

    fun sunlightCrossbow() =
        dbTable("dbtable.hunter_sunlight_crossbow", serverOnly = true) {
            column("level", 0, VarType.INT)

            row("dbrow.hunter_sunlight_crossbow") { column(0, 74) }
        }

    fun crabTrapBuild() =
        dbTable("dbtable.hunter_crab_trap_build", serverOnly = true) {
            column("level", 0, VarType.INT)
            column("xp_tenths", 1, VarType.INT)
            column("hammers", 2, VarType.OBJ)
            column("saws", 3, VarType.OBJ)
            column("nails_needed", 4, VarType.INT)

            row("dbrow.hunter_crab_trap_build") {
                column(0, 10)
                column(1, 300)
                columnRSCM(2, "obj.hammer", "obj.imcando_hammer", "obj.imcando_hammer_offhand")
                columnRSCM(
                    3,
                    "obj.poh_saw",
                    "obj.eyeglo_crystal_saw",
                    "obj.wearable_saw",
                    "obj.wearable_saw_offhand",
                )
                column(4, 2)
            }
        }

    fun outfit() =
        dbTable("dbtable.hunter_outfit", serverOnly = true) {
            column("pieces", 0, VarType.OBJ)
            column("bonus_tenths", 1, VarType.INT)
            column("set_bonus_tenths", 2, VarType.INT)

            row("dbrow.hunter_outfit") {
                column(
                    0,
                    listOf("obj.hg_hunter_hood", "obj.hg_hunter_top", "obj.hg_hunter_legs", "obj.hg_hunter_boots")
                        .map { ConstantProvider.getMapping(it) },
                )
                column(1, listOf(2, 8, 6, 4))
                column(2, 5)
            }
        }

    fun goatPit() =
        dbTable("dbtable.hunter_goat_pit", serverOnly = true) {
            column("level", 0, VarType.INT)
            column("pet_rate", 1, VarType.INT)
            column("prod_xp_tenths", 2, VarType.INT)
            column("lure_xp_tenths", 3, VarType.INT)
            column("push_tiles", 4, VarType.INT)
            column("goat_respawn_ticks", 5, VarType.INT)
            column("dark_lure_cooldown_ticks", 6, VarType.INT)
            column("loot_source", 7, VarType.INT)

            row("dbrow.hunter_goat_pit") {
                column(0, 60)
                column(1, 40000)
                column(2, 200)
                column(3, 100)
                // UNVERIFIED: how far a prod drives a goat (recorded on a sheep of Sheep Herder)
                column(4, 4)
                // UNVERIFIED: how soon a goat returns (guess)
                column(5, 10)
                column(6, 17)
                // UNVERIFIED: the loot tracker's source (its name in enum 4976)
                column(7, 137)
            }
        }

    fun netTrap() =
        dbTable("dbtable.hunter_net_trap", serverOnly = true) {
            column("level", 0, VarType.INT)
            column("full_ticks", 1, VarType.INT)
            column("obj_duration", 2, VarType.INT)

            row("dbrow.hunter_net_trap") {
                column(0, 29)
                // UNVERIFIED: the timer of a full net (Leagues captures only)
                column(1, 100)
                // UNVERIFIED: 100 ticks on the ground (Leagues captures only; the wiki has about a minute)
                column(2, 100)
            }
        }

    fun rabbitSnare() =
        dbTable("dbtable.hunter_rabbit_snare", serverOnly = true) {
            column("level", 0, VarType.INT)
            column("empty_ticks", 1, VarType.INT)
            column("ferret_low", 2, VarType.INT)
            column("ferret_high", 3, VarType.INT)

            row("dbrow.hunter_rabbit_snare") {
                column(0, 27)
                column(1, 50)
                column(2, 192)
                column(3, 256)
            }
        }

    fun trapRules() =
        dbTable("dbtable.hunter_trap_rules", serverOnly = true) {
            column("smoke_level", 0, VarType.INT)
            column("bait_bonus", 1, VarType.INT)
            column("smoke_bonus", 2, VarType.INT)
            column("collapse_ticks", 3, VarType.INT)
            column("obj_duration", 4, VarType.INT)
            column("laid_obj_duration", 5, VarType.INT)
            column("laid_obj_reveal", 6, VarType.INT)

            row("dbrow.hunter_trap_rules") {
                column(0, 39)
                column(1, 8)
                column(2, 5)
                column(3, 100)
                column(4, 100)
                column(5, 300)
                column(6, 100)
            }
        }

    fun cape() =
        dbTable("dbtable.hunter_cape", serverOnly = true) {
            column("guild_level", 0, VarType.INT)

            row("dbrow.hunter_cape") {
                column(0, 46)
            }
        }

    fun lootSackRules() =
        dbTable("dbtable.hunter_loot_sack_rules", serverOnly = true) {
            column("enhanced_milestone", 0, VarType.INT)
            column("perfected_milestone", 1, VarType.INT)
            column("unique_rate", 2, VarType.INT)
            column("pet_rate", 3, VarType.INT)
            column("pet_rate_max_xp", 4, VarType.INT)

            row("dbrow.hunter_loot_sack_rules") {
                column(0, 100)
                column(1, 250)
                column(2, 50)
                column(3, 1000)
                column(4, 67)
            }
        }

    fun trackingRules() =
        dbTable("dbtable.hunter_tracking_rules", serverOnly = true) {
            column("fail_levels", 0, VarType.INT)
            column("pursuit_charges", 1, VarType.INT)

            row("dbrow.hunter_tracking_rules") {
                column(0, 2)
                column(1, 10)
            }
        }

    fun birdHouse() =
        dbTable("dbtable.hunter_bird_house", serverOnly = true) {
            column("seeds_needed", 0, VarType.INT)
            column("full_minutes", 1, VarType.INT)
            column("birds", 2, VarType.INT)
            column("nest_rolls", 3, VarType.INT)
            column("seed_nest_low", 4, VarType.INT)
            column("seed_nest_high", 5, VarType.INT)
            column("loot_source", 6, VarType.INT)

            row("dbrow.hunter_bird_house") {
                column(0, 10)
                column(1, 50)
                column(2, 10)
                column(3, 5)
                column(4, 0)
                column(5, 200)
                column(6, 45)
            }
        }

    fun deadfallRules() =
        dbTable("dbtable.hunter_deadfall_rules", serverOnly = true) {
            column("limit", 0, VarType.INT)
            column("log_keep_rate", 1, VarType.INT)
            column("collapse_ticks", 2, VarType.INT)

            row("dbrow.hunter_deadfall_rules") {
                column(0, 2)
                column(1, 4)
                // UNVERIFIED: 100 ticks until it collapses (Leagues captures only)
                column(2, 100)
            }
        }

    fun pitfallRules() =
        dbTable("dbtable.hunter_pitfall_rules", serverOnly = true) {
            column("spear_bonus", 0, VarType.INT)
            column("fur_low", 1, VarType.INT)
            column("fur_high", 2, VarType.INT)
            column("spiked_collapse_ticks", 3, VarType.INT)
            column("full_collapse_ticks", 4, VarType.INT)
            column("pit_locs", 5, VarType.LOC)
            column("pit_varbits", 6, VarType.STRING)
            column("gear", 7, VarType.OBJ, VarType.OBJ, VarType.OBJ, VarType.INT, VarType.INT)

            row("dbrow.hunter_pitfall_rules") {
                // UNVERIFIED: 13 of 256 for the 5% of the spear (rounded)
                column(0, 13)
                // UNVERIFIED: a perfect fur by the Hunter level, from 96 to 320 of 256 (guess)
                column(1, 96)
                column(2, 320)
                // UNVERIFIED: 300 ticks for a spiked pit and 142 for a full one (Leagues captures only)
                column(3, 300)
                column(4, 142)
                column(5, PIT_LOCS.map { ConstantProvider.getMapping(it) })
                column(6, PIT_VARBITS)
                column(7, PIT_GEAR.flatMap { (pieces, set, each) -> pieces.map { ConstantProvider.getMapping(it) } + set + each })
            }
        }

    private val PIT_GEAR =
        listOf(
            Triple(listOf("obj.hunting_hat_jaguar", "obj.hunting_torso_jaguar", "obj.hunting_trousers_jaguar"), 20, 0),
            Triple(listOf("obj.hunting_hat_leopard", "obj.hunting_torso_leopard", "obj.hunting_trousers_leopard"), 40, 0),
            Triple(listOf("obj.hunting_hat_tiger", "obj.hunting_torso_tiger", "obj.hunting_trousers_tiger"), 60, 20),
        )

    private val PIT_LOCS =
        listOf(
            "loc.hunting_pitfall_1",
            "loc.hunting_pitfall_2",
            "loc.hunting_pitfall_3",
            "loc.hunting_pitfall_4",
            "loc.hunting_pitfall_5",
            "loc.hunting_pitfall_6",
            "loc.hunting_pitfall_7",
            "loc.hunting_pitfall_8",
            "loc.hunting_pitfall_9",
            "loc.hunting_pitfall_10",
            "loc.hunting_pitfall_11",
            "loc.hunting_pitfall_12",
            "loc.hunting_pitfall_13",
            "loc.hunting_pitfall_14",
            "loc.hunting_pitfall_15",
            "loc.hunting_pitfall_16",
            "loc.hunting_pitfall_17",
            "loc.hunting_pitfall_18",
            "loc.hunting_pitfall_19",
            "loc.hunting_pitfall_20",
            "loc.hunting_pitfall_21",
            "loc.hunting_pitfall_22",
            "loc.hunting_pitfall_23",
            "loc.hunting_pitfall_24",
            "loc.hunting_pitfall_25",
        )

    private val PIT_VARBITS =
        listOf(
            "varbit.hunt_pitfall_state1",
            "varbit.hunt_pitfall_state2",
            "varbit.hunt_pitfall_state3",
            "varbit.hunt_pitfall_state4",
            "varbit.hunt_pitfall_state5",
            "varbit.hunt_pitfall_state6",
            "varbit.hunt_pitfall_state7",
            "varbit.hunt_pitfall_state8",
            "varbit.hunt_pitfall_state9",
            "varbit.hunt_pitfall_state10",
            "varbit.hunt_pitfall_state11",
            "varbit.hunt_pitfall_state12",
            "varbit.hunt_pitfall_state13",
            "varbit.hunt_pitfall_state14",
            "varbit.hunt_pitfall_state15",
            "varbit.hunt_pitfall_state16",
            "varbit.hunt_pitfall_state17",
            "varbit.hunt_pitfall_state18",
            "varbit.hunt_pitfall_state19",
            "varbit.hunt_pitfall_state20",
            "varbit.hunt_pitfall_state21",
            "varbit.hunt_pitfall_state22",
            "varbit.hunt_pitfall_state23",
            "varbit.hunt_pitfall_state24",
            "varbit.hunt_pitfall_state25",
        )

    fun falconryRules() =
        dbTable("dbtable.hunter_falconry_rules", serverOnly = true) {
            column("leave_prey_ticks", 0, VarType.INT)
            column("kebbit_respawn_ticks", 1, VarType.INT)
            column("perches", 2, VarType.COORDGRID, VarType.STRING, VarType.STRING)
            column("falcon_ticks", 3, VarType.INT)
            column("meat_ticks", 4, VarType.INT)
            column("perch_range", 5, VarType.INT)
            column("perch_ticks", 6, VarType.INT)
            column("hand_ticks", 7, VarType.INT)

            row("dbrow.hunter_falconry_rules") {
                column(0, 101)
                column(1, 7)
                column(
                    2,
                    listOf(
                        perch(2370, 3600, "spotanim.falcon_hit_post3", "spotanim.falcon_launch_anim3"),
                        perch(2370, 3604, "spotanim.falcon_hit_post3", "spotanim.falcon_launch_anim3"),
                        perch(2378, 3607, "spotanim.falcon_hit_post3", "spotanim.falcon_launch_anim3"),
                        perch(2381, 3604, "spotanim.falcon_hit_post1", "spotanim.falcon_launch_anim1"),
                        perch(2384, 3601, "spotanim.falcon_hit_post3", "spotanim.falcon_launch_anim3"),
                    ).flatten(),
                )
                column(3, 110)
                column(4, 200)
                // UNVERIFIED: perches at most 4 tiles away (guess; none farther is recorded)
                column(5, 4)
                column(6, 17)
                column(7, 13)
            }
        }

    fun butterflyRules() =
        dbTable("dbtable.hunter_butterfly_rules", serverOnly = true) {
            column("barehanded_extra_levels", 0, VarType.INT)
            column("max_shared", 1, VarType.INT)

            row("dbrow.hunter_butterfly_rules") {
                column(0, 10)
                column(1, 3)
            }
        }

    fun implingRules() =
        dbTable("dbtable.hunter_impling_rules", serverOnly = true) {
            column("barehanded_extra_levels", 0, VarType.INT)
            column("cycle_ticks", 1, VarType.INT)
            column("invisible_ticks", 2, VarType.INT)
            column("high_rolls", 3, VarType.INT)
            column("min_rolls", 4, VarType.INT)
            column("max_rolls", 5, VarType.INT)
            column("jar_break_num", 6, VarType.INT)
            column("jar_break_den", 7, VarType.INT)

            row("dbrow.hunter_impling_rules") {
                column(0, 10)
                column(1, 3000)
                // UNVERIFIED: 200 ticks unseen (the wiki, which marks the two minutes unconfirmed)
                column(2, 200)
                column(3, 4)
                column(4, 5)
                column(5, 10)
                column(6, 1)
                column(7, 10)
            }
        }

    private fun perch(x: Int, z: Int, land: String, leave: String): List<Any> =
        listOf(CoordGrid(x, z, 0).packed, land, leave)
}
