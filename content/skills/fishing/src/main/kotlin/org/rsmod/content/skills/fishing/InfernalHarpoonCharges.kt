package org.rsmod.content.skills.fishing

import jakarta.inject.Inject
import org.rsmod.api.obj.charges.ObjChargeManager
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.game.inv.isType

internal var Player.keepsHarpoonedFishRaw by boolVarBit("varbit.infernal_harpoon_keeps_raw")

class InfernalHarpoonCharges @Inject constructor(private val charges: ObjChargeManager) {
    fun cooks(player: Player): Boolean = !player.keepsHarpoonedFishRaw && player.chargedHarpoon() != null

    fun left(harpoon: InvObj?): Int = charges.getCharges(harpoon, CHARGES)

    fun percentage(harpoon: InvObj?): Int = left(harpoon) * 100 / MAX_CHARGES

    fun spend(player: Player) {
        val (inventory, slot) = player.chargedHarpoon() ?: return
        val left = left(inventory[slot]) - 1
        if (left > 0) {
            charges.setValue(inventory, slot, CHARGES, left)
            return
        }
        inventory[slot] = InvObj(EMPTY)
        if (inventory === player.worn) {
            player.rebuildAppearance()
        }
        // UNVERIFIED: the line of the last charge (the wiki has it highlighted, and not its words)
        player.mes("<col=ff0000>Your infernal harpoon has run out of charges.</col>")
    }

    fun fill(inventory: Inventory, slot: Int) {
        inventory[slot] = InvObj(CHARGED)
        charges.setValue(inventory, slot, CHARGES, MAX_CHARGES)
    }

    private fun Player.chargedHarpoon(): Pair<Inventory, Int>? =
        listOf(worn, inv).firstNotNullOfOrNull { inventory ->
            inventory.indices
                .firstOrNull { inventory[it].isType(CHARGED) && left(inventory[it]) > 0 }
                ?.let { inventory to it }
        }

    companion object {
        const val CHARGED = "obj.infernal_harpoon"
        const val EMPTY = "obj.infernal_harpoon_empty"
        const val MAX_CHARGES = 5_000
        private const val CHARGES = "varobj.charges_16383"
    }
}
