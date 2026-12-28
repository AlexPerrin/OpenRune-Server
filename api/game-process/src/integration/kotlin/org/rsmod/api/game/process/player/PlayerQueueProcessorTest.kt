package org.rsmod.api.game.process.player

import dev.openrune.ServerCacheManager
import dev.openrune.types.NpcMode
import org.junit.jupiter.api.Test
import org.rsmod.api.combat.commons.npc.queueCombatRetaliate
import org.rsmod.api.combat.commons.player.queueCombatRetaliate
import org.rsmod.api.death.plugin.DeathDropHooksModule
import org.rsmod.api.death.plugin.PlayerDeathScript
import org.rsmod.api.hit.plugin.PlayerHitScript
import org.rsmod.api.player.hit.modifier.NoopPlayerHitModifier
import org.rsmod.api.player.hit.queueHit
import org.rsmod.api.player.stat.hitpoints
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.hit.HitType
import org.rsmod.map.CoordGrid

class PlayerQueueProcessorTest {
    @Test
    fun GameTestState.`no death queue speed-up if last hit kills player`() =
        runDeathTest {
            val npc = spawnNpc(CoordGrid(0, 50, 50, 0, 0), man) { mode = NpcMode.None }
            player.placeAt(npc.coords.translateZ(1))
            player.setCurrentLevel("stat.hitpoints", 7)

            player.queueCombatRetaliate(npc, delay = 1)
            player.queueHit(npc, delay = 1, HitType.Typeless, damage = 5, NoopPlayerHitModifier)
            player.queueHit(npc, delay = 1, HitType.Typeless, damage = 7, NoopPlayerHitModifier)

            advance(ticks = 1)
            check(player.hitpoints == 0)
            assertFalse(player.isDelayed)

            advance(ticks = 1)
            assertTrue(player.isDelayed)
        }

    @Test
    fun GameTestState.`trigger death queue speed-up if first hit kills player`() =
        runDeathTest {
            val npc = spawnNpc(CoordGrid(0, 50, 50, 0, 0), man) { mode = NpcMode.None }
            player.placeAt(npc.coords.translateZ(1))
            player.setCurrentLevel("stat.hitpoints", 7)

            player.queueCombatRetaliate(npc, delay = 1)
            player.queueHit(npc, delay = 1, HitType.Typeless, damage = 7, NoopPlayerHitModifier)
            player.queueHit(npc, delay = 1, HitType.Typeless, damage = 5, NoopPlayerHitModifier)

            check(player.isNotDelayed)

            // On the next cycle (advance by 1), both hits (7 and 5 damage) are processed.
            // The 7 damage hit reduces the player's hitpoints to 0 and queues the death sequence.
            // Because the death queue is added at the end of the list, and the queue that submitted
            // it was not the last in the list, the death queue ends up being processed in the same
            // cycle - after the remaining queues - instead of waiting for the next cycle.
            // This is the "speed-up" bug/quirk, where (death) queues are triggered sooner than they
            // normally would.
            advance(ticks = 1)
            check(player.hitpoints == 0)
            check(!player.hasMovedPreviousCycle)

            // If death queue script was triggered, the player should now be delayed.
            assertTrue(player.isDelayed)
        }

    private fun GameTestState.runDeathTest(test: GameTestScope.() -> Unit) =
        runInjectedGameTest(
            GameTestScope::class,
            DeathDropHooksModule(),
            PlayerHitScript::class,
            PlayerDeathScript::class,
        ) {
            test()
        }

    private companion object {
        private val man by lazy { checkNotNull(ServerCacheManager.getNpc("npc.man")) }
    }
}
