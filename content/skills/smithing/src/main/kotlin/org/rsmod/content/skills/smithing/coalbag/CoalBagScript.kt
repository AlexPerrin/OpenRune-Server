package org.rsmod.content.skills.smithing.coalbag

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.api.player.events.interact.HeldBanksideEvents
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onEvent
import org.rsmod.api.script.onOpHeld1
import org.rsmod.api.script.onOpHeld2
import org.rsmod.api.script.onOpHeld3
import org.rsmod.api.script.onOpHeld4
import org.rsmod.api.script.onProtectedEvent
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class CoalBagScript : PluginScript() {

    override fun ScriptContext.startup() {
        listOf("obj.coal_bag", "obj.coal_bag_open").forEach { bag ->
            onOpHeld1(bag) { fillBag() }
            onOpHeld3(bag) { checkBag() }
            onOpHeld4(bag) { emptyBag() }
            onEvent<HeldBanksideEvents.EmptyContainer>(bag.asRSCM(RSCMType.OBJ)) {
                emptyIntoBank(player, deposit)
            }
            onProtectedEvent<HeldBanksideEvents.Type>(bag.asRSCM(RSCMType.OBJ)) {
                if (CoalBag.storedAmount(player) > 0) {
                    emptyIntoBank(player, it.deposit)
                } else {
                    fillFromBank(it.withdraw)
                }
            }
        }

        onOpHeld2("obj.coal_bag") { openBag() }
        onOpHeld2("obj.coal_bag_open") { closeBag() }
    }

    private fun ProtectedAccess.fillBag() {
        val freeSpace = CoalBag.freeSpace(player)
        if (freeSpace <= 0) {
            mes("Your coal bag is full.")
            return
        }

        val coalInInv = inv.physicalCount("obj.coal")
        if (coalInInv <= 0) {
            mes("You don't have any coal to fill your coal bag with.")
            return
        }

        val toDeposit = minOf(coalInInv, freeSpace)
        if (invDel(inv, "obj.coal", toDeposit, ignoreVirtualStorage = true).success) {
            CoalBag.addStored(player, toDeposit)
            mes("You fill the coal bag with $toDeposit coal.")
        }
    }

    private fun emptyIntoBank(player: Player, deposit: (String, Int) -> Int) {
        CoalBag.removeStored(player, deposit("obj.coal", CoalBag.storedAmount(player)))
    }

    private fun ProtectedAccess.fillFromBank(withdraw: (String, Int) -> Int) {
        val withdrawn = withdraw("obj.coal", CoalBag.freeSpace(player))
        if (withdrawn == 0) {
            // UNVERIFIED: the line without coal in the bank (guess: that of the inventory's Fill).
            mes("You don't have any coal to fill your coal bag with.")
            return
        }
        CoalBag.addStored(player, withdrawn)
        // UNVERIFIED: the line for one piece (guess: from "The coal bag still contains one piece of coal.").
        val pieces = if (withdrawn == 1) "one piece" else "$withdrawn pieces"
        mes("The coal bag contains $pieces of coal.")
    }

    private fun ProtectedAccess.emptyBag() {
        val current = CoalBag.storedAmount(player)
        if (current <= 0) {
            mes("Your coal bag is empty.")
            return
        }

        val added = invAdd(inv, "obj.coal", current, strict = false, ignoreVirtualStorage = true).completed()
        if (added <= 0) {
            mes("You don't have any free space in your inventory.")
            return
        }

        CoalBag.removeStored(player, added)
        mes("You empty $added coal from the coal bag.")
    }

    private fun ProtectedAccess.checkBag() {
        val current = CoalBag.storedAmount(player)
        if (current <= 0) {
            mes("Your coal bag is empty.")
            return
        }

        val capacity = CoalBag.capacity(player)
        mes("Your coal bag contains $current of $capacity coal.")
    }

    private fun ProtectedAccess.openBag() {
        invReplace(inv, "obj.coal_bag", 1, "obj.coal_bag_open")
    }

    private fun ProtectedAccess.closeBag() {
        invReplace(inv, "obj.coal_bag_open", 1, "obj.coal_bag")
    }
}
