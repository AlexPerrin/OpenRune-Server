package org.rsmod.content.interfaces.grandexchange

import jakarta.inject.Inject
import jakarta.inject.Singleton
import java.util.PriorityQueue
import org.rsmod.game.entity.Player
import org.rsmod.game.world.WorldType

enum class OfferStage(val status: Int) {
    Submitted(1),
    Open(2),
    Updated(3),
    Aborting(4),
    Finished(5),
}

data class OfferOwner(val worldType: WorldType, val characterId: Int)

class OfferSlot(var offer: Offer, var stage: OfferStage) {
    var changedThisTick = true

    fun moveTo(next: OfferStage) {
        stage = next
        changedThisTick = true
    }
}

class Purchases(val obj: String, val since: Long, var bought: Int) {
    fun hasEnded(now: Long): Boolean = now >= since + BuyLimits.PERIOD_MILLIS
}

data class Trade(
    val obj: String,
    val sell: Boolean,
    val count: Int,
    val gold: Long,
    val fee: Long,
)

class OfferAccount(val owner: OfferOwner) {
    val slots = arrayOfNulls<OfferSlot>(SLOT_COUNT)
    val purchases = HashMap<String, Purchases>()
    val trades = ArrayDeque<Trade>()
    var ticksOnline = 0

    fun freeSlot(): Int? = slots.indexOfFirst { it == null }.takeIf { it != -1 }

    // UNVERIFIED: a trade enters once over, not once collected (recordings show both in one order).
    fun remember(ended: Offer) {
        if (ended.done == 0) return
        // UNVERIFIED: one aborted partly done says what was done of it (its price for each needs it).
        trades.addFirst(Trade(ended.obj, ended.sell, ended.done, ended.gold, ended.fee))
        if (trades.size > TRADE_COUNT) trades.removeLast()
    }

    companion object {
        const val SLOT_COUNT = 8
        const val TRADE_COUNT = 40
    }
}

@Singleton
class OfferBook @Inject constructor() {
    private val accounts = HashMap<OfferOwner, OfferAccount>()
    private val purchases = PriorityQueue<Pair<OfferAccount, Purchases>>(compareBy { it.second.since })
    private var lastSequence = 0L

    private val unreadable = HashSet<OfferOwner>()

    var isLoaded = false
        private set

    fun isOpenTo(player: Player): Boolean =
        isLoaded && OfferOwner(player.worldType, player.characterId) !in unreadable

    operator fun get(player: Player): OfferAccount =
        account(OfferOwner(player.worldType, player.characterId))

    fun load(stored: StoredExchange) {
        val (offers, purchases, trades) = stored
        offers.filter { it.offer == null }.mapTo(unreadable) { it.owner }
        for ((owner, slot, offer) in offers) {
            if (offer == null || owner in unreadable) continue
            account(owner).slots[slot] = OfferSlot(offer, OfferStage.Open)
            lastSequence = maxOf(lastSequence, offer.sequence)
        }
        for ((owner, bought) in purchases) {
            remember(account(owner), bought)
        }
        for ((owner, trade) in trades) {
            account(owner).trades += trade
        }
        isLoaded = true
    }

    fun place(account: OfferAccount, slot: Int, offer: Offer, now: Long): Set<OfferAccount> {
        check(account.slots[slot] == null) { "Slot $slot of ${account.owner} holds an offer." }
        val placed = OfferSlot(offer.copy(sequence = ++lastSequence), OfferStage.Submitted)
        account.slots[slot] = placed
        return fill(account, placed, now) + account
    }

    fun resume(now: Long): Set<OfferAccount> {
        val waiting = ArrayList<Pair<OfferAccount, OfferSlot>>()
        while (purchases.peek()?.second?.hasEnded(now) == true) {
            val (account, ended) = purchases.remove()
            account.purchases.remove(ended.obj, ended)
            account.slots
                .filterNotNull()
                .filter { !it.offer.sell && !it.offer.finished }
                .filter { BuyLimits.sharedObj(it.offer.type) == ended.obj }
                .mapTo(waiting) { account to it }
        }
        return waiting
            .sortedWith(
                compareByDescending<Pair<OfferAccount, OfferSlot>> { it.second.offer.price }
                    .thenBy { it.second.offer.sequence }
            )
            .flatMapTo(linkedSetOf()) { (account, slot) -> fill(account, slot, now) }
    }

    private fun fill(account: OfferAccount, slot: OfferSlot, now: Long): Set<OfferAccount> {
        val changed = linkedSetOf<OfferAccount>()
        val limit = BuyLimits.of(slot.offer.type)
        val shared = BuyLimits.sharedObj(slot.offer.type)
        for ((other, match) in matches(account.owner.worldType, slot.offer)) {
            val buyer = if (slot.offer.sell) other else account
            val bought = buyer.purchases[shared]?.takeUnless { it.hasEnded(now) }
            val room = if (limit == null) Int.MAX_VALUE else limit - (bought?.bought ?: 0)
            val amount = minOf(slot.offer.remaining, match.offer.remaining, room)
            if (amount <= 0) continue
            val older = if (slot.offer.sequence < match.offer.sequence) slot else match
            val price = older.offer.price
            slot.offer = slot.offer.filled(amount, price)
            match.offer = match.offer.filled(amount, price)
            slot.changedThisTick = true
            match.changedThisTick = true
            if (match.offer.finished) other.remember(match.offer)
            if (slot.offer.finished) account.remember(slot.offer)
            changed += account
            changed += other
            when {
                limit == null -> Unit
                bought == null -> remember(buyer, Purchases(shared, now, amount))
                else -> bought.bought += amount
            }
        }
        return changed
    }

    private fun remember(account: OfferAccount, bought: Purchases) {
        account.purchases[bought.obj] = bought
        purchases += account to bought
    }

    // UNVERIFIED: a player's own offers match each other (no source says they are kept apart).
    private fun matches(worldType: WorldType, offer: Offer): List<Pair<OfferAccount, OfferSlot>> {
        val bestPrice =
            if (offer.sell) {
                compareByDescending<Pair<OfferAccount, OfferSlot>> { it.second.offer.price }
            } else {
                compareBy { it.second.offer.price }
            }
        return accounts.values
            .filter { it.owner.worldType == worldType }
            .flatMap { account ->
                account.slots.filterNotNull().filter { offer.crosses(it.offer) }.map { account to it }
            }
            .sortedWith(bestPrice.thenBy { it.second.offer.sequence })
    }

    private fun account(owner: OfferOwner): OfferAccount =
        accounts.getOrPut(owner) { OfferAccount(owner) }
}
