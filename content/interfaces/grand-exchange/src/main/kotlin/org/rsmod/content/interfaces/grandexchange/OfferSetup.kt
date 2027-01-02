package org.rsmod.content.interfaces.grandexchange

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import dev.openrune.types.aconverted.interf.IfButtonOp
import jakarta.inject.Inject
import org.rsmod.annotations.InternalApi
import org.rsmod.api.attr.AttributeKey
import org.rsmod.api.invtx.HeldStacks
import org.rsmod.api.invtx.delete
import org.rsmod.api.invtx.invConsume
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.api.market.MarketPrices
import org.rsmod.api.player.output.ClientScripts.toplevelSidebuttonSwitch
import org.rsmod.api.player.output.VarpSync
import org.rsmod.api.player.output.runClientScript
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.ui.ifCloseInputDialog
import org.rsmod.api.utils.format.formatAmount
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.type.getInvObj
import org.rsmod.game.type.uncert

class OfferSetup
@Inject
constructor(
    private val book: OfferBook,
    private val store: OfferStore,
    private val updates: OfferUpdates,
    private val marketPrices: MarketPrices,
) {
    fun ProtectedAccess.selectedSlot(): Int? = vars["varbit.ge_selectedslot"].takeIf { it > 0 }?.minus(1)

    fun ProtectedAccess.showIndex() {
        clearSetup(selected = 0)
        describeDetails(null)
        showInventory()
    }

    fun ProtectedAccess.showInventory() {
        toplevelSidebuttonSwitch(player, INVENTORY_TAB)
    }

    fun ProtectedAccess.showDetails(slot: Int) {
        val offer = book[player].slots[slot]?.offer
        if (offer == null) {
            mes("There is no offer in that slot.")
            soundSynth("synth.ge_trade_error")
            showIndex()
            return
        }
        clearSetup(selected = slot + 1)
        vars["varbit.ge_transmit_taxrate"] = offer.type.feeRate(offer.sell)
        describeDetails(offer)
    }

    suspend fun ProtectedAccess.startPurchase(slot: Int) {
        if (book[player].slots[slot] != null) {
            return
        }
        vars["varbit.ge_newoffer_type"] = BUY
        clearSetup(selected = slot + 1)
        describeDetails(null)
        val chosen = objDialog("What would you like to buy?", showLastSearched = true)
        if (!chosen.stockmarket) {
            mes(NOT_EXCHANGED)
            return
        }
        vars["varp.ge_last_searched"] = chosen.id
        choose(uncert(chosen), sell = false, quantity = 1)
    }

    fun ProtectedAccess.buyAgain(type: ItemServerType) {
        if (!type.stockmarket) {
            mes(NOT_EXCHANGED)
            return
        }
        val slot = book[player].freeSlot()
        if (slot == null) {
            // UNVERIFIED: the line with no slot free (guess: the sale's own, for a purchase).
            mes("You can't set up a Buy offer at the moment.")
            return
        }
        vars["varbit.ge_newoffer_type"] = BUY
        clearSetup(selected = slot + 1)
        // UNVERIFIED: one at the guide price, as the search sets an item up (no recording does it).
        choose(type, sell = false, quantity = 1)
    }

    fun ProtectedAccess.startSale(slot: Int) {
        if (book[player].slots[slot] != null) {
            return
        }
        vars["varbit.ge_newoffer_type"] = SELL
        clearSetup(selected = slot + 1)
        describeDetails(null)
        showInventory()
    }

    @OptIn(InternalApi::class)
    fun ProtectedAccess.offerHeld(invSlot: Int) {
        val obj = inv[invSlot] ?: return
        val type = uncert(checkNotNull(ServerCacheManager.getItem(obj.id)))
        if (!type.stockmarket || holdsVars(type)) {
            mes(NOT_EXCHANGED)
            return
        }
        val account = book[player]
        val slot = selectedSlot()?.takeIf { account.slots[it] == null } ?: account.freeSlot()
        if (slot == null) {
            mes("You can't set up a Sell offer at the moment.")
            return
        }
        player.ifCloseInputDialog()
        vars["varbit.ge_newoffer_type"] = SELL
        vars["varbit.ge_selectedslot"] = slot + 1
        val quantity = if (type.isBond) 1 else HeldStacks(inv, type).total.toStack()
        choose(type, sell = true, quantity)
        soundSynth("synth.ge_place_item")
    }

    suspend fun ProtectedAccess.button(comsub: Int, op: IfButtonOp) {
        val sell = vars["varbit.ge_newoffer_type"] == SELL
        if (comsub == CHOOSE_ITEM) {
            val slot = selectedSlot()
            if (!sell && slot != null) startPurchase(slot)
            return
        }
        val type = chosenType() ?: return
        val price = player.setupPrice
        when (comsub) {
            1 -> changeQuantity(type, sell, -1)
            2, 3 -> changeQuantity(type, sell, 1)
            4 -> changeQuantity(type, sell, 10)
            5 -> changeQuantity(type, sell, 100)
            6 -> changeQuantity(type, sell, if (sell) Int.MAX_VALUE else 1000)
            ENTER_QUANTITY ->
                if (op == IfButtonOp.Op2) {
                    setQuantity(type, if (sell) Int.MAX_VALUE else (coinsHeld() / price).toStack())
                } else {
                    // UNVERIFIED: both titles of the quantity prompt (no recording enters one).
                    val verb = if (sell) "sell" else "buy"
                    setQuantity(type, countDialog("How many do you wish to $verb?"))
                }
            8 -> setPrice(price - 1)
            9 -> setPrice(price + 1)
            10 -> setPrice(price - price.percent(5))
            GUIDE_PRICE -> setPrice(type.guidePrice)
            ENTER_PRICE -> {
                // UNVERIFIED: the title of the price prompt (no recording enters one).
                player.runClientScript(PRICE_DIALOG.asRSCM(RSCMType.CLIENTSCRIPT), "Set a price for each item:")
                setPrice(awaitLongDialog())
            }
            13 -> setPrice(price + price.percent(5))
            14, 15 -> changeByCustomPercent(raise = comsub == 15, customise = op == IfButtonOp.Op2)
        }
    }

    private suspend fun ProtectedAccess.changeByCustomPercent(raise: Boolean, customise: Boolean) {
        val percent = vars["varbit.ge_price_custom"]
        if (customise || percent == 0) {
            // UNVERIFIED: the title and the highest percentage of this prompt (no recording opens it).
            vars["varbit.ge_price_custom"] = countDialog("Set a percentage:").coerceAtMost(MAX_PERCENT)
            return
        }
        val change = player.setupPrice.percent(percent)
        setPrice(player.setupPrice + if (raise) change else -change)
    }

    fun ProtectedAccess.confirm() {
        val slot = selectedSlot() ?: return
        val type = chosenType() ?: return
        val account = book[player]
        val sell = vars["varbit.ge_newoffer_type"] == SELL
        val quantity = vars["varbit.ge_newoffer_quantity"]
        val price = player.setupPrice
        if (account.slots[slot] != null || quantity <= 0 || price <= 0) {
            return
        }
        if (store.isRejecting()) {
            mes(GrandExchangeScript.UNAVAILABLE)
            return
        }
        val paid = if (sell) payItems(type, quantity) else payCoins(quantity, price)
        if (!paid) {
            return
        }
        val changed = book.place(account, slot, Offer(type, sell, price, quantity), System.currentTimeMillis())
        store.save(player, changed)
        vars["varp.ge_last_offer_item"] = type.id
        vars["varp.ge_last_offer_quantity"] = quantity
        vars["varp.ge_last_offer_type"] = if (sell) SELL else BUY
        player.writeLongVarp("varp.ge_last_offer_price", price)
        updates.sendFee(player, slot, fee = 0)
        soundSynth("synth.ge_trade_ok")
        showIndex()
        updates.send(player, slot)
    }

    private fun ProtectedAccess.holdsVars(type: ItemServerType): Boolean =
        inv.any { it != null && it.vars != 0 && uncert(getInvObj(it)).id == type.id }

    private fun ProtectedAccess.payItems(type: ItemServerType, quantity: Int): Boolean {
        if (holdsVars(type)) {
            mes(NOT_EXCHANGED)
            return false
        }
        val held = HeldStacks(inv, type)
        if (held.total < quantity || player.invConsume(inv, held.costs(quantity.toLong())).failure) {
            // UNVERIFIED: the line for offering more than is held (guess).
            mes("You don't have enough of that item to sell.")
            return false
        }
        return true
    }

    private fun ProtectedAccess.payCoins(quantity: Int, price: Long): Boolean {
        if (coinsHeld() / price < quantity) {
            // UNVERIFIED: the line for an offer that cannot be paid (guess).
            mes("You don't have enough coins.")
            return false
        }
        val total = quantity * price
        val fromInv = minOf(total, inv.coins())
        val fromBank = total - fromInv
        val payment =
            player.invTransaction(inv, bank) {
                if (fromInv > 0) delete(select(inv), COINS.asRSCM(RSCMType.OBJ), fromInv.toInt())
                if (fromBank > 0) delete(select(bank), COINS.asRSCM(RSCMType.OBJ), fromBank.toInt())
            }
        if (payment.failure) {
            return false
        }
        if (fromBank > 0) {
            mes(
                if (fromInv > 0) "Some of your payment has been taken from your bank."
                else "Payment has been taken from your bank."
            )
        }
        return true
    }

    private fun ProtectedAccess.choose(type: ItemServerType, sell: Boolean, quantity: Int) {
        vars["varbit.ge_newoffer_quantity"] = quantity
        vars["varbit.ge_transmit_taxrate"] = type.feeRate(sell)
        setPrice(type.guidePrice)
        vars["varp.tradingpost_search"] = type.id
        ifSetText("component.ge_offers:setup_marketprice", type.guidePrice.formatAmount)
        describe(type.examine, type.feeText(sell), SETUP_DESC, SETUP_FEE)
    }

    private fun ProtectedAccess.clearSetup(selected: Int) {
        player.setupPrice = 0
        vars["varbit.ge_newoffer_quantity"] = 0
        vars["varp.tradingpost_search"] = -1
        vars["varbit.ge_selectedslot"] = selected
        ifSetText("component.ge_offers:setup_marketprice", "")
        val prompt =
            if (vars["varbit.ge_newoffer_type"] == SELL) {
                "Choose an item from your inventory to sell."
            } else {
                "Click the icon on the left to search for items."
            }
        describe(prompt, "", SETUP_DESC, SETUP_FEE)
    }

    private fun ProtectedAccess.describeDetails(offer: Offer?) {
        val type = offer?.type
        ifSetText("component.ge_offers:details_marketprice", type?.guidePrice?.formatAmount ?: "")
        describe(type?.examine ?: "", type?.feeText(offer.sell) ?: "", DETAILS_DESC, DETAILS_FEE)
    }

    private fun ProtectedAccess.describe(text: String, fee: String, textTo: String, feeTo: String) {
        player.runClientScript(
            SET_DESC.asRSCM(RSCMType.CLIENTSCRIPT),
            text,
            fee,
            textTo.asRSCM(RSCMType.COMPONENT),
            feeTo.asRSCM(RSCMType.COMPONENT),
        )
    }

    private fun ProtectedAccess.chosenType(): ItemServerType? =
        ServerCacheManager.getItem(vars["varp.tradingpost_search"])

    private fun ProtectedAccess.changeQuantity(type: ItemServerType, sell: Boolean, by: Int) {
        val current = vars["varbit.ge_newoffer_quantity"]
        val change = if (by in 2 until Int.MAX_VALUE && current == 1) by - 1 else by
        val most = if (sell) HeldStacks(inv, type).total else Int.MAX_VALUE.toLong()
        setQuantity(type, minOf(current.toLong() + change, most).toInt())
    }

    private fun ProtectedAccess.setQuantity(type: ItemServerType, quantity: Int) {
        val most = if (vars["varbit.ge_newoffer_type"] == SELL) HeldStacks(inv, type).total.toStack() else Int.MAX_VALUE
        vars["varbit.ge_newoffer_quantity"] =
            if (type.isBond) 1 else quantity.coerceAtMost(most).coerceAtLeast(1)
    }

    private fun ProtectedAccess.setPrice(price: Long) {
        player.setupPrice = price.coerceIn(1, MAX_PRICE)
    }

    private fun Player.writeLongVarp(varp: String, value: Long) {
        VarpSync.writeVarp(this, checkNotNull(ServerCacheManager.getVarp(varp)), value)
    }

    private fun ProtectedAccess.coinsHeld(): Long = inv.coins() + bank.coins()

    private fun Iterable<InvObj?>.coins(): Long {
        val coins = COINS.asRSCM(RSCMType.OBJ)
        return sumOf { if (it?.id == coins) it.count.toLong() else 0L }
    }

    private var Player.setupPrice: Long
        get() = attr.getOrDefault(SETUP_PRICE, 0L)
        set(value) {
            attr[SETUP_PRICE] = value
            writeLongVarp("varp.ge_newoffer_price", value)
        }

    private val ItemServerType.guidePrice: Long
        get() = (marketPrices[this] ?: 1).coerceAtLeast(1).toLong()

    private val ItemServerType.isBond: Boolean
        get() = gameval == "obj.osrs_bond"

    private fun ItemServerType.feeRate(sell: Boolean): Int =
        if (sell && !ConvenienceFee.isExempt(this)) ConvenienceFee.PER_MILLE else 0

    private fun ItemServerType.feeText(sell: Boolean): String =
        when {
            !sell -> ""
            ConvenienceFee.isExempt(this) -> "<col=ff981f>Convenience fee: </col>None"
            else -> "<col=ff981f>Convenience fee: </col>2%"
        }

    private fun Long.percent(percent: Int): Long = maxOf(this * percent / 100, 1)

    private fun Long.toStack(): Int = minOf(this, Int.MAX_VALUE.toLong()).toInt()

    private companion object {
        private const val BUY = 0
        private const val SELL = 1

        private const val CHOOSE_ITEM = 0
        private const val ENTER_QUANTITY = 7
        private const val GUIDE_PRICE = 11
        private const val ENTER_PRICE = 12

        private const val INVENTORY_TAB = 3
        private const val MAX_PERCENT = 99
        private const val MAX_PRICE = 2_149_631_130_647L

        private const val COINS = "obj.coins"
        private const val PRICE_DIALOG = "clientscript.meslayer_mode30"
        private const val SET_DESC = "clientscript.[clientscript,ge_offers_setdesc]"
        private const val SETUP_DESC = "component.ge_offers:setup_desc"
        private const val SETUP_FEE = "component.ge_offers:setup_fee"
        private const val DETAILS_DESC = "component.ge_offers:details_desc"
        private const val DETAILS_FEE = "component.ge_offers:details_fee"
        private const val NOT_EXCHANGED = "You can't trade that item on the Grand Exchange."

        private val SETUP_PRICE = AttributeKey<Long>(temp = true)
    }
}
