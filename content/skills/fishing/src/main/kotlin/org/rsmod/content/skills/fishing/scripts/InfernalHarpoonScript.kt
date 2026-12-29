package org.rsmod.content.skills.fishing.scripts

import jakarta.inject.Inject
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.righthand
import org.rsmod.api.player.stat.statBase
import org.rsmod.api.script.onOpHeld3
import org.rsmod.api.script.onOpHeld4
import org.rsmod.api.script.onOpHeldU
import org.rsmod.api.script.onOpWorn2
import org.rsmod.api.script.onOpWorn4
import org.rsmod.content.skills.fishing.InfernalHarpoonCharges
import org.rsmod.content.skills.fishing.InfernalHarpoonCharges.Companion.CHARGED
import org.rsmod.content.skills.fishing.InfernalHarpoonCharges.Companion.EMPTY
import org.rsmod.content.skills.fishing.InfernalHarpoonCharges.Companion.MAX_CHARGES
import org.rsmod.content.skills.fishing.keepsHarpoonedFishRaw
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.isType
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class InfernalHarpoonScript @Inject constructor(private val charges: InfernalHarpoonCharges) :
    PluginScript() {
    override fun ScriptContext.startup() {
        onOpHeldU(SMOULDERING_STONE, DRAGON_HARPOON) { createHarpoon(it.secondSlot) }
        onOpHeld3(CHARGED) { check(inv[it.slot]) }
        onOpWorn2(CHARGED) { check(player.righthand) }
        for (harpoon in listOf(CHARGED, EMPTY)) {
            onOpHeldU(SMOULDERING_STONE, harpoon) { recharge(it.secondSlot, SMOULDERING_STONE) }
            onOpHeldU(DRAGON_HARPOON, harpoon) { recharge(it.secondSlot, DRAGON_HARPOON) }
            onOpHeld4(harpoon) { toggle() }
            onOpWorn4(harpoon) { toggle() }
        }
    }

    private fun ProtectedAccess.createHarpoon(slot: Int) {
        if (player.statBase("stat.fishing") < FISHING_REQ) {
            mes("You need a Fishing level of $FISHING_REQ to make an infernal harpoon.")
            return
        }
        if (player.statBase("stat.cooking") < COOKING_REQ) {
            mes("You need a Cooking level of $COOKING_REQ to make an infernal harpoon.")
            return
        }
        if (!inv[slot].isType(DRAGON_HARPOON) || invDel(inv, SMOULDERING_STONE, 1).failure) {
            return
        }
        charges.fill(inv, slot)
        anim("seq.smouderstone_charge_harpoon")
        rewardExperience()
        mes("You combine the smouldering stone with your dragon harpoon.")
    }

    private fun ProtectedAccess.recharge(slot: Int, material: String) {
        val harpoon = inv[slot]
        if (!harpoon.isType(CHARGED) && !harpoon.isType(EMPTY)) {
            return
        }
        // UNVERIFIED: a charged harpoon is filled up to 5,000, not past it (the wiki: "adding 5,000 charges")
        if (charges.left(harpoon) >= MAX_CHARGES) {
            // UNVERIFIED: the line of a full harpoon (guess)
            mes("Your infernal harpoon is already fully charged.")
            return
        }
        if (invDel(inv, material, 1).failure) {
            return
        }
        charges.fill(inv, slot)
        anim("seq.smouderstone_recharge_harpoon")
        rewardExperience()
        // UNVERIFIED: the line of a recharge (guess)
        mes("You recharge your infernal harpoon.")
    }

    // UNVERIFIED: a recharge gives Cooking experience as the making does (the wiki names Firemaking for all three tools)
    private fun ProtectedAccess.rewardExperience() {
        statAdvance("stat.cooking", COOKING_XP)
        statAdvance("stat.fishing", FISHING_XP)
    }

    private fun ProtectedAccess.check(harpoon: InvObj?) {
        // UNVERIFIED: the words of the line (the wiki has the percentage)
        mes("Your infernal harpoon has ${charges.percentage(harpoon)}% of its charges remaining.")
    }

    private fun ProtectedAccess.toggle() {
        player.keepsHarpoonedFishRaw = !player.keepsHarpoonedFishRaw
        // UNVERIFIED: the lines of the toggle (guess)
        mes(
            if (player.keepsHarpoonedFishRaw) {
                "Your infernal harpoon will no longer cook the fish you catch."
            } else {
                "Your infernal harpoon will now cook the fish you catch."
            }
        )
    }

    private companion object {
        private const val SMOULDERING_STONE = "obj.smouldering_stone"
        private const val DRAGON_HARPOON = "obj.dragon_harpoon"
        private const val FISHING_REQ = 75
        private const val COOKING_REQ = 85
        private const val COOKING_XP = 350.0
        private const val FISHING_XP = 200.0
    }
}
