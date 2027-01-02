package org.rsmod.content.interfaces.grandexchange

import dev.openrune.ServerCacheManager
import dev.openrune.types.ItemServerType
import dev.openrune.types.aconverted.interf.IfButtonOp
import jakarta.inject.Inject
import org.rsmod.api.invtx.invAdd
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.content.interfaces.bank.bankAddSlot
import org.rsmod.content.interfaces.bank.growBankMainTab
import org.rsmod.content.interfaces.grandexchange.OfferUpdates.Companion.boxOf
import org.rsmod.content.interfaces.grandexchange.OfferUpdates.Companion.show

class OfferCollection
@Inject
constructor(
    private val book: OfferBook,
    private val store: OfferStore,
    private val updates: OfferUpdates,
) {
    fun ProtectedAccess.collect(slot: Int, place: Int, op: IfButtonOp) {
        val shown = player.boxOf(slot)[place] ?: return
        val asNote = if (shown.count == 1) op == IfButtonOp.Op2 else op == IfButtonOp.Op1
        val isCoins = shown.gameval == "obj.coins"
        take(listOf(slot), toBank = op == IfButtonOp.Op3, items = !isCoins, coins = isCoins) { asNote }
    }

    fun ProtectedAccess.collectAll(toBank: Boolean) {
        val slots = book[player].slots.indices.toList()
        take(slots, toBank, items = true, coins = true) { it > 1 }
    }

    private fun ProtectedAccess.take(
        slots: List<Int>,
        toBank: Boolean,
        items: Boolean,
        coins: Boolean,
        asNotes: (Int) -> Boolean,
    ) {
        if (store.isRejecting()) {
            mes(GrandExchangeScript.UNAVAILABLE)
            return
        }
        val account = book[player]
        var wanted = 0L
        var takenItems = 0L
        var takenCoins = 0L
        for (index in slots) {
            val slot = account.slots[index] ?: continue
            val offer = slot.offer
            val addedItems = if (items) give(offer.type, offer.items, toBank, asNotes(offer.items)) else 0
            val addedCoins = if (coins) give(COINS, offer.coins.toStack(), toBank, asNote = false) else 0
            slot.offer = offer.copy(items = offer.items - addedItems, coins = offer.coins - addedCoins)
            player.boxOf(index).show(slot.offer)
            if (items) wanted += offer.items
            if (coins) wanted += offer.coins
            takenItems += addedItems
            takenCoins += addedCoins
        }
        if (wanted == 0L) {
            return
        }
        if (takenItems + takenCoins == 0L) {
            // UNVERIFIED: both refusals (the official lines for a full inventory and a full bank).
            mes(if (toBank) "You don't have enough space in your bank." else "You don't have enough inventory space.")
            return
        }
        if (takenCoins > 0) soundSynth("synth.ge_collect_coins", delay = if (takenItems > 0) 5 else 0)
        if (takenItems > 0) soundSynth("synth.ge_collect_items")
        for (index in slots) {
            val slot = account.slots[index] ?: continue
            if (slot.stage == OfferStage.Finished && slot.offer.collected) {
                updates.clear(player, index)
            }
        }
        store.save(player, setOf(account))
    }

    private fun ProtectedAccess.give(
        type: ItemServerType,
        count: Int,
        toBank: Boolean,
        asNote: Boolean,
    ): Int =
        when {
            count == 0 -> 0
            toBank -> bank(type, count)
            else ->
                player
                    .invAdd(inv, type.id, count, strict = false, cert = asNote && type.canCert)
                    .completed()
        }

    private fun ProtectedAccess.bank(type: ItemServerType, count: Int): Int {
        val place = player.bankAddSlot(type.id) ?: return 0
        val added = player.invAdd(bank, type.id, count, slot = place.slot, strict = false).completed()
        if (added > 0 && place.appendsToMain) {
            player.growBankMainTab(1)
        }
        return added
    }

    private fun Long.toStack(): Int = minOf(this, Int.MAX_VALUE.toLong()).toInt()

    private companion object {
        private val COINS: ItemServerType
            get() = checkNotNull(ServerCacheManager.getItem("obj.coins"))
    }
}
