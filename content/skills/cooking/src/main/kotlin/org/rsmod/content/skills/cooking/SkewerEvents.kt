package org.rsmod.content.skills.cooking

import dev.openrune.rscm.RSCM.asRSCM
import org.rsmod.api.invtx.InvCost
import org.rsmod.api.invtx.invConsumeAndAdd
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.stat.cookingLvl
import org.rsmod.api.player.stat.firemakingLvl
import org.rsmod.api.script.onOpHeldU
import org.rsmod.api.table.cooking.CookingFoodsRow
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class SkewerEvents : PluginScript() {

    override fun ScriptContext.startup() {
        CookingFoodsRow.all().forEach { food ->
            val meat = food.spitMeat ?: return@forEach
            onOpHeldU("obj.spit_iron", meat.internalName) { skewer(food, meat.id) }
        }
    }

    private fun ProtectedAccess.skewer(food: CookingFoodsRow, meat: Int) {
        if (!hasFiremakingLevel(food, "skewer") || !hasCookingLevel(food, "skewer")) return
        val consume = listOf(InvCost("obj.spit_iron".asRSCM(), 1), InvCost(meat, 1))
        if (player.invConsumeAndAdd(inv, consume, food.raw.id, 1).failure) return
        // UNVERIFIED: the meat's name (seen: "You skewer the chompy bird meat.")
        spam("You skewer the ${food.spitMeatName}.")
    }
}

internal fun ProtectedAccess.hasRoastLevels(food: CookingFoodsRow): Boolean =
    hasCookingLevel(food, "cook") && hasFiremakingLevel(food, "cook")

private fun ProtectedAccess.hasCookingLevel(food: CookingFoodsRow, verb: String): Boolean {
    if (player.cookingLvl >= food.level) return true
    mes("You need a Cooking level of ${food.level} to $verb the ${food.spitMeatName}.")
    return false
}

private fun ProtectedAccess.hasFiremakingLevel(food: CookingFoodsRow, verb: String): Boolean {
    if (player.firemakingLvl >= food.firemakingLevel) return true
    // UNVERIFIED: the line's words (the wiki has the level alone)
    mes("You need a Firemaking level of ${food.firemakingLevel} to $verb the ${food.spitMeatName}.")
    return false
}
