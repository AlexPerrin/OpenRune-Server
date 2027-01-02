package org.rsmod.content.interfaces.grandexchange

import dev.openrune.ServerCacheManager
import jakarta.inject.Inject
import net.rsprot.protocol.game.outgoing.misc.player.UpdateStockMarketSlotV2.ResetStockMarketSlot
import net.rsprot.protocol.game.outgoing.misc.player.UpdateStockMarketSlotV2.SetStockMarketSlot
import org.rsmod.api.player.output.VarpSync
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.output.updateStockMarketSlot
import org.rsmod.api.utils.format.formatAmount
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory

class OfferUpdates @Inject constructor(private val book: OfferBook, private val store: OfferStore) {
    fun login(player: Player) {
        val account = book[player]
        account.ticksOnline = 0
        for (index in account.slots.indices) {
            val slot = account.slots[index]
            if (slot != null) {
                val ended = slot.offer.finished && slot.offer.told
                slot.moveTo(if (ended) OfferStage.Finished else OfferStage.Updated)
                sendFee(player, index, slot.offer.fee)
            }
            player.boxOf(index).show(slot?.offer)
            send(player, index)
        }
    }

    fun tick(player: Player) {
        val account = book[player]
        for (index in account.slots.indices) {
            val slot = account.slots[index] ?: continue
            if (slot.changedThisTick) {
                slot.changedThisTick = false
            } else {
                advance(player, account, index, slot)
            }
        }
        account.ticksOnline++
    }

    private fun advance(player: Player, account: OfferAccount, index: Int, slot: OfferSlot) {
        when {
            !slot.offer.told -> announce(player, index, slot)
            slot.stage == OfferStage.Finished -> if (slot.offer.collected) {
                clear(player, index)
                store.save(player, setOf(account))
            }
            slot.stage == OfferStage.Open ->
                if (account.ticksOnline % RESEND_TICKS == 1) send(player, index)
            slot.offer.finished -> {
                slot.stage = OfferStage.Finished
                slot.changedThisTick = slot.offer.collected
                player.boxOf(index).show(slot.offer)
                send(player, index)
            }
            else -> {
                slot.stage = OfferStage.Open
                send(player, index)
            }
        }
    }

    private fun announce(player: Player, index: Int, slot: OfferSlot) {
        slot.offer = slot.offer.told()
        slot.stage = OfferStage.Updated
        if (!player.ui.containsModal("interface.ge_offers")) {
            player.mes(slot.offer.progress())
        }
        sendFee(player, index, slot.offer.fee)
        player.boxOf(index).show(slot.offer)
        send(player, index)
    }

    private fun Offer.progress(): String {
        val name = type.name
        if (finished) {
            val verb = if (sell) "selling" else "buying"
            return "<col=006000>Grand Exchange: Finished $verb ${done.formatAmount} x $name.</col>"
        }
        val verb = if (sell) "Sold" else "Bought"
        return "<col=006060>Grand Exchange: $verb ${done.formatAmount} / ${count.formatAmount} " +
            "x $name.</col>"
    }

    fun clear(player: Player, index: Int) {
        book[player].slots[index] = null
        send(player, index)
    }

    fun send(player: Player, index: Int) {
        val slot = book[player].slots[index]
        val update =
            if (slot == null) {
                ResetStockMarketSlot
            } else {
                val offer = slot.offer
                SetStockMarketSlot(
                    status = slot.stage.status or if (offer.sell) SELL_FLAG else 0,
                    obj = offer.type.id,
                    price = offer.price,
                    count = offer.count,
                    completedCount = offer.toldDone,
                    completedGold = offer.toldGold,
                )
            }
        player.updateStockMarketSlot(index, update)
    }

    fun sendFee(player: Player, index: Int, fee: Long) {
        VarpSync.writeVarp(player, checkNotNull(ServerCacheManager.getVarp(FEE_VARPS[index])), fee)
    }

    companion object {
        private const val SELL_FLAG = 8
        private const val RESEND_TICKS = 1500

        private val FEE_VARPS =
            listOf(
                "varp.ge_tax_slot_long_0",
                "varp.ge_tax_slot_long_1",
                "varp.ge_tax_slot_long_2",
                "varp.ge_tax_slot_long_3",
                "varp.ge_tax_slot_long_4",
                "varp.ge_tax_slot_long_5",
                "varp.ge_tax_slot_long_6",
                "varp.ge_tax_slot_long_7",
            )

        private val BOX_INVS =
            listOf(
                "inv.tradingpost_sell_0",
                "inv.tradingpost_sell_1",
                "inv.tradingpost_sell_2",
                "inv.tradingpost_sell_3",
                "inv.tradingpost_sell_4",
                "inv.tradingpost_sell_5",
                "inv.ge_collect_6",
                "inv.ge_collect_7",
            )

        fun Player.boxOf(index: Int): Inventory = invMap.getOrPut(BOX_INVS[index])

        fun Inventory.show(offer: Offer?) {
            if (offer == null) {
                indices.forEach { this[it] = null }
                return
            }
            show(offer.obj, offer.items)
            show("obj.coins", minOf(offer.coins, Int.MAX_VALUE.toLong()).toInt())
        }

        private fun Inventory.show(obj: String, count: Int) {
            val shown = if (count == 0) null else InvObj(obj, count)
            val held = indices.firstOrNull { this[it]?.gameval == obj }
            val place = held ?: indices.firstOrNull { this[it] == null } ?: return
            if (this[place] != shown) {
                this[place] = shown
            }
        }
    }
}
