package org.rsmod.content.interfaces.xpdrops

import dev.openrune.definition.type.widget.IfEvent
import dev.openrune.types.aconverted.interf.IfButtonOp
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.api.player.vars.intVarp
import org.rsmod.api.script.onIfModalButton
import org.rsmod.game.entity.Player
import org.rsmod.game.stat.PlayerSkillXPTable
import org.rsmod.game.stat.PlayerStatMap
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class XpDropsSetupScript : PluginScript() {
    override fun ScriptContext.startup() {
        onIfModalButton("component.xpdrops_setup:position_options") { dropPosition = it.comsub - 1 }
        onIfModalButton("component.xpdrops_setup:size_options") { dropSize = it.comsub - 1 }
        onIfModalButton("component.xpdrops_setup:duration_options") { dropDuration = it.comsub - 1 }
        onIfModalButton("component.xpdrops_setup:colour_options") { dropColour = it.comsub - 1 }
        onIfModalButton("component.xpdrops_setup:grouping_options") { dropGrouping = it.comsub - 1 }
        onIfModalButton("component.xpdrops_setup:speed_options") { dropSpeed = it.comsub - 1 }
        onIfModalButton("component.xpdrops_setup:fakes_options") { dropFakesOff = it.comsub - 1 }
        onIfModalButton("component.xpdrops_setup:counter_options") { selectCounter(it.comsub) }
        onIfModalButton("component.xpdrops_setup:progress_options") { selectProgress(it.comsub) }

        onIfModalButton("component.xpdrops_setup:skilllist") { selectSkill(it.comsub) }
        onIfModalButton("component.xpdrops_setup:none") { selectType(TYPE_NONE) }
        onIfModalButton("component.xpdrops_setup:tracker") { selectType(TYPE_TRACKER) }
        onIfModalButton("component.xpdrops_setup:goal") { selectType(TYPE_GOAL) }
        onIfModalButton("component.xpdrops_setup:tracker_start") { setStart(it.op, TYPE_TRACKER) }
        onIfModalButton("component.xpdrops_setup:goal_start") { setStart(it.op, TYPE_GOAL) }
        onIfModalButton("component.xpdrops_setup:goal_end") { setEnd(it.op) }
        onIfModalButton("component.xpdrops_setup:cancel") { setupSkill = 0 }
        onIfModalButton("component.xpdrops_setup:save") { save() }
    }

    private fun ProtectedAccess.selectCounter(comsub: Int) {
        if (comsub in STAT_OPTIONS) {
            dropCounter = comsub - 1
        }
    }

    private fun ProtectedAccess.selectProgress(comsub: Int) {
        if (comsub in STAT_OPTIONS) {
            dropProgress = comsub - 1
        }
    }

    private fun ProtectedAccess.selectSkill(comsub: Int) {
        val goal = GOALS.getOrNull(comsub) ?: return
        val start = vars[goal.start]
        val end = vars[goal.end]
        setupSkill = comsub + 1
        setupType =
            when {
                end == UNSET -> TYPE_TRACKER
                end > start -> TYPE_GOAL
                else -> TYPE_NONE
            }
        setupStart = start
        setupEnd = end
    }

    private fun ProtectedAccess.selectType(type: Int) {
        setupType = type
        setupStart = UNSET
        setupEnd = UNSET
    }

    private suspend fun ProtectedAccess.setStart(op: IfButtonOp, type: Int) {
        if (setupType != type) {
            return
        }
        setupStart = choosePoint(op) ?: return
    }

    private suspend fun ProtectedAccess.setEnd(op: IfButtonOp) {
        if (setupType != TYPE_GOAL) {
            return
        }
        setupEnd = choosePoint(op) ?: return
    }

    private suspend fun ProtectedAccess.choosePoint(op: IfButtonOp): Int? {
        val goal = GOALS.getOrNull(setupSkill - 1) ?: return null
        return when (op) {
            IfButtonOp.Op6 -> if (goal.stat == null) null else chooseLevel()
            IfButtonOp.Op7 -> if (goal.stat == null) chooseTotalXp() else chooseXp()
            IfButtonOp.Op10 -> player.currentXp(goal)
            else -> null
        }
    }

    private suspend fun ProtectedAccess.chooseLevel(): Int {
        val maxLevel = PlayerSkillXPTable.XP_TABLE.size
        val level = countDialog("Enter a level (1-$maxLevel):").coerceIn(1, maxLevel)
        return PlayerSkillXPTable.getXPFromLevel(level)
    }

    private suspend fun ProtectedAccess.chooseXp(): Int =
        countDialog("Enter an XP value:").coerceIn(0, PlayerStatMap.MAX_XP)

    private suspend fun ProtectedAccess.chooseTotalXp(): Int =
        countDialog("Enter a total XP value, in thousands:").coerceIn(0, MAX_TOTAL_XP)

    private fun Player.currentXp(goal: Goal): Int {
        if (goal.stat != null) {
            return statMap.getXP(goal.stat)
        }
        val total = GOALS.sumOf { it.stat?.let(statMap::getXP)?.toLong() ?: 0L }
        return (total / TOTAL_XP_UNIT).toInt()
    }

    private fun ProtectedAccess.save() {
        val goal = GOALS.getOrNull(setupSkill - 1) ?: return
        when (setupType) {
            TYPE_NONE -> setGoal(goal, 0, 0)
            TYPE_TRACKER -> if (setupStart != UNSET) setGoal(goal, setupStart, UNSET)
            TYPE_GOAL ->
                if (setupStart != UNSET && setupEnd != UNSET) setGoal(goal, setupStart, setupEnd)
        }
    }

    private fun ProtectedAccess.setGoal(goal: Goal, start: Int, end: Int) {
        vars[goal.start] = start
        vars[goal.end] = end
    }
}

