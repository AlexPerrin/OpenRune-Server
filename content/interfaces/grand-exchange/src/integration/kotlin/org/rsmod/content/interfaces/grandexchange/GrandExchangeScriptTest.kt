package org.rsmod.content.interfaces.grandexchange

import dev.openrune.ServerCacheManager
import dev.openrune.types.aconverted.interf.IfButtonOp
import net.rsprot.protocol.game.incoming.resumed.ResumePLongDialog
import net.rsprot.protocol.game.incoming.resumed.ResumePObjDialog
import net.rsprot.protocol.game.outgoing.misc.player.UpdateStockMarketSlotV2
import net.rsprot.protocol.game.outgoing.misc.player.UpdateStockMarketSlotV2.ResetStockMarketSlot
import net.rsprot.protocol.game.outgoing.misc.player.UpdateStockMarketSlotV2.SetStockMarketSlot
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.net.rsprot.handlers.ResumePLongDialogHandler
import org.rsmod.api.net.rsprot.handlers.ResumePObjDialogHandler
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.capture.CaptureClient
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.interfaces.bank.bankCapacity
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.player.SessionStateEvent
import org.rsmod.game.inv.InvObj
import org.rsmod.map.CoordGrid

@Execution(ExecutionMode.SAME_THREAD)
class GrandExchangeScriptTest {
    @Test
    fun GameTestState.`each status is sent on a tick of its own`() = exchange {
        player.inv[0] = InvObj("obj.deathrune", 100)
        other.inv[0] = InvObj(COINS, 100_000)
        player.sell(price = 200)
        assertEquals(listOf(9), player.statuses())
        assertEquals(listOf(listOf(10), none, none), player.statusesOver(3))

        other.buy("obj.deathrune", count = 40, price = 250)
        assertEquals(listOf(1), other.statuses())
        val both =
            List(3) {
                advance()
                other.statuses() to player.statuses()
            }
        assertEquals(listOf(listOf(3) to listOf(11), listOf(5) to listOf(10), none to none), both)

        other.press("component.ge_offers:collectall", 0)
        advance()
        assertEquals(listOf<Int?>(null), other.statuses())

        player.press("component.ge_offers:index_0", 2, IfButtonOp.Op2)
        advance()
        assertEquals(listOf(12), player.statuses())
        assertEquals(listOf(listOf(13), none), player.statusesOver(2))
    }

    @Test
    fun GameTestState.`all slots are sent at login and an open offer settles a tick later`() = exchange {
        player.inv[0] = InvObj("obj.bloodrune", 5)
        player.sell(price = 900)
        advance(3)
        player.capture.clearOutgoing()
        eventBus.publish(SessionStateEvent.Login(player))
        assertEquals(listOf(11) + List(7) { null }, player.statuses())
        advance()
        assertEquals(listOf(listOf(10), none), player.statusesOver(2))
    }

    @Test
    fun GameTestState.`offers filled in parts keep every item and coin`() = exchange {
        val third = trader(CoordGrid(0, 50, 50, 23, 18))
        val traders = listOf(player, other, third)
        player.inv[0] = InvObj("obj.lawrune", 70)
        third.inv[0] = InvObj("obj.lawrune", 50)
        other.inv[0] = InvObj(COINS, 20_000)
        other.invMap.getOrPut("inv.bank")[0] = InvObj(COINS, 5_000)
        player.sell(price = 210)
        third.sell(price = 200)
        other.buy("obj.lawrune", count = 100, price = 250)
        advance(3)

        assertEquals(50, book[third].slots[0]!!.offer.done)
        assertEquals(50, book[player].slots[0]!!.offer.done)
        assertEquals(50 * 200L + 50 * 210L, book[other].slots[0]!!.offer.gold)
        player.press("component.ge_offers:index_0", 2, IfButtonOp.Op2)
        advance(3)
        traders.forEach { it.press("component.ge_offers:collectall", 0) }
        advance()

        assertEquals(20, player.inv.count("obj.lawrune"))
        assertEquals(50 * (210 - 4), player.inv.count(COINS))
        assertEquals(50 * (200 - 4), third.inv.count(COINS))
        assertEquals(100, other.inv.count("obj.lawrune"))
        assertEquals(25_000 - 20_500, other.inv.count(COINS))
        assertTrue(traders.all { book[it].slots.all { slot -> slot == null } })
    }

