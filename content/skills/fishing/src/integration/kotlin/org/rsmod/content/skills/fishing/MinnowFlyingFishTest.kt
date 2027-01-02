package org.rsmod.content.skills.fishing

import dev.openrune.ServerCacheManager
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.skills.fishing.scripts.Fishing
import org.rsmod.content.skills.fishing.scripts.FishingSpotMoves
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.map.CoordGrid

@Execution(ExecutionMode.SAME_THREAD)
class MinnowFlyingFishTest {
    @Test
    fun GameTestState.`each jump eats what it rolls, every fourth tick, and nothing is caught`() =
        runGameTest(Fishing::class) {
            val spot = spawnSpot()
            player.equipFisher(minnows = 100)
            random.next = 16
            random.then = 26
            val xp = player.statMap.getFineXP("stat.fishing")
            player.opNpc1(spot)

            val held =
                (1..8).map {
                    advance()
                    player.inv.count(MINNOW)
                }

            assertEquals(listOf(100, 100, 100, 84, 84, 84, 84, 58), held)
            assertMessageSent(EATEN)
            assertEquals(xp, player.statMap.getFineXP("stat.fishing"))
        }

    @Test
    fun GameTestState.`fewer minnows than it eats are eaten whole, and an empty stack loses nothing more`() =
        runGameTest(Fishing::class) {
            val spot = spawnSpot()
            player.equipFisher(minnows = 5)
            for (slot in 2 until player.inv.size) player.inv[slot] = InvObj(BEER, 1)
            player.opNpc1(spot)

            advance(ticks = 12)

            assertEquals(0, player.inv.count(MINNOW))
            assertEquals(1, player.inv.count(NET))
            assertEquals(player.inv.size - 2, player.inv.count(BEER))
        }

    @Test
    fun GameTestState.`who holds no minnows loses nothing and is told nothing`() =
        runGameTest(Fishing::class) {
            val spot = spawnSpot()
            player.equipFisher(minnows = 0)
            player.opNpc1(spot)

            advance(ticks = 12)

            assertEquals(1, player.inv.count(NET))
            assertEquals(1, player.inv.occupiedSpace())
            assertMessageNotSent(EATEN)
        }

    @Test
    fun GameTestState.`a full stack loses exactly what is eaten`() =
        runGameTest(Fishing::class) {
            val spot = spawnSpot()
            player.equipFisher(minnows = Int.MAX_VALUE)
            random.next = 20
            player.opNpc1(spot)

            advance(ticks = 4)

            assertEquals(Int.MAX_VALUE - 20, player.inv.count(MINNOW))
        }

    @Test
    fun GameTestState.`a second click and a second fisher cost each player one meal a jump`() =
        runGameTest(Fishing::class) {
            val spot = spawnSpot()
            val other = registerPlayer(CoordGrid(0, 50, 50, 1, 1))
            player.equipFisher(minnows = 100)
            other.equipFisher(minnows = 100)
            random.next = 20
            random.then = 20
            player.opNpc1(spot)
            player.opNpc1(spot)
            other.opNpc1(spot)

            advance(ticks = 5)

            assertEquals(80, player.inv.count(MINNOW))
            assertEquals(80, other.inv.count(MINNOW))
        }

    @Test
    fun GameTestState.`only the minnows still held in the tick of the jump are eaten`() =
        runGameTest(Fishing::class) {
            val spot = spawnSpot()
            player.equipFisher(minnows = 100)
            player.opNpc1(spot)
            advance(ticks = 3)
            player.inv[1] = InvObj(MINNOW, 3)

            advance()

            assertEquals(0, player.inv.count(MINNOW))
            assertEquals(1, player.inv.count(NET))
        }

    @Test
    fun GameTestState.`who walks off or logs out in the tick of the jump keeps every minnow`() =
        runGameTest(Fishing::class) {
            val spot = spawnSpot()
            val other = registerPlayer(CoordGrid(0, 50, 50, 1, 1))
            player.equipFisher(minnows = 100)
            other.equipFisher(minnows = 100)
            player.opNpc1(spot)
            other.opNpc1(spot)
            advance(ticks = 3)
            player.moveGameClick(player.coords.translateX(-2))
            unregisterPlayer(other)

            advance(ticks = 8)

            assertEquals(100, player.inv.count(MINNOW))
            assertEquals(100, other.inv.count(MINNOW))
        }

    @Test
    fun GameTestState.`one move in ten brings a flying fish, and the next takes it away`() =
        runGameTest(FishingSpotMoves::class) {
            val tile = CoordGrid(2609, 3444, 0)
            allocZoneCollision(tile)
            val spot = spawnNpc(tile, checkNotNull(ServerCacheManager.getNpc(SPOT)))
            val rolled =
                listOf(1, 0, 9).map { roll ->
                    spot.aiTimer(1)
                    random.next = 25
                    random.then = 0
                    random.then = roll
                    advance(ticks = 2)
                    spot.vars[FLYING_FISH]
                }

            assertEquals(listOf(0, 1, 0), rolled)
        }

    private fun GameTestScope.spawnSpot(): Npc {
        val tile = CoordGrid(0, 50, 50, 0, 1)
        allocZoneCollision(tile)
        return spawnNpc(tile, checkNotNull(ServerCacheManager.getNpc(SPOT))) { vars[FLYING_FISH] = 1 }
    }

    private fun Player.equipFisher(minnows: Int) {
        inv.fillNulls()
        inv[0] = InvObj(NET, 1)
        if (minnows > 0) inv[1] = InvObj(MINNOW, minnows)
        statMap.setBaseLevel("stat.fishing", 99.toByte())
        statMap.setCurrentLevel("stat.fishing", 99.toByte())
    }

    private companion object {
        const val SPOT = "npc.minnow_fishingspot1"
        const val FLYING_FISH = "varn.minnow_flying_fish"
        const val NET = "obj.net"
        const val MINNOW = "obj.minnow"
        const val BEER = "obj.beer"
        const val EATEN = "A flying fish jumps up and eats some of your minnows!"
    }
}
