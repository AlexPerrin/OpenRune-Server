package org.rsmod.content.skills.fishing.scripts

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.config.constants
import org.rsmod.api.config.refs.params
import org.rsmod.api.invtx.add
import org.rsmod.api.invtx.delete
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.api.player.events.interact.HeldBanksideEvents
import org.rsmod.api.player.events.interact.HeldObjEvents
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onEvent
import org.rsmod.api.script.onOpHeld1
import org.rsmod.api.script.onOpHeld2
import org.rsmod.api.script.onOpHeld3
import org.rsmod.api.script.onOpHeld4
import org.rsmod.api.script.onOpHeld5
import org.rsmod.api.script.onOpHeldU
import org.rsmod.api.script.onOpWorn2
import org.rsmod.api.script.onOpWorn3
import org.rsmod.content.interfaces.bank.bankAdd
import org.rsmod.content.skills.fishing.FishBarrel
import org.rsmod.content.skills.fishing.FishBarrel.BARREL_CLOSED
import org.rsmod.content.skills.fishing.FishBarrel.BARREL_OPEN
import org.rsmod.content.skills.fishing.FishBarrel.SACK_CLOSED
import org.rsmod.content.skills.fishing.FishBarrel.SACK_OPEN
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.Inventory
import org.rsmod.game.type.getInvObj
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class FishBarrelScript @Inject constructor() : PluginScript() {
    override fun ScriptContext.startup() {
        for (barrel in ALL_BARRELS) {
            onOpHeld1(barrel) { fill() }
            onOpHeld5(barrel) { destroy(it) }
            onEvent<HeldBanksideEvents.Type>(barrel.asRSCM(RSCMType.OBJ)) { emptyIntoBank(player) }
            onEvent<HeldBanksideEvents.EmptyContainer>(barrel.asRSCM(RSCMType.OBJ)) {
                emptyContents(player, deposit)
            }
        }
        for (barrel in PLAIN_BARRELS) {
            onOpHeld2(barrel) { check(barrel) }
            onOpHeld4(barrel) { empty() }
        }
        onOpHeld3(BARREL_CLOSED) { swap(inv, it.slot, BARREL_CLOSED, BARREL_OPEN) }
        onOpHeld3(BARREL_OPEN) { swap(inv, it.slot, BARREL_OPEN, BARREL_CLOSED) }

        onOpHeld3(SACK_CLOSED) { configure(it.slot, SACK_CLOSED, BARREL_CLOSED) }
        onOpHeld3(SACK_OPEN) { configure(it.slot, SACK_OPEN, BARREL_OPEN) }
        onOpHeld4(SACK_CLOSED) { swap(inv, it.slot, SACK_CLOSED, SACK_OPEN) }
        onOpHeld4(SACK_OPEN) { swap(inv, it.slot, SACK_OPEN, SACK_CLOSED) }
        onOpWorn2(SACK_CLOSED) { check(SACK_CLOSED) }
        onOpWorn2(SACK_OPEN) { check(SACK_OPEN) }
        onOpWorn3(SACK_CLOSED) { swap(worn, it.slot, SACK_CLOSED, SACK_OPEN) }
        onOpWorn3(SACK_OPEN) { swap(worn, it.slot, SACK_OPEN, SACK_CLOSED) }

        onOpHeldU(FISH_SACK, BARREL_CLOSED) { combine(BARREL_CLOSED, SACK_CLOSED) }
        onOpHeldU(FISH_SACK, BARREL_OPEN) { combine(BARREL_OPEN, SACK_OPEN) }
    }

    private fun ProtectedAccess.combine(barrel: String, sackBarrel: String) {
        val combined =
            player.invTransaction(inv) {
                val target = select(inv)
                delete(target, FISH_SACK.asRSCM(RSCMType.OBJ), count = 1)
                delete(target, barrel.asRSCM(RSCMType.OBJ), count = 1)
                add(target, sackBarrel.asRSCM(RSCMType.OBJ), count = 1)
            }
        if (combined.success) {
            mes("You combine your fish barrel and fish sack to make a fish sack barrel.")
        }
    }

    private suspend fun ProtectedAccess.configure(slot: Int, sackBarrel: String, barrel: String) {
        // UNVERIFIED: the two choices' words and order (the wiki names the check and "Dismantle").
        val dismantle = choice2("Check", false, "Dismantle", true)
        if (dismantle) {
            dismantle(slot, sackBarrel, barrel)
        } else {
            check(sackBarrel)
        }
    }

    private fun ProtectedAccess.dismantle(slot: Int, sackBarrel: String, barrel: String) {
        if (inv[slot]?.id != sackBarrel.asRSCM(RSCMType.OBJ)) {
            return
        }
        val dismantled =
            player.invTransaction(inv) {
                val target = select(inv)
                delete(target, sackBarrel.asRSCM(RSCMType.OBJ), count = 1, slot = slot)
                add(target, barrel.asRSCM(RSCMType.OBJ), count = 1, slot = slot)
                add(target, FISH_SACK.asRSCM(RSCMType.OBJ), count = 1)
            }
        // UNVERIFIED: the message with no free slot (the server's own for it).
        mes(
            if (dismantled.success) "You dismantle your fish sack barrel."
            else constants.dm_invspace
        )
    }

    private fun emptyIntoBank(player: Player) {
        val store = FishBarrel.contents(player)
        if (store.isEmpty()) {
            player.mes("The fish barrel is empty.")
            return
        }
        val iterator = store.entries.iterator()
        var full = false
        while (iterator.hasNext()) {
            val entry = iterator.next()
            val type = checkNotNull(ServerCacheManager.getItem(entry.key))
            val added = player.bankAdd(type, entry.value)
            if (added >= entry.value) {
                iterator.remove()
            } else {
                entry.setValue(entry.value - added)
                full = true
            }
        }
        // UNVERIFIED: Bank capacity message (guess).
        player.mes(
            if (full) "You don't have enough space in your bank account."
            else "You empty the fish barrel into your bank."
        )
    }

    private fun emptyContents(player: Player, deposit: (String, Int) -> Int) {
        val store = FishBarrel.contents(player)
        for (fish in store.keys.toList()) {
            val count = store.getValue(fish)
            val left = count - deposit(fish, count)
            if (left > 0) store[fish] = left else store.remove(fish)
        }
    }

    private fun ProtectedAccess.contents(): MutableMap<String, Int> = FishBarrel.contents(player)

    private fun MutableMap<String, Int>.total(): Int = values.sum()

    private fun ProtectedAccess.fill() {
        val store = contents()
        if (store.total() >= FishBarrel.CAPACITY) {
            mes(FishBarrelMessages.FULL)
            return
        }
        var filled = false
        val held = inv.mapNotNull { it?.let(::getInvObj) }.filter(FishBarrel::stores)
        for (name in held.map { it.internalName }.distinct()) {
            if (store.total() >= FishBarrel.CAPACITY) break
            val have = invTotal(inv, name)
            val room = FishBarrel.CAPACITY - store.total()
            val move = minOf(have, room)
            if (move <= 0) break
            invDel(inv, name, move, ignoreVirtualStorage = true)
            store[name] = (store[name] ?: 0) + move
            filled = true
        }
        mes(if (filled) "You fill the fish barrel." else "You have no raw fish to store, or the barrel is full.")
    }

    private fun ProtectedAccess.empty() {
        val store = contents()
        if (store.isEmpty()) {
            mes("The fish barrel is empty.")
            return
        }
        val iterator = store.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            val added =
                invAdd(inv, entry.key, entry.value, strict = false, ignoreVirtualStorage = true).completed()
            if (added >= entry.value) {
                iterator.remove()
            } else {
                entry.setValue(entry.value - added)
                mes("You don't have enough inventory space to empty the whole barrel.")
                return
            }
        }
        mes("You empty the fish barrel.")
    }

    private suspend fun ProtectedAccess.check(barrel: String) {
        val entries =
            contents().map { (name, count) ->
                val display = ServerCacheManager.getItem(name)?.name ?: name
                display to count
            }
        for (text in FishBarrelMessages.checkTexts(entries)) {
            objbox(barrel, text)
        }
    }

    private suspend fun ProtectedAccess.destroy(event: HeldObjEvents.Op5) {
        val barrel = RSCM.getReverseMapping(RSCMType.OBJ, event.type.id)
        val type = event.type
        val header = type.param(params.destroy_note_title)
        // The fish barrel's note has an empty variant (wiki infobox); the sack barrel's has one.
        val text =
            if (contents().isEmpty() && barrel in PLAIN_BARRELS) {
                FishBarrelMessages.DESTROY_EMPTY
            } else {
                type.param(params.destroy_note_desc)
            }
        if (!confirmDestroy(barrel, event.obj.count, header, text)) {
            return
        }
        val result = invDel(event.inventory, barrel, count = event.obj.count, slot = event.slot)
        if (!result.success) {
            return
        }
        // Barrels share one store; it goes with the last barrel the player holds.
        if (ALL_BARRELS.none { it in inv || it in worn }) {
            player.attr.remove(FishBarrel.CONTENTS)
        }
    }

    private fun ProtectedAccess.swap(inventory: Inventory, slot: Int, from: String, into: String) {
        if (inventory[slot]?.id != from.asRSCM(RSCMType.OBJ)) {
            return
        }
        val type = ServerCacheManager.getItem(into.asRSCM(RSCMType.OBJ)) ?: return
        if (invReplaceSlot(inventory, slot, 1, type).failure) {
            return
        }
        if (inventory === worn) {
            rebuildAppearance()
        }
        val opened = into == BARREL_OPEN || into == SACK_OPEN
        mes(if (opened) "You open the fish barrel." else "You close the fish barrel.")
    }

    private companion object {
        private const val FISH_SACK = "obj.fish_sack"

        private val ALL_BARRELS = listOf(BARREL_CLOSED, BARREL_OPEN, SACK_CLOSED, SACK_OPEN)
        private val PLAIN_BARRELS = setOf(BARREL_CLOSED, BARREL_OPEN)
    }
}
