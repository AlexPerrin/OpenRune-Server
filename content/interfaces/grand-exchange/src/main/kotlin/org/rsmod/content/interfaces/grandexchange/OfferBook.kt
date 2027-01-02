package org.rsmod.content.interfaces.grandexchange

import jakarta.inject.Inject
import jakarta.inject.Singleton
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

class OfferAccount(val owner: OfferOwner) {
    val slots = arrayOfNulls<OfferSlot>(SLOT_COUNT)
    var ticksOnline = 0

    fun freeSlot(): Int? = slots.indexOfFirst { it == null }.takeIf { it != -1 }

    companion object {
        const val SLOT_COUNT = 8
    }
}

@Singleton
class OfferBook @Inject constructor() {
    private val accounts = HashMap<OfferOwner, OfferAccount>()
    private var lastSequence = 0L

    private val unreadable = HashSet<OfferOwner>()

    var isLoaded = false
        private set

    fun isOpenTo(player: Player): Boolean =
        isLoaded && OfferOwner(player.worldType, player.characterId) !in unreadable

    operator fun get(player: Player): OfferAccount =
        account(OfferOwner(player.worldType, player.characterId))

    fun load(stored: List<StoredOffer>) {
        stored.filter { it.offer == null }.mapTo(unreadable) { it.owner }
        for ((owner, slot, offer) in stored) {
            if (offer == null || owner in unreadable) continue
            account(owner).slots[slot] = OfferSlot(offer, OfferStage.Open)
            lastSequence = maxOf(lastSequence, offer.sequence)
        }
        isLoaded = true
    }

    fun place(account: OfferAccount, slot: Int, offer: Offer): Set<OfferAccount> {
        check(account.slots[slot] == null) { "Slot $slot of ${account.owner} holds an offer." }
        val placed = OfferSlot(offer.copy(sequence = ++lastSequence), OfferStage.Submitted)
        val changed = linkedSetOf(account)
        for ((other, match) in matches(account.owner.worldType, placed.offer)) {
            val amount = minOf(placed.offer.remaining, match.offer.remaining)
            if (amount == 0) break
            val price = match.offer.price
            placed.offer = placed.offer.filled(amount, price)
            match.offer = match.offer.filled(amount, price)
            match.changedThisTick = true
            changed += other
        }
        account.slots[slot] = placed
        return changed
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
