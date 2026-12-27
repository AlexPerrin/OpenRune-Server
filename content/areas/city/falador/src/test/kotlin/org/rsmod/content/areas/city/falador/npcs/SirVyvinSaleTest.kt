package org.rsmod.content.areas.city.falador.npcs

import dev.openrune.ServerCacheManager
import java.nio.file.Path
import kotlin.io.path.useLines
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.annotations.InternalApi
import org.rsmod.api.invtx.InvTransactions
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.objtx.TransactionResult

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
class SirVyvinSaleTest {
    @Test
    fun `a full inventory refuses the sale and keeps the coins`() {
        val player = playerWithCoins(PRICE + 1)
        player.fillFrom(1)

        assertEquals(TransactionResult.NotEnoughSpace, player.buyWhiteArmour(BODY, PRICE))

        assertEquals(PRICE + 1, player.inv.physicalCount(COINS))
        assertEquals(0, player.inv.physicalCount(BODY))
    }

    @Test
    fun `a full inventory uses the slot the exact price empties`() {
        val player = playerWithCoins(PRICE)
        player.fillFrom(1)

        assertNull(player.buyWhiteArmour(BODY, PRICE))

        assertEquals(0, player.inv.physicalCount(COINS))
        assertEquals(1, player.inv.physicalCount(BODY))
        assertEquals(player.inv.size - 1, player.inv.physicalCount("obj.spade"))
    }

    @Test
    fun `a repeat after the coins are gone takes nothing and gives nothing`() {
        val player = playerWithCoins(PRICE * 2 - 1)

        assertNull(player.buyWhiteArmour(BODY, PRICE))
        assertEquals(TransactionResult.NotEnoughObjCount, player.buyWhiteArmour(BODY, PRICE))

        assertEquals(PRICE - 1, player.inv.physicalCount(COINS))
        assertEquals(1, player.inv.physicalCount(BODY))
    }

    @Test
    fun `a full coin stack pays the price exactly`() {
        val player = playerWithCoins(Int.MAX_VALUE)

        assertNull(player.buyWhiteArmour(BODY, PRICE))

        assertEquals(Int.MAX_VALUE - PRICE, player.inv.physicalCount(COINS))
        assertEquals(1, player.inv.physicalCount(BODY))
    }

    @OptIn(InternalApi::class)
    private fun playerWithCoins(coins: Int): Player = Player().apply {
        inv = Inventory("inv.inv")
        inv[0] = InvObj(COINS, coins)
    }

    private fun Player.fillFrom(first: Int) {
        for (slot in first until inv.size) {
            inv[slot] = InvObj("obj.spade")
        }
    }

    private companion object {
        const val COINS = "obj.coins"
        const val BODY = "obj.white_chainbody"
        const val PRICE = 1440
        val TRANSACTIONS =
            Class.forName("org.rsmod.api.invtx.InvTransactionsScriptKt")
                .getDeclaredField("cachedInventoryTransactions")
                .apply { isAccessible = true }
        var previousTransactions: Any? = null

        @JvmStatic
        @BeforeAll
        fun loadCache() {
            previousTransactions = TRANSACTIONS.get(null)
            val revision = Path.of("game.example.yml").useLines { lines ->
                lines.first { it.startsWith("revision:") }
                    .substringAfter(':')
                    .trim()
                    .substringBefore('.')
                    .toInt()
            }
            ServerCacheManager.init(revision).close()
            TRANSACTIONS.set(null, InvTransactions.from())
        }

        @JvmStatic
        @AfterAll
        fun restoreTransactions() {
            TRANSACTIONS.set(null, previousTransactions)
        }
    }
}
