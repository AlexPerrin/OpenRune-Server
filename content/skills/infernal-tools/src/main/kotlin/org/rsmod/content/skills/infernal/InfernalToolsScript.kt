package org.rsmod.content.skills.infernal

import dev.openrune.types.StatType
import jakarta.inject.Inject
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.righthand
import org.rsmod.api.player.stat.statBase
import org.rsmod.api.script.onOpHeld3
import org.rsmod.api.script.onOpHeld4
import org.rsmod.api.script.onOpHeldU
import org.rsmod.api.script.onOpWorn2
import org.rsmod.api.script.onOpWorn4
import org.rsmod.api.table.InfernalToolVariantsRow
import org.rsmod.api.table.InfernalToolsRow
import org.rsmod.content.skills.infernal.InfernalToolCharges.Companion.MAX_CHARGES
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.isType
import org.rsmod.game.type.getInvObj
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class InfernalToolsScript @Inject constructor(private val charges: InfernalToolCharges) : PluginScript() {
    override fun ScriptContext.startup() {
        for (tool in InfernalToolsRow.all()) {
            onOpHeldU(SMOULDERING_STONE, tool.dragon) { infuse(tool, it.secondSlot) }
            onOpHeld3(tool.charged) { check(tool, inv[it.slot]) }
            onOpWorn2(tool.chargedGameval) { check(tool, player.righthand) }
            for (infernal in listOf(tool.charged, tool.empty)) {
                onOpHeldU(SMOULDERING_STONE, infernal) { recharge(tool, it.secondSlot, SMOULDERING_STONE) }
                onOpHeldU(tool.dragon, infernal) { recharge(tool, it.secondSlot, tool.dragonGameval) }
                onOpHeld4(infernal) { toggle(tool) }
                onOpWorn4(infernal.gameval) { toggle(tool) }
            }
        }
        for (refused in InfernalToolVariantsRow.all()) {
            onOpHeldU(SMOULDERING_STONE, refused.variant) { refuse(refused) }
        }
    }

    private suspend fun ProtectedAccess.infuse(tool: InfernalToolsRow, slot: Int) {
        val noun = tool.noun
        val dragon = tool.dragonGameval
        if (!meetsLevels(tool)) {
            doubleobjbox(
                SMOULDERING_STONE,
                dragon,
                "You need level ${tool.gatherLevel} ${nameOf(tool.gatherStat)} and level " +
                    "${tool.processLevel} ${nameOf(tool.processStat)} to make an infernal $noun.",
            )
            return
        }
        doubleobjbox(
            SMOULDERING_STONE,
            dragon,
            "Are you sure you wish to convert your dragon $noun into an infernal $noun? This " +
                "cannot be reversed. Infernal ${noun}s are untradeable.",
        )
        if (!choice2("Proceed with the infusion.", true, "Cancel.", false)) {
            return
        }
        if (!inv[slot].isType(tool.dragon) || invDel(inv, SMOULDERING_STONE, 1).failure) {
            return
        }
        charges.fill(inv, slot, tool)
        anim(tool.createSeqGameval)
        spotanim("spotanim.smoulderstone_create_tools")
        rewardExperience(tool)
        objbox(
            tool.chargedGameval,
            "You infuse the smouldering stone into the $noun to make an infernal $noun.",
        )
    }

    private suspend fun ProtectedAccess.recharge(tool: InfernalToolsRow, slot: Int, material: String) {
        val infernal = inv[slot] ?: return
        val noun = tool.noun
        // UNVERIFIED: a charged tool is filled up to 5,000, not past it (the wiki: "adding 5,000 charges")
        if (charges.left(infernal) >= MAX_CHARGES) {
            // UNVERIFIED: the line of a full tool (guess)
            mes("Your infernal $noun is already fully charged.")
            return
        }
        // UNVERIFIED: a dragon tool, and a tool with charges left, are asked about as a stone on an empty harpoon is
        doubleobjbox(
            material,
            getInvObj(infernal).internalName,
            "Are you sure you wish to consume your ${getInvObj(InvObj(material)).name.lowercase()} " +
                "to recharge your infernal $noun?",
        )
        if (!choice2("Allow it to be consumed.", true, "Cancel.", false)) {
            return
        }
        if (!isUnfilled(tool, inv[slot]) || invDel(inv, material, 1).failure) {
            return
        }
        charges.fill(inv, slot, tool)
        anim(tool.rechargeSeqGameval)
        spotanim(tool.rechargeSpotGameval)
        rewardExperience(tool)
        objbox(tool.chargedGameval, "You recharge your infernal $noun.")
    }

    private fun isUnfilled(tool: InfernalToolsRow, obj: InvObj?): Boolean =
        (obj.isType(tool.charged) || obj.isType(tool.empty)) && charges.left(obj) < MAX_CHARGES

    private suspend fun ProtectedAccess.refuse(refused: InfernalToolVariantsRow) {
        val alone = refused.shownAloneGameval
        if (alone != null) {
            objbox(alone, refused.message)
        } else {
            doubleobjbox(refused.variantGameval, SMOULDERING_STONE, refused.message)
        }
    }

    private fun nameOf(stat: StatType): String = stat.displayName.replaceFirstChar(Char::uppercase)

    private fun ProtectedAccess.meetsLevels(tool: InfernalToolsRow): Boolean =
        player.statBase(tool.gatherStat.internalName) >= tool.gatherLevel &&
            player.statBase(tool.processStat.internalName) >= tool.processLevel

    // UNVERIFIED: a recharge gives the same skills as the making (the wiki names Firemaking for all three tools)
    private fun ProtectedAccess.rewardExperience(tool: InfernalToolsRow) {
        statAdvance(tool.processStat.internalName, PROCESS_XP)
        statAdvance(tool.gatherStat.internalName, GATHER_XP)
    }

    private fun ProtectedAccess.check(tool: InfernalToolsRow, obj: InvObj?) {
        // UNVERIFIED: the words of the line (the wiki has the percentage)
        mes("Your infernal ${tool.noun} has ${charges.percentage(obj)}% of its charges remaining.")
    }

    private fun ProtectedAccess.toggle(tool: InfernalToolsRow) {
        val switchedOff = player.vars[tool.offSwitch] == 0
        vars[tool.offSwitch] = if (switchedOff) 1 else 0
        // UNVERIFIED: the lines of the toggle (guess)
        val now = if (switchedOff) "no longer" else "now"
        mes("Your infernal ${tool.noun} will $now ${tool.processText}.")
    }

    private companion object {
        private const val SMOULDERING_STONE = "obj.smouldering_stone"
        private const val PROCESS_XP = 350.0
        private const val GATHER_XP = 200.0
    }
}
