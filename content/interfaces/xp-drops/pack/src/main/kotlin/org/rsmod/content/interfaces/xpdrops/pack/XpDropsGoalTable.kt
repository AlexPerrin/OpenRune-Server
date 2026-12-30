package org.rsmod.content.interfaces.xpdrops.pack

import dev.openrune.definition.dbtables.dbTable
import dev.openrune.definition.util.VarType

object XpDropsGoalTable {
    const val SLOT = 0
    const val STAT = 1
    const val START_VARP = 2
    const val END_VARP = 3

    fun goals() =
        dbTable("dbtable.xpdrops_goal", serverOnly = true) {
            column("slot", SLOT, VarType.INT)
            column("stat", STAT, VarType.STAT)
            column("start_varp", START_VARP, VarType.VARP)
            column("end_varp", END_VARP, VarType.VARP)

            row("dbrow.xpdrops_goal_attack") {
                column(SLOT, 0)
                columnRSCM(STAT, "stat.attack")
                columnRSCM(START_VARP, "varp.xpdrops_attack_start")
                columnRSCM(END_VARP, "varp.xpdrops_attack_end")
            }

            row("dbrow.xpdrops_goal_strength") {
                column(SLOT, 1)
                columnRSCM(STAT, "stat.strength")
                columnRSCM(START_VARP, "varp.xpdrops_strength_start")
                columnRSCM(END_VARP, "varp.xpdrops_strength_end")
            }

            row("dbrow.xpdrops_goal_ranged") {
                column(SLOT, 2)
                columnRSCM(STAT, "stat.ranged")
                columnRSCM(START_VARP, "varp.xpdrops_ranged_start")
                columnRSCM(END_VARP, "varp.xpdrops_ranged_end")
            }

            row("dbrow.xpdrops_goal_magic") {
                column(SLOT, 3)
                columnRSCM(STAT, "stat.magic")
                columnRSCM(START_VARP, "varp.xpdrops_magic_start")
                columnRSCM(END_VARP, "varp.xpdrops_magic_end")
            }

            row("dbrow.xpdrops_goal_defence") {
                column(SLOT, 4)
                columnRSCM(STAT, "stat.defence")
                columnRSCM(START_VARP, "varp.xpdrops_defence_start")
                columnRSCM(END_VARP, "varp.xpdrops_defence_end")
            }

            row("dbrow.xpdrops_goal_hitpoints") {
                column(SLOT, 5)
                columnRSCM(STAT, "stat.hitpoints")
                columnRSCM(START_VARP, "varp.xpdrops_hitpoints_start")
                columnRSCM(END_VARP, "varp.xpdrops_hitpoints_end")
            }

            row("dbrow.xpdrops_goal_prayer") {
                column(SLOT, 6)
                columnRSCM(STAT, "stat.prayer")
                columnRSCM(START_VARP, "varp.xpdrops_prayer_start")
                columnRSCM(END_VARP, "varp.xpdrops_prayer_end")
            }

            row("dbrow.xpdrops_goal_agility") {
                column(SLOT, 7)
                columnRSCM(STAT, "stat.agility")
                columnRSCM(START_VARP, "varp.xpdrops_agility_start")
                columnRSCM(END_VARP, "varp.xpdrops_agility_end")
            }

            row("dbrow.xpdrops_goal_herblore") {
                column(SLOT, 8)
                columnRSCM(STAT, "stat.herblore")
                columnRSCM(START_VARP, "varp.xpdrops_herblore_start")
                columnRSCM(END_VARP, "varp.xpdrops_herblore_end")
            }

            row("dbrow.xpdrops_goal_thieving") {
                column(SLOT, 9)
                columnRSCM(STAT, "stat.thieving")
                columnRSCM(START_VARP, "varp.xpdrops_thieving_start")
                columnRSCM(END_VARP, "varp.xpdrops_thieving_end")
            }

            row("dbrow.xpdrops_goal_crafting") {
                column(SLOT, 10)
                columnRSCM(STAT, "stat.crafting")
                columnRSCM(START_VARP, "varp.xpdrops_crafting_start")
                columnRSCM(END_VARP, "varp.xpdrops_crafting_end")
            }

            row("dbrow.xpdrops_goal_runecraft") {
                column(SLOT, 11)
                columnRSCM(STAT, "stat.runecrafting")
                columnRSCM(START_VARP, "varp.xpdrops_runecraft_start")
                columnRSCM(END_VARP, "varp.xpdrops_runecraft_end")
            }

            row("dbrow.xpdrops_goal_mining") {
                column(SLOT, 12)
                columnRSCM(STAT, "stat.mining")
                columnRSCM(START_VARP, "varp.xpdrops_mining_start")
                columnRSCM(END_VARP, "varp.xpdrops_mining_end")
            }

            row("dbrow.xpdrops_goal_smithing") {
                column(SLOT, 13)
                columnRSCM(STAT, "stat.smithing")
                columnRSCM(START_VARP, "varp.xpdrops_smithing_start")
                columnRSCM(END_VARP, "varp.xpdrops_smithing_end")
            }

            row("dbrow.xpdrops_goal_fishing") {
                column(SLOT, 14)
                columnRSCM(STAT, "stat.fishing")
                columnRSCM(START_VARP, "varp.xpdrops_fishing_start")
                columnRSCM(END_VARP, "varp.xpdrops_fishing_end")
            }

            row("dbrow.xpdrops_goal_cooking") {
                column(SLOT, 15)
                columnRSCM(STAT, "stat.cooking")
                columnRSCM(START_VARP, "varp.xpdrops_cooking_start")
                columnRSCM(END_VARP, "varp.xpdrops_cooking_end")
            }

            row("dbrow.xpdrops_goal_firemaking") {
                column(SLOT, 16)
                columnRSCM(STAT, "stat.firemaking")
                columnRSCM(START_VARP, "varp.xpdrops_firemaking_start")
                columnRSCM(END_VARP, "varp.xpdrops_firemaking_end")
            }

            row("dbrow.xpdrops_goal_woodcutting") {
                column(SLOT, 17)
                columnRSCM(STAT, "stat.woodcutting")
                columnRSCM(START_VARP, "varp.xpdrops_woodcutting_start")
                columnRSCM(END_VARP, "varp.xpdrops_woodcutting_end")
            }

            row("dbrow.xpdrops_goal_fletching") {
                column(SLOT, 18)
                columnRSCM(STAT, "stat.fletching")
                columnRSCM(START_VARP, "varp.xpdrops_fletching_start")
                columnRSCM(END_VARP, "varp.xpdrops_fletching_end")
            }

            row("dbrow.xpdrops_goal_slayer") {
                column(SLOT, 19)
                columnRSCM(STAT, "stat.slayer")
                columnRSCM(START_VARP, "varp.xpdrops_slayer_start")
                columnRSCM(END_VARP, "varp.xpdrops_slayer_end")
            }

            row("dbrow.xpdrops_goal_farming") {
                column(SLOT, 20)
                columnRSCM(STAT, "stat.farming")
                columnRSCM(START_VARP, "varp.xpdrops_farming_start")
                columnRSCM(END_VARP, "varp.xpdrops_farming_end")
            }

            row("dbrow.xpdrops_goal_construction") {
                column(SLOT, 21)
                columnRSCM(STAT, "stat.construction")
                columnRSCM(START_VARP, "varp.xpdrops_construction_start")
                columnRSCM(END_VARP, "varp.xpdrops_construction_end")
            }

            row("dbrow.xpdrops_goal_hunter") {
                column(SLOT, 22)
                columnRSCM(STAT, "stat.hunter")
                columnRSCM(START_VARP, "varp.xpdrops_hunter_start")
                columnRSCM(END_VARP, "varp.xpdrops_hunter_end")
            }

            row("dbrow.xpdrops_goal_sailing") {
                column(SLOT, 23)
                columnRSCM(STAT, "stat.sailing")
                columnRSCM(START_VARP, "varp.xpdrops_sailing_start")
                columnRSCM(END_VARP, "varp.xpdrops_sailing_end")
            }

            row("dbrow.xpdrops_goal_total") {
                column(SLOT, 24)
                columnRSCM(START_VARP, "varp.xpdrops_total_start")
                columnRSCM(END_VARP, "varp.xpdrops_total_end")
            }
        }
}
