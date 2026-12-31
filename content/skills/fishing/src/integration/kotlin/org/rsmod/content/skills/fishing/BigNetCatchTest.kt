package org.rsmod.content.skills.fishing

import dev.openrune.ServerCacheManager
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.skills.fishing.scripts.Fishing
import org.rsmod.game.inv.InvObj
import org.rsmod.game.stat.PlayerStatMap
import org.rsmod.map.CoordGrid

@Execution(ExecutionMode.SAME_THREAD)
class BigNetCatchTest {
    @Test
    fun GameTestState.`each thing in the net has a roll of its own and mackerel has two`() =
        haul(freeSlots = 27) { xp ->
            assertEquals(CATCH, held())
            assertEquals(PlayerStatMap.toFineXP(208.0).toInt(), xp)
        }

    @Test
    fun GameTestState.`a net that overfills the inventory gives what fits and its experience alone`() =
        haul(freeSlots = 2) { xp ->
            assertEquals(listOf("obj.leather_boots", "obj.seaweed"), held())
            assertEquals(PlayerStatMap.toFineXP(2.0).toInt(), xp)
            assertEquals(25, player.inv.count(JUNK))

            advance(ticks = 12)

            assertEquals(listOf("obj.leather_boots", "obj.seaweed"), held())
            assertEquals(25, player.inv.count(JUNK))
        }

    @Test
    fun GameTestState.`a full inventory starts no net`() =
        haul(freeSlots = 0) { xp ->
            assertEquals(emptyList<String>(), held())
            assertEquals(0, xp)
            assertEquals(27, player.inv.count(JUNK))
        }

    private fun GameTestState.haul(freeSlots: Int, check: GameTestScope.(xp: Int) -> Unit) =
        runGameTest(Fishing::class) {
            player.clearAllInvs()
            player.setBaseLevel("stat.fishing", 99)
            player.setCurrentLevel("stat.fishing", 99)
            player.xpRate = 1.0
            player.inv[0] = InvObj("obj.big_net", 1)
            for (slot in 1..27 - freeSlots) player.inv[slot] = InvObj(JUNK, 1)
            repeat(9) { random.next = 0 }
            val tile = CoordGrid(0, 50, 50, 0, 1)
            allocZoneCollision(player.coords)
            allocZoneCollision(tile)
            player.opNpc1(spawnNpc(tile, checkNotNull(ServerCacheManager.getNpc("npc.0_40_53_memberfish"))))
            val xpBefore = player.statMap.getFineXP("stat.fishing")
            advance(ticks = 5)
            check(player.statMap.getFineXP("stat.fishing") - xpBefore)
        }

    private fun GameTestScope.held(): List<String> = CATCH.distinct().flatMap { obj -> List(player.inv.count(obj)) { obj } }

    private companion object {
        const val JUNK = "obj.bucket_empty"
        val CATCH =
            listOf(
                "obj.leather_boots",
                "obj.seaweed",
                "obj.leather_gloves",
                "obj.oystershell",
                "obj.casket",
                "obj.raw_mackerel",
                "obj.raw_mackerel",
                "obj.raw_cod",
                "obj.raw_bass",
            )
    }
}