    @Test
    fun GameTestState.`an offer filled while its owner is away is told and collected once`() = exchange {
        player.inv[0] = InvObj("obj.naturerune", 10)
        player.sell(price = 300)
        advance(2)
        val character = player.characterId
        unregisterPlayer(player)
        other.inv[0] = InvObj(COINS, 3_000)
        other.buy("obj.naturerune", count = 10, price = 300)
        advance(3)

        val back = trader(CoordGrid(0, 50, 50, 23, 18))
        back.characterId = character
        back.capture.clearOutgoing()
        eventBus.publish(SessionStateEvent.Login(back))
        assertEquals(11, back.statuses().first())
        advance()
        assertEquals(listOf(listOf(11), listOf(13), none), back.statusesOver(3))
        repeat(2) { back.press("component.ge_offers:collectall", 0) }
        advance()
        assertEquals(10 * (300 - 6), back.inv.count(COINS))
        assertEquals(0, back.inv.count("obj.naturerune"))
    }

    @Test
    fun GameTestState.`confirming or aborting twice in a tick acts once`() = exchange {
        player.inv[0] = InvObj("obj.chaosrune", 10)
        player.setUpSale(price = 100)
        repeat(2) { player.press("component.ge_offers:setup_confirm", null) }
        advance(3)
        assertEquals(1, book[player].slots.count { it != null })
        assertTrue(player.inv.isEmpty())

        other.inv[0] = InvObj(COINS, 400)
        other.setUpPurchase("obj.chaosrune", count = 4, price = 100)
        repeat(2) { player.press("component.ge_offers:index_0", 2, IfButtonOp.Op2) }
        other.press("component.ge_offers:setup_confirm", null)
        advance(4)
        val sold = book[player].slots[0]!!.offer
        val bought = book[other].slots[0]!!.offer
        assertEquals(10, sold.items + sold.done)
        assertEquals(sold.done, bought.done)
        assertEquals(400L, bought.gold + bought.coins + bought.remaining * bought.price)
        assertEquals(sold.gold, sold.coins + sold.fee)
    }

    @Test
    fun GameTestState.`what is gone by the time of the offer is not sold or paid`() = exchange {
        player.inv[0] = InvObj("obj.cosmicrune", 10)
        player.setUpSale(price = 100)
        player.inv[0] = InvObj("obj.cosmicrune", 9)
        player.press("component.ge_offers:setup_confirm", null)
        other.inv[0] = InvObj(COINS, 1_000)
        other.setUpPurchase("obj.cosmicrune", count = 10, price = 100)
        other.inv[0] = InvObj(COINS, 999)
        other.press("component.ge_offers:setup_confirm", null)
        advance(3)
        assertTrue(listOf(player, other).all { book[it].slots.all { slot -> slot == null } })
        assertEquals(9, player.inv.count("obj.cosmicrune"))
        assertEquals(999, other.inv.count(COINS))
    }

    @Test
    fun GameTestState.`an obj that carries vars is not sold with its notes`() = exchange {
        val held = listOf(InvObj("obj.cert_bronze_dagger", 9), InvObj("obj.bronze_dagger", 1, vars = 5))
        player.inv[0] = held[0]
        player.setUpSale(price = 5)
        player.inv[1] = held[1]
        player.press("component.ge_offers:setup_confirm", null)
        advance()
        assertNull(book[player].slots[0])
        assertEquals(held, player.inv.filterNotNull())

        player.press("component.ge_offers:index_0", 4)
        player.press("component.ge_offers_side:items", 0)
        advance()
        assertEquals(0, player.vars["varbit.ge_newoffer_quantity"])
        assertEquals(held, player.inv.filterNotNull())
    }

