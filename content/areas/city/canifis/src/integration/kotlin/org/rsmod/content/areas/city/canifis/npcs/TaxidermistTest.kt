package org.rsmod.content.areas.city.canifis.npcs

import dev.openrune.ServerCacheManager
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.inv.InvObj

@Execution(ExecutionMode.SAME_THREAD)
class TaxidermistTest {
    @Test
    fun GameTestState.`a full pack with the exact price swaps one fish for its stuffed form`() =
        runGameTest(Taxidermist::class) {
            holdTwoFish(coins = PRICE)
            assertTrue(stuff())
            assertEquals(InvObj(STUFFED, 1), player.inv[FISH_SLOT])
            assertEquals(1, player.inv.count(FISH))
            assertEquals(0, player.inv.count(COINS))
        }

    @Test
    fun GameTestState.`a coin short changes nothing`() =
        runGameTest(Taxidermist::class) {
            holdTwoFish(coins = PRICE - 1)
            assertNothingStuffed()
        }

    @Test
    fun GameTestState.`a fish gone from its slot since the offer costs nothing`() =
        runGameTest(Taxidermist::class) {
            holdTwoFish(coins = 2 * PRICE)
            player.inv[FISH_SLOT] = null
            assertNothingStuffed()
        }

    @Test
    fun GameTestState.`a second payment for the same slot is refused`() =
        runGameTest(Taxidermist::class) {
            holdTwoFish(coins = 2 * PRICE)
            assertTrue(stuff())
            assertNothingStuffed()
        }

    private fun GameTestScope.holdTwoFish(coins: Int) {
        player.clearInv()
        player.fillInv(InvObj("obj.kebab", 1))
        player.inv[FISH_SLOT] = InvObj(FISH, 1)
        player.inv[FISH_SLOT + 1] = InvObj(FISH, 1)
        player.inv[FISH_SLOT + 2] = InvObj(COINS, coins)
    }

    private fun GameTestScope.assertNothingStuffed() {
        val before = player.inv.objs.toList()
        assertFalse(stuff())
        assertEquals(before, player.inv.objs.toList())
    }

    private fun GameTestScope.stuff(): Boolean =
        Taxidermist().stuff(player, checkNotNull(ServerCacheManager.getItem(FISH)), FISH_SLOT)

    private companion object {
        const val FISH = "obj.poh_trophydrop_bass"
        const val STUFFED = "obj.poh_trophydrop_bass_stuffed"
        const val COINS = "obj.coins"
        const val PRICE = 1000
        const val FISH_SLOT = 3
    }
}
