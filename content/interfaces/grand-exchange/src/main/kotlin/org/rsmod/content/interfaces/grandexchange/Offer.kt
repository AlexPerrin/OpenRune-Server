package org.rsmod.content.interfaces.grandexchange

import dev.openrune.types.ItemServerType

data class Offer(
    val type: ItemServerType,
    val sell: Boolean,
    val price: Long,
    val count: Int,
    val sequence: Long = 0,
    val done: Int = 0,
    val gold: Long = 0,
    val fee: Long = 0,
    val items: Int = 0,
    val coins: Long = 0,
    val aborted: Boolean = false,
    val toldDone: Int = 0,
    val toldGold: Long = 0,
) {
    val obj: String = type.gameval

    val remaining: Int
        get() = if (aborted) 0 else count - done

    val finished: Boolean
        get() = remaining == 0

    val told: Boolean
        get() = done == toldDone

    val collected: Boolean
        get() = items == 0 && coins == 0L

    fun crosses(other: Offer): Boolean =
        sell != other.sell &&
            type.id == other.type.id &&
            other.remaining > 0 &&
            if (sell) price <= other.price else price >= other.price

    fun filled(amount: Int, at: Long): Offer {
        val paid = at * amount
        if (!sell) {
            return copy(
                done = done + amount,
                gold = gold + paid,
                items = items + amount,
                coins = coins + (price - at) * amount,
            )
        }
        val charged = ConvenienceFee.of(type, at) * amount
        return copy(
            done = done + amount,
            gold = gold + paid,
            fee = fee + charged,
            coins = coins + paid - charged,
        )
    }

    fun abort(): Offer =
        if (sell) {
            copy(aborted = true, items = items + remaining)
        } else {
            copy(aborted = true, coins = coins + remaining * price)
        }

    fun told(): Offer = copy(toldDone = done, toldGold = gold)
}
