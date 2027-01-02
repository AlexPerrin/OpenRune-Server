package org.rsmod.content.interfaces.grandexchange

import dev.openrune.definition.type.widget.IfEvent
import dev.openrune.types.aconverted.interf.IfButtonOp
import jakarta.inject.Inject
import org.rsmod.api.game.process.GameLifecycle
import org.rsmod.api.player.ironman.IronmanActivity
import org.rsmod.api.player.ironman.IronmanRestrictions
import org.rsmod.api.player.output.ClientScripts.playerMember
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.startInvTransmit
import org.rsmod.api.player.stopInvTransmit
import org.rsmod.api.player.ui.ifOpenOverlay
import org.rsmod.api.player.ui.ifSetEvents
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.script.onApNpc3
import org.rsmod.api.script.onApNpc4
import org.rsmod.api.script.onEvent
import org.rsmod.api.script.onGameStartup
import org.rsmod.api.script.onIfClose
import org.rsmod.api.script.onIfModalButton
import org.rsmod.api.script.onIfOpen
import org.rsmod.api.script.onIfOverlayButton
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLoc3
import org.rsmod.api.script.onOpNpc3
import org.rsmod.api.script.onOpNpc4
import org.rsmod.api.script.onPlayerLogin
import org.rsmod.content.interfaces.bank.openCollectionBox
import org.rsmod.content.interfaces.grandexchange.OfferUpdates.Companion.boxOf
import org.rsmod.events.EventBus
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class GrandExchangeScript
@Inject
constructor(
    private val eventBus: EventBus,
    private val playerList: PlayerList,
    private val book: OfferBook,
    private val store: OfferStore,
    private val updates: OfferUpdates,
    private val setup: OfferSetup,
    private val collection: OfferCollection,
    private val history: TradeHistory,
) : PluginScript() {
    override fun ScriptContext.startup() {
        onGameStartup {
            store.load { stored ->
                book.load(stored)
                playerList.forEach(updates::login)
            }
        }
        onPlayerLogin {
            resetClientVars(player)
            if (book.isLoaded) {
                updates.login(player)
            }
        }
        onEvent<GameLifecycle.LateCycle> {
            if (!store.isRejecting()) {
                store.save(book.resume(System.currentTimeMillis()))
            }
            playerList.forEach(updates::tick)
        }

        for (clerk in CLERKS) {
            onOpNpc3(clerk) { openOffers() }
            onApNpc3(clerk) { if (isWithinApRange(it.npc, distance = 2)) openOffers() }
            onOpNpc4(clerk) { openHistory() }
            onApNpc4(clerk) { if (isWithinApRange(it.npc, distance = 2)) openHistory() }
        }
        onOpLoc1("loc.exchange_bank_wall_exchange") { openOffers() }
        onOpLoc3("loc.exchange_bank_wall_exchange") { openCollectionBox() }

        onIfClose("interface.ge_offers") {
            player.stopBoxTransmit()
            player.ifOpenOverlay("interface.inventory", SIDE_INVENTORY, eventBus)
        }
        onIfOpen("interface.ge_collect") {
            player.startBoxTransmit()
            for (component in COLLECT_COMPONENTS) {
                player.ifSetEvents(component, 3..4, *COLLECT_OPS)
            }
        }
        onIfClose("interface.ge_collect") { player.stopBoxTransmit() }

        bindOfferButtons()
        bindCollectButtons()
        bindHistoryButtons()
    }

    private fun ScriptContext.bindOfferButtons() {
        for ((slot, component) in INDEX_COMPONENTS.withIndex()) {
            onIfModalButton(component) { indexButton(slot, it.comsub, it.op) }
        }
        onIfModalButton("component.ge_offers:back") { with(setup) { showIndex() } }
        onIfModalButton("component.ge_offers:setup") { with(setup) { button(it.comsub, it.op) } }
        onIfModalButton("component.ge_offers:setup_confirm") { with(setup) { confirm() } }
        onIfModalButton("component.ge_offers:details_status") {
            val slot = with(setup) { selectedSlot() } ?: return@onIfModalButton
            if (it.comsub == 0) {
                abort(slot)
            }
        }
        onIfOverlayButton("component.ge_offers_side:items") {
            if (it.op == IfButtonOp.Op10) {
                objExamine(inv, it.comsub)
            } else {
                with(setup) { offerHeld(it.comsub) }
            }
        }
    }

    private fun ScriptContext.bindCollectButtons() {
        for ((slot, component) in COLLECT_COMPONENTS.withIndex()) {
            onIfModalButton(component) { collect(slot, it.comsub - 3, it.op) }
        }
        onIfModalButton("component.ge_offers:details_collect") {
            val slot = with(setup) { selectedSlot() } ?: return@onIfModalButton
            collect(slot, it.comsub - 2, it.op)
            if (book[player].slots[slot] == null) {
                with(setup) { showIndex() }
            }
        }
        onIfModalButton("component.ge_offers:collectall") {
            if (it.comsub == 0) {
                with(collection) { collectAll(toBank = it.op == IfButtonOp.Op2) }
                with(setup) { showInventory() }
            }
        }
        onIfModalButton("component.ge_collect:collect_inv") {
            with(collection) { collectAll(toBank = false) }
        }
        onIfModalButton("component.ge_collect:collect_bank") {
            with(collection) { collectAll(toBank = true) }
        }
    }

    private fun ScriptContext.bindHistoryButtons() {
        onIfModalButton("component.ge_offers:history") { openHistory() }
        onIfModalButton("component.ge_history:exchange") { openOffers() }
        onIfModalButton("component.ge_history:list") {
            val (trade, type) = history.at(player, it.comsub) ?: return@onIfModalButton
            if (it.op == IfButtonOp.Op10) {
                with(history) { examine(trade, type) }
            } else if (openOffers()) {
                with(setup) { buyAgain(type) }
            }
        }
    }

    private fun resetClientVars(player: Player) {
        for (varp in NO_OBJ_VARPS) {
            VarPlayerIntMapSetter.set(player, varp, -1)
        }
    }

    private fun ProtectedAccess.openHistory() {
        if (!book.isOpenTo(player)) {
            mes(UNAVAILABLE)
            return
        }
        with(history) { show() }
    }

    private fun ProtectedAccess.openOffers(): Boolean {
        if (IronmanRestrictions.block(player, IronmanActivity.GRAND_EXCHANGE)) {
            return false
        }
        if (!book.isOpenTo(player)) {
            mes(UNAVAILABLE)
            return false
        }
        player.startBoxTransmit()
        playerMember(player)
        ifOpenMainModal("interface.ge_offers")
        ifOpenOverlay("interface.ge_offers_side", SIDE_INVENTORY)
        for (component in INDEX_COMPONENTS) {
            ifSetEvents(component, 2..2, IfEvent.Op1, IfEvent.Op2)
            ifSetEvents(component, 3..4, IfEvent.Op1)
        }
        ifSetEvents("component.ge_offers_side:items", inv.indices, IfEvent.Op1, IfEvent.Op10)
        ifSetEvents("component.ge_offers:details_status", 0..0, IfEvent.Op1)
        ifSetEvents("component.ge_offers:details_collect", 2..3, *COLLECT_OPS)
        ifSetEvents("component.ge_offers:collectall", 0..0, IfEvent.Op1, IfEvent.Op2)
        ifSetEvents("component.ge_offers:setup", 0..6, IfEvent.Op1)
        ifSetEvents("component.ge_offers:setup", 7..7, IfEvent.Op1, IfEvent.Op2)
        ifSetEvents("component.ge_offers:setup", 8..13, IfEvent.Op1)
        ifSetEvents("component.ge_offers:setup", 14..15, IfEvent.Op1, IfEvent.Op2)
        with(setup) { showIndex() }
        return true
    }

    private suspend fun ProtectedAccess.indexButton(slot: Int, comsub: Int, op: IfButtonOp) {
        when (comsub) {
            2 -> if (op == IfButtonOp.Op2) abort(slot) else with(setup) { showDetails(slot) }
            3 -> with(setup) { startPurchase(slot) }
            4 -> with(setup) { startSale(slot) }
        }
    }

    private fun ProtectedAccess.abort(index: Int) {
        val account = book[player]
        val slot = account.slots[index] ?: return
        if (slot.stage != OfferStage.Open || store.isRejecting()) {
            mes("You cannot abort this offer at the moment.")
            return
        }
        spam("Sending Abort request...")
        if (!slot.offer.finished) {
            slot.offer = slot.offer.abort()
            account.remember(slot.offer)
        }
        slot.moveTo(OfferStage.Aborting)
        store.save(player, setOf(account))
        updates.send(player, index)
    }

    private fun ProtectedAccess.collect(slot: Int, place: Int, op: IfButtonOp) {
        if (op == IfButtonOp.Op10) {
            objExamine(player.boxOf(slot), place)
        } else {
            with(collection) { collect(slot, place, op) }
        }
    }

    private fun Player.startBoxTransmit() = boxes().forEach(::startInvTransmit)

    private fun Player.stopBoxTransmit() = boxes().forEach(::stopInvTransmit)

    private fun Player.boxes() = List(OfferAccount.SLOT_COUNT) { boxOf(it) }

    companion object {
        // UNVERIFIED: what a player is told while offers cannot be kept (guess).
        const val UNAVAILABLE =
            "The Grand Exchange is temporarily unavailable. Please try again later."

        private const val SIDE_INVENTORY = "component.toplevel_osrs_stretch:side3"

        private val COLLECT_OPS =
            arrayOf(IfEvent.Op1, IfEvent.Op2, IfEvent.Op3, IfEvent.Op10)

        private val CLERKS =
            listOf("npc.ge_clerk_1", "npc.ge_clerk_2", "npc.ge_clerk_3", "npc.ge_clerk_4")

        private val INDEX_COMPONENTS =
            listOf(
                "component.ge_offers:index_0",
                "component.ge_offers:index_1",
                "component.ge_offers:index_2",
                "component.ge_offers:index_3",
                "component.ge_offers:index_4",
                "component.ge_offers:index_5",
                "component.ge_offers:index_6",
                "component.ge_offers:index_7",
            )

        private val COLLECT_COMPONENTS =
            listOf(
                "component.ge_collect:collect_0",
                "component.ge_collect:collect_1",
                "component.ge_collect:collect_2",
                "component.ge_collect:collect_3",
                "component.ge_collect:collect_4",
                "component.ge_collect:collect_5",
                "component.ge_collect:collect_6",
                "component.ge_collect:collect_7",
            )

        private val NO_OBJ_VARPS =
            listOf(
                "varp.tradingpost_search",
                "varp.ge_last_searched",
                "varp.ge_last_offer_item",
                "varp.ge_itemsink_obj_0",
                "varp.ge_itemsink_obj_1",
                "varp.ge_itemsink_obj_2",
                "varp.ge_itemsink_obj_3",
                "varp.ge_itemsink_obj_4",
                "varp.ge_itemsink_obj_5",
                "varp.ge_itemsink_obj_6",
                "varp.ge_itemsink_obj_7",
            )
    }
}
