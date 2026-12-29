package org.rsmod.content.skills.hunter.pack

import dev.openrune.definition.constants.ConstantProvider
import dev.openrune.definition.dbtables.dbTable
import dev.openrune.definition.util.VarType

object HunterActivityTables {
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
                column(1, 100)
                column(2, 100)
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

            row("dbrow.hunter_pitfall_rules") {
                column(0, 13)
                column(1, 96)
                column(2, 320)
                column(3, 300)
                column(4, 142)
                column(5, PIT_LOCS.map { ConstantProvider.getMapping(it) })
                column(6, PIT_VARBITS)
            }
        }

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
}
