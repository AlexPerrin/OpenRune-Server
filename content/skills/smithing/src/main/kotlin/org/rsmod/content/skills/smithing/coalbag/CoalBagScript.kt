package org.rsmod.content.skills.smithing.coalbag

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.api.config.refs.params
import org.rsmod.api.player.events.interact.HeldBanksideEvents
import org.rsmod.api.player.events.interact.HeldDropEvents
import org.rsmod.api.player.events.interact.HeldObjEvents
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onEvent
import org.rsmod.api.script.onOpHeld1
import org.rsmod.api.script.onOpHeld2
import org.rsmod.api.script.onOpHeld3
import org.rsmod.api.script.onOpHeld4
import org.rsmod.api.script.onOpHeld5
import org.rsmod.api.script.onProtectedEvent
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class CoalBagScript : PluginScript() {

    override fun ScriptContext.startup() {
        listOf("obj.coal_bag", "obj.coal_bag_open").forEach { bag ->
            onOpHeld1(bag) { fillBag() }
            onOpHeld3(bag) { mesContents() }
            onOpHeld4(bag) { emptyBag() }
            onOpHeld5(bag) { destroyBag(bag, it) }
            onEvent<HeldBanksideEvents.EmptyContainer>(bag.asRSCM(RSCMType.OBJ)) {
                emptyIntoBank(player, deposit)
            }
            onProtectedEvent<HeldBanksideEvents.Type>(bag.asRSCM(RSCMType.OBJ)) {
                if (CoalBag.storedAmount(player) > 0) {
                    if (emptyIntoBank(player, it.deposit) > 0) {
                        // UNVERIFIED: the line of the bank's Empty (guess: that of the inventory's Empty).
                        mesLeft()
                    }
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
            // UNVERIFIED: the line of a full bag (guess: a public bot script matches "The coal bag can hold only 27").
            mes("The coal bag can hold only ${CoalBag.capacity(player)} pieces of coal.")
            return
        }

        val coalInInv = inv.physicalCount("obj.coal")
        if (coalInInv <= 0) {
            mesNoCoal()
            return
        }

        val toDeposit = minOf(coalInInv, freeSpace)
        if (invDel(inv, "obj.coal", toDeposit, ignoreVirtualStorage = true).success) {
            CoalBag.addStored(player, toDeposit)
            mesContents()
        }
    }

    private fun emptyIntoBank(player: Player, deposit: (String, Int) -> Int): Int =
        CoalBag.removeStored(player, deposit("obj.coal", CoalBag.storedAmount(player)))

    private fun ProtectedAccess.fillFromBank(withdraw: (String, Int) -> Int) {
        val withdrawn = withdraw("obj.coal", CoalBag.freeSpace(player))
        if (withdrawn == 0) {
            mesNoCoal()
            return
        }
        CoalBag.addStored(player, withdrawn)
        mesContents()
    }

    private fun ProtectedAccess.emptyBag() {
        val current = CoalBag.storedAmount(player)
        if (current <= 0) {
            mesContents()
            return
        }

        val added = invAdd(inv, "obj.coal", current, strict = false, ignoreVirtualStorage = true).completed()
        if (added <= 0) {
            // UNVERIFIED: the line without a free slot (guess: the game's general line).
            mes("You don't have enough inventory space.")
            return
        }

        CoalBag.removeStored(player, added)
        mesLeft()
    }

    private suspend fun ProtectedAccess.destroyBag(bag: String, op: HeldObjEvents.Op5) {
        if (CoalBag.storedAmount(player) > 0) {
            // UNVERIFIED: the refusal's line (guess: from "You need to empty your coin pouches before you can continue pickpocketing.").
            mes("You need to empty the coal bag before you can destroy it.")
            return
        }
        val title = op.type.param(params.destroy_note_title)
        if (!confirmDestroy(bag, op.obj.count, title, op.type.param(params.destroy_note_desc))) {
            return
        }
        if (invDel(op.inventory, bag, op.obj.count, slot = op.slot).success) {
            publish(HeldDropEvents.Destroy(player, op.slot, op.obj, bag))
        }
    }

    private fun ProtectedAccess.mesNoCoal() {
        // UNVERIFIED: the line without coal (guess: from "You do not have any essence to fill your pouch with.").
        mes("You don't have any coal to fill your coal bag with.")
    }

    private fun ProtectedAccess.mesContents() {
        val stored = CoalBag.storedAmount(player)
        // UNVERIFIED: the line of Check and of the inventory's Fill (guess: that of the bank's Fill).
        mes(if (stored == 0) "The coal bag is empty." else "The coal bag contains ${pieces(stored)} of coal.")
    }

    private fun ProtectedAccess.mesLeft() {
        val stored = CoalBag.storedAmount(player)
        mes(if (stored == 0) "The coal bag is now empty." else "The coal bag still contains ${pieces(stored)} of coal.")
    }

    // UNVERIFIED: "contains one piece" and "still contains N pieces" (guess: from the recorded lines with the other count).
    private fun pieces(count: Int): String = if (count == 1) "one piece" else "$count pieces"

    private fun ProtectedAccess.openBag() {
        invReplace(inv, "obj.coal_bag", 1, "obj.coal_bag_open")
    }

    private fun ProtectedAccess.closeBag() {
        invReplace(inv, "obj.coal_bag_open", 1, "obj.coal_bag")
    }
}
