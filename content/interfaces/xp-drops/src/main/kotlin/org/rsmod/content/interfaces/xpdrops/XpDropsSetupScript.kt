package org.rsmod.content.interfaces.xpdrops

import dev.openrune.ServerCacheManager
import dev.openrune.definition.type.widget.IfEvent
import dev.openrune.types.aconverted.interf.IfButtonOp
import dev.openrune.types.varp.VarpServerType
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.api.player.vars.intVarp
import org.rsmod.api.script.onIfModalButton
import org.rsmod.api.table.XpdropsGoalRow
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
        val goal = goalAt(comsub) ?: return
        val start = player.vars[goal.start]
        val end = player.vars[goal.end]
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
        val goal = goalAt(setupSkill - 1) ?: return null
        return when (op) {
            IfButtonOp.Op6 -> if (goal.stat == null) null else chooseLevel()
            IfButtonOp.Op7 -> if (goal.stat == null) chooseTotalXp() else chooseXp()
            IfButtonOp.Op10 -> player.currentXp(goal)
            else -> null
        }
    }

    private suspend fun ProtectedAccess.chooseLevel(): Int {
        val maxLevel = PlayerSkillXPTable.XP_TABLE.size
        // UNVERIFIED: the prompt's words (guess).
        val level = countDialog("Enter a level (1-$maxLevel):").coerceIn(1, maxLevel)
        return PlayerSkillXPTable.getXPFromLevel(level)
    }

    // UNVERIFIED: the prompt's words (guess).
    private suspend fun ProtectedAccess.chooseXp(): Int =
        countDialog("Enter an XP value:").coerceIn(0, PlayerStatMap.MAX_XP)

    // UNVERIFIED: the prompt's words, and a value typed in thousands (the unit the varp holds).
    private suspend fun ProtectedAccess.chooseTotalXp(): Int {
        val maxTotal = goals.count { it.stat != null } * (PlayerStatMap.MAX_XP / TOTAL_XP_UNIT)
        return countDialog("Enter a total XP value, in thousands:").coerceIn(0, maxTotal)
    }

    private fun Player.currentXp(goal: XpdropsGoalRow): Int {
        val stat = goal.statGameval
        if (stat != null) {
            return statMap.getXP(stat)
        }
        val total = goals.sumOf { it.statGameval?.let(statMap::getXP)?.toLong() ?: 0L }
        return (total / TOTAL_XP_UNIT).toInt()
    }

    private fun ProtectedAccess.save() {
        val goal = goalAt(setupSkill - 1) ?: return
        when (setupType) {
            TYPE_NONE -> setGoal(goal, 0, 0)
            // UNVERIFIED: nothing is saved while a point is unset (guess).
            TYPE_TRACKER -> if (setupStart != UNSET) setGoal(goal, setupStart, UNSET)
            TYPE_GOAL ->
                if (setupStart != UNSET && setupEnd != UNSET) setGoal(goal, setupStart, setupEnd)
        }
    }

    private fun ProtectedAccess.setGoal(goal: XpdropsGoalRow, start: Int, end: Int) {
        vars[goal.start] = start
        vars[goal.end] = end
    }

    private fun goalAt(slot: Int): XpdropsGoalRow? = goals.firstOrNull { it.slot == slot }
}

internal fun ProtectedAccess.openXpDropsSetup() {
    // UNVERIFIED: opening returns to the skill list (guess).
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

private val goals: List<XpdropsGoalRow>
    get() = XpdropsGoalRow.all()

private val XpdropsGoalRow.start: VarpServerType
    get() = checkNotNull(ServerCacheManager.getVarp(startVarp)) { "Row $rowId has no start varp." }

private val XpdropsGoalRow.end: VarpServerType
    get() = checkNotNull(ServerCacheManager.getVarp(endVarp)) { "Row $rowId has no end varp." }

private const val UNSET = -1

private const val TYPE_NONE = 0
private const val TYPE_TRACKER = 1
private const val TYPE_GOAL = 2

private const val TOTAL_XP_UNIT = 1000

private val STAT_OPTIONS = (1..25) + (31..32)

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