    @Test
    fun GameTestState.`an offer of an obj the cache has lost shuts out its owner alone`() = exchange {
        val lawRune = checkNotNull(ServerCacheManager.getItem("obj.lawrune"))
        val offer = Offer(lawRune, sell = true, price = 200, count = 5)
        val owner = OfferOwner(other.worldType, other.characterId)
        val offers = listOf(StoredOffer(owner, 0, offer), StoredOffer(owner, 1, null))
        book.load(StoredExchange(offers, emptyList(), emptyList()))
        assertFalse(book.isOpenTo(other))
        assertTrue(book.isOpenTo(player))
        assertTrue(book[other].slots.all { it == null })
    }

    @Test
    fun GameTestState.`what does not fit stays to be collected`() = exchange {
        player.inv[0] = InvObj("obj.bronze_dagger")
        player.inv[1] = InvObj("obj.cert_bronze_dagger", 9)
        player.sell(price = 5)
        other.inv[0] = InvObj(COINS, 100)
        other.buy("obj.bronze_dagger", count = 10, price = 7)
        advance(3)

        other.fillInv(InvObj("obj.logs"))
        other.press("component.ge_offers:collectall", 0)
        advance()
        assertEquals(10, book[other].slots[0]!!.offer.items)
        assertEquals(20L, book[other].slots[0]!!.offer.coins)
        assertEquals(28, other.inv.count("obj.logs"))

        repeat(3) { other.inv[it] = null }
        other.press("component.ge_offers:index_0", 2)
        other.press("component.ge_offers:details_collect", 2, IfButtonOp.Op2)
        advance()
        assertEquals(3, other.inv.count("obj.bronze_dagger"))
        assertEquals(7, book[other].slots[0]!!.offer.items)

        player.inv[0] = InvObj(COINS, Int.MAX_VALUE - 20)
        player.press("component.ge_offers:collectall", 0)
        advance()
        assertEquals(Int.MAX_VALUE, player.inv.count(COINS))
        assertEquals(30L, book[player].slots[0]!!.offer.coins)

        other.bankCapacity = 2
        other.press("component.ge_offers:collectall", 0, IfButtonOp.Op2)
        advance()
        assertEquals(7, other.invMap.getOrPut("inv.bank").count("obj.bronze_dagger"))
        assertEquals(20, other.invMap.getOrPut("inv.bank").count(COINS))
        assertNull(book[other].slots[0])
    }

    @Test
    fun GameTestState.`a purchase stops at its limit and goes on four hours after the first item`() = exchange {
        val third = trader(CoordGrid(0, 50, 50, 23, 18))
        val whip = checkNotNull(ServerCacheManager.getItem("obj.abyssal_whip"))
        fun purchase(count: Int, price: Long) = Offer(whip, sell = false, price, count)
        fun sale(count: Int) = Offer(whip, sell = true, price = 100, count)
        val first = 1_000L
        val hour = 3_600_000L
        book.place(book[player], 0, purchase(count = 50, price = 120), first - hour)
        book.place(book[player], 1, purchase(count = 60, price = 110), first - hour)
        book.place(book[third], 0, purchase(count = 30, price = 105), first - hour)
        book.place(book[other], 0, sale(40), first)
        book.place(book[other], 1, sale(100), first + 3 * hour)
        assertEquals(listOf(50, 20), book[player].slots.mapNotNull { it?.offer?.done })
        assertEquals(30, book[third].slots[0]!!.offer.done)
        assertEquals(60, book[other].slots[1]!!.offer.done)

        val traders = listOf(player, other, third)
        val offers =
            traders.flatMap { trader ->
                val account = book[trader]
                account.slots.withIndex().mapNotNull { (slot, held) ->
                    held?.let { StoredOffer(account.owner, slot, it.offer) }
                }
            }
        val purchases =
            traders.flatMap { trader ->
                val account = book[trader]
                account.purchases.values.map { StoredPurchases(account.owner, it) }
            }
        val trades = traders.flatMap { trader -> book[trader].trades.map { StoredTrade(book[trader].owner, it) } }
        val restarted = OfferBook().apply { load(StoredExchange(offers, purchases, trades)) }
        assertTrue(restarted.resume(first + 4 * hour - 1).isEmpty())
        val changed = restarted.resume(first + 4 * hour)
        assertEquals(setOf(restarted[player], restarted[other]), changed)
        assertTrue(restarted.resume(first + 5 * hour).isEmpty())
        assertEquals(listOf(60, 50), restarted[player].trades.map { it.count })
        assertEquals(listOf(100, 40), restarted[other].trades.map { it.count })

        val after = traders.flatMap { restarted[it].slots.mapNotNull { slot -> slot?.offer } }
        val (sold, bought) = after.partition { it.sell }
        assertEquals(listOf(50 * 120L, 60 * 110L, 30 * 105L), bought.map { it.gold })
        assertEquals(listOf(50, 60, 30), bought.map { it.items })
        assertEquals(listOf(40, 100), sold.map { it.done })
        assertEquals(bought.sumOf { it.gold }, sold.sumOf { it.coins + it.fee })
        assertEquals(40, restarted[player].purchases.values.single().bought)
    }

