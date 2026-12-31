package org.rsmod.content.skills.infernal

import dev.openrune.ServerCacheManager
import dev.openrune.definition.type.VarBitType
import jakarta.inject.Inject
import org.rsmod.api.obj.charges.ObjChargeManager
import org.rsmod.api.player.output.mes
import org.rsmod.api.table.InfernalToolsRow
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.game.inv.isType

internal val InfernalToolsRow.offSwitch: VarBitType
    get() = checkNotNull(ServerCacheManager.getVarbit(switchedOff))

class InfernalToolCharges @Inject constructor(private val charges: ObjChargeManager) {
    fun works(player: Player, tool: InfernalToolsRow): Boolean =
        player.vars[tool.offSwitch] == 0 && player.chargedTool(tool) != null

    fun left(obj: InvObj?): Int = charges.getCharges(obj, CHARGES)

    fun percentage(obj: InvObj?): Int = left(obj) * 100 / MAX_CHARGES

    fun spend(player: Player, tool: InfernalToolsRow) {
        val (inventory, slot) = player.chargedTool(tool) ?: return
        val left = left(inventory[slot]) - 1
        if (left > 0) {
            charges.setValue(inventory, slot, CHARGES, left)
            return
        }
        inventory[slot] = InvObj(tool.empty)
        if (inventory === player.worn) {
            player.rebuildAppearance()
        }
        // UNVERIFIED: the line of the last charge (the wiki has it highlighted, and not its words)
        player.mes("<col=ff0000>Your infernal ${tool.noun} has run out of charges.</col>")
    }

    fun fill(inventory: Inventory, slot: Int, tool: InfernalToolsRow) {
        inventory[slot] = InvObj(tool.charged)
        charges.setValue(inventory, slot, CHARGES, MAX_CHARGES)
    }

    private fun Player.chargedTool(tool: InfernalToolsRow): Pair<Inventory, Int>? =
        listOf(worn, inv).firstNotNullOfOrNull { inventory ->
            inventory.indices
                .firstOrNull { inventory[it].isType(tool.charged) && left(inventory[it]) > 0 }
                ?.let { inventory to it }
        }

    companion object {
        const val INFERNAL_AXE = "dbrow.infernal_tool_axe"
        const val INFERNAL_PICKAXE = "dbrow.infernal_tool_pickaxe"
        const val INFERNAL_HARPOON = "dbrow.infernal_tool_harpoon"
        const val MAX_CHARGES = 5_000
        private const val CHARGES = "varobj.charges_16383"
    }
}