internal fun ProtectedAccess.openXpDropsSetup() {
    if (setupSkill != 0) {
        setupSkill = 0
    }
    ifOpenMainModal("interface.xpdrops_setup")
    ifSetEvents("component.xpdrops_setup:position_options", 1..3, IfEvent.Op1)
    ifSetEvents("component.xpdrops_setup:size_options", 1..3, IfEvent.Op1)
    ifSetEvents("component.xpdrops_setup:duration_options", 1..4, IfEvent.Op1)
    ifSetEvents("component.xpdrops_setup:counter_options", 1..32, IfEvent.Op1)
    ifSetEvents("component.xpdrops_setup:progress_options", 1..32, IfEvent.Op1)
    ifSetEvents("component.xpdrops_setup:colour_options", 1..8, IfEvent.Op1)
    ifSetEvents("component.xpdrops_setup:grouping_options", 1..2, IfEvent.Op1)
    ifSetEvents("component.xpdrops_setup:speed_options", 1..3, IfEvent.Op1)
    ifSetEvents("component.xpdrops_setup:fakes_options", 1..2, IfEvent.Op1)
    ifSetEvents("component.xpdrops_setup:skilllist", 0..25, IfEvent.Op1)
}

private data class Goal(val stat: String?, val start: String, val end: String)

private const val UNSET = -1

private const val TYPE_NONE = 0
private const val TYPE_TRACKER = 1
private const val TYPE_GOAL = 2

private const val TOTAL_XP_UNIT = 1000

private val STAT_OPTIONS = (1..25) + (31..32)