    private lateinit var scope: GameTestScope
    private lateinit var book: OfferBook
    private lateinit var other: Player

    private fun GameTestState.exchange(body: GameTestScope.() -> Unit) =
        runInjectedGameTest(OfferBook::class, null, GrandExchangeScript::class) { injected ->
            scope = this
            book = injected
            book.load(StoredExchange(emptyList(), emptyList(), emptyList()))
            player.placeAt(CoordGrid(0, 50, 50, 21, 18))
            open(player)
            other = trader(CoordGrid(0, 50, 50, 25, 18))
            body()
        }

    private fun GameTestScope.trader(coords: CoordGrid): Player {
        allocZoneCollision(coords)
        return registerPlayer(coords).also { open(it) }
    }

    private fun GameTestScope.open(trader: Player) {
        val type = checkNotNull(ServerCacheManager.getNpc("npc.ge_clerk_1"))
        val clerk = spawnNpc(trader.coords.translateX(1), type)
        trader.opNpc3(clerk)
        advance(2)
        assertModalOpen("interface.ge_offers", trader)
    }

    private fun Player.press(component: String, comsub: Int?, op: IfButtonOp = IfButtonOp.Op1) =
        with(scope) { ifButton(ServerCacheManager.fromComponent(component), comsub, op) }

    private fun Player.sell(price: Long) {
        setUpSale(price)
        press("component.ge_offers:setup_confirm", null)
        scope.advance()
    }

    private fun Player.buy(obj: String, count: Int, price: Long) {
        setUpPurchase(obj, count, price)
        press("component.ge_offers:setup_confirm", null)
        scope.advance()
    }

    private fun Player.setUpSale(price: Long) {
        press("component.ge_offers:index_0", 4)
        press("component.ge_offers_side:items", 0)
        scope.advance()
        enterPrice(price)
    }

    private fun Player.setUpPurchase(obj: String, count: Int, price: Long) =
        with(scope) {
            press("component.ge_offers:index_0", 3)
            advance()
            val type = checkNotNull(ServerCacheManager.getItem(obj))
            capture.queue(ResumePObjDialogHandler(), ResumePObjDialog(type.id))
            advance()
            press("component.ge_offers:setup", 7)
            advance()
            resumeCountDialog(count)
            advance()
            enterPrice(price)
        }

    private fun Player.enterPrice(price: Long) {
        press("component.ge_offers:setup", 12)
        scope.advance()
        capture.queue(ResumePLongDialogHandler(), ResumePLongDialog(price))
        scope.advance()
    }

    private fun Player.statusesOver(ticks: Int): List<List<Int?>> =
        List(ticks) {
            scope.advance()
            statuses()
        }

    private fun Player.statuses(): List<Int?> =
        capture.filterIsInstance<UpdateStockMarketSlotV2>().map {
            when (val update = it.update) {
                is SetStockMarketSlot -> update.status
                is ResetStockMarketSlot -> null
            }
        }

    private val Player.capture: CaptureClient
        get() = client as CaptureClient

    private companion object {
        private const val COINS = "obj.coins"
        private val none = emptyList<Int?>()
    }
}