private val GOALS =
    listOf(
        Goal("stat.attack", "varp.xpdrops_attack_start", "varp.xpdrops_attack_end"),
        Goal("stat.strength", "varp.xpdrops_strength_start", "varp.xpdrops_strength_end"),
        Goal("stat.ranged", "varp.xpdrops_ranged_start", "varp.xpdrops_ranged_end"),
        Goal("stat.magic", "varp.xpdrops_magic_start", "varp.xpdrops_magic_end"),
        Goal("stat.defence", "varp.xpdrops_defence_start", "varp.xpdrops_defence_end"),
        Goal("stat.hitpoints", "varp.xpdrops_hitpoints_start", "varp.xpdrops_hitpoints_end"),
        Goal("stat.prayer", "varp.xpdrops_prayer_start", "varp.xpdrops_prayer_end"),
        Goal("stat.agility", "varp.xpdrops_agility_start", "varp.xpdrops_agility_end"),
        Goal("stat.herblore", "varp.xpdrops_herblore_start", "varp.xpdrops_herblore_end"),
        Goal("stat.thieving", "varp.xpdrops_thieving_start", "varp.xpdrops_thieving_end"),
        Goal("stat.crafting", "varp.xpdrops_crafting_start", "varp.xpdrops_crafting_end"),
        Goal("stat.runecrafting", "varp.xpdrops_runecraft_start", "varp.xpdrops_runecraft_end"),
        Goal("stat.mining", "varp.xpdrops_mining_start", "varp.xpdrops_mining_end"),
        Goal("stat.smithing", "varp.xpdrops_smithing_start", "varp.xpdrops_smithing_end"),
        Goal("stat.fishing", "varp.xpdrops_fishing_start", "varp.xpdrops_fishing_end"),
        Goal("stat.cooking", "varp.xpdrops_cooking_start", "varp.xpdrops_cooking_end"),
        Goal("stat.firemaking", "varp.xpdrops_firemaking_start", "varp.xpdrops_firemaking_end"),
        Goal("stat.woodcutting", "varp.xpdrops_woodcutting_start", "varp.xpdrops_woodcutting_end"),
        Goal("stat.fletching", "varp.xpdrops_fletching_start", "varp.xpdrops_fletching_end"),
        Goal("stat.slayer", "varp.xpdrops_slayer_start", "varp.xpdrops_slayer_end"),
        Goal("stat.farming", "varp.xpdrops_farming_start", "varp.xpdrops_farming_end"),
        Goal("stat.construction", "varp.xpdrops_construction_start", "varp.xpdrops_construction_end"),
        Goal("stat.hunter", "varp.xpdrops_hunter_start", "varp.xpdrops_hunter_end"),
        Goal("stat.sailing", "varp.xpdrops_sailing_start", "varp.xpdrops_sailing_end"),
        Goal(null, "varp.xpdrops_total_start", "varp.xpdrops_total_end"),
    )

private val MAX_TOTAL_XP = (GOALS.size - 1) * (PlayerStatMap.MAX_XP / TOTAL_XP_UNIT)

private var ProtectedAccess.dropPosition by intVarBit("varbit.xpdrops_position")
private var ProtectedAccess.dropSize by intVarBit("varbit.xpdrops_size")
private var ProtectedAccess.dropDuration by intVarBit("varbit.xpdrops_duration")
private var ProtectedAccess.dropCounter by intVarBit("varbit.xpdrops_counter_type")
private var ProtectedAccess.dropProgress by intVarBit("varbit.xpdrops_progress_type")
private var ProtectedAccess.dropColour by intVarBit("varbit.xpdrops_colour")
private var ProtectedAccess.dropGrouping by intVarBit("varbit.xpdrops_groupskills")
private var ProtectedAccess.dropSpeed by intVarBit("varbit.xpdrops_speed")
private var ProtectedAccess.dropFakesOff by intVarBit("varbit.xpdrops_fakesoff")
private var ProtectedAccess.setupSkill by intVarBit("varbit.xpdrops_setup_skill")
private var ProtectedAccess.setupType by intVarBit("varbit.xpdrops_setup_type")
private var ProtectedAccess.setupStart by intVarp("varp.if1")
private var ProtectedAccess.setupEnd by intVarp("varp.if2")
