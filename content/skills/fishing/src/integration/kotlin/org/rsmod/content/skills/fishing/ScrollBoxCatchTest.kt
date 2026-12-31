package org.rsmod.content.skills.fishing

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import net.rsprot.protocol.game.outgoing.misc.player.MessageGame
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.attr.AttributeKey
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.other.treasuretrails.ClueVesselScript
import org.rsmod.content.skills.fishing.scripts.FishBarrelScript
import org.rsmod.content.skills.fishing.scripts.Fishing
import org.rsmod.game.entity.Npc
import org.rsmod.game.inv.InvObj
import org.rsmod.game.stat.PlayerStatMap
import org.rsmod.map.CoordGrid

@Execution(ExecutionMode.SAME_THREAD)
class ScrollBoxCatchTest {
    @Test
    fun GameTestState.`the fish takes the last slot and the scroll box falls to the ground`() =
        catchWithBox(freeSlots = 1, held = 0, line = FALLS)

    @Test
    fun GameTestState.`the scroll box takes the slot after the fish`() =
        catchWithBox(freeSlots = 2, held = 1, line = CATCHES)

    @Test
    fun GameTestState.`the fish of a full inventory goes into the open barrel and the scroll box falls to the ground`() =
        catchWithBox(freeSlots = 0, held = 0, line = FALLS, stored = 27, stores = 1)

    @Test
    fun GameTestState.`the scroll box takes the last slot when the fish goes into the open barrel`() =
        catchWithBox(freeSlots = 1, held = 1, line = CATCHES, stored = 27, stores = 1)

    @Test
    fun GameTestState.`the fish takes the last slot when the open barrel is full`() =
        catchWithBox(freeSlots = 1, held = 0, line = FALLS, stored = 28, stores = 0)

    @Test
    fun GameTestState.`a full inventory catches and wins nothing`() = catchNothing(stored = null)

    @Test
    fun GameTestState.`a full inventory with a full open barrel catches and wins nothing`() = catchNothing(stored = 28)

    private fun GameTestState.catchWithBox(freeSlots: Int, held: Int, line: String, stored: Int? = null, stores: Int = 0) =
        runInjectedGameTest(ObjRepository::class, null, Fishing::class, FishBarrelScript::class, ClueVesselScript::class) { objRepo ->
            prepare(freeSlots, stored)
            val fillers = player.inv.count(FILLER)
            val before = player.statMap.getFineXP(FISHING)

            player.opNpc1(lobsterSpot())
            advanceUntil({ player.statMap.getFineXP(FISHING) > before }, timeoutTicks = 12)

            assertEquals(1 - stores, player.inv.count(LOBSTER))
            assertEquals(stores, barrel()[LOBSTER] ?: 0)
            assertEquals(stored ?: 0, barrel()[SHARK] ?: 0)
            assertEquals(held, player.inv.count(SCROLL_BOX))
            assertEquals(1 - held, dropped(objRepo, SCROLL_BOX))
            assertEquals(0, dropped(objRepo, LOBSTER))
            assertEquals(fillers, player.inv.count(FILLER))
            assertEquals(PlayerStatMap.toFineXP(90.0).toInt(), player.statMap.getFineXP(FISHING) - before)
            val messages = client.mapOf(MessageGame::message)
            assertEquals(listOf("You catch a lobster.", line), messages.takeLast(2))
        }

    private fun GameTestState.catchNothing(stored: Int?) =
        runInjectedGameTest(ObjRepository::class, null, Fishing::class, FishBarrelScript::class, ClueVesselScript::class) { objRepo ->
            prepare(freeSlots = 0, stored)
            val held = player.inv.map { it }
            val before = player.statMap.getFineXP(FISHING)

            player.opNpc1(lobsterSpot())
            advance(ticks = 12)

            assertEquals(held, player.inv.map { it })
            assertEquals(stored ?: 0, barrel().values.sum())
            assertEquals(0, dropped(objRepo, SCROLL_BOX) + dropped(objRepo, LOBSTER))
            assertEquals(before, player.statMap.getFineXP(FISHING))
        }

    private fun GameTestScope.prepare(freeSlots: Int, stored: Int?) {
        player.observerUUID = 1L
        player.clearAllInvs()
        player.setBaseLevel(FISHING, 99)
        player.setCurrentLevel(FISHING, 99)
        player.xpRate = 1.0
        player.inv[0] = InvObj("obj.lobster_pot", 1)
        for (slot in 1 until 28 - freeSlots) player.inv[slot] = InvObj(FILLER, 1)
        if (stored != null) {
            player.inv[1] = InvObj("obj.fish_barrel_open", 1)
            player.attr.getOrPut(BARREL_ATTR) { mutableMapOf() }[SHARK] = stored
        }
        random.next = 0
        random.then = 0
        repeat(4) { random.then = 1 }
    }

    private fun GameTestScope.lobsterSpot(): Npc {
        val target = CoordGrid(0, 50, 50, 0, 1)
        allocZoneCollision(player.coords)
        allocZoneCollision(target)
        return spawnNpc(target, checkNotNull(ServerCacheManager.getNpc("npc.0_37_59_lobster")))
    }

    private fun GameTestScope.dropped(objRepo: ObjRepository, obj: String): Int {
        val type = obj.asRSCM(RSCMType.OBJ)
        return objRepo.findAll(player.coords).filter { it.type == type }.sumOf { it.count }
    }

    private fun GameTestScope.barrel(): Map<String, Int> = player.attr.getOrPut(BARREL_ATTR) { mutableMapOf() }

    private companion object {
        const val FISHING = "stat.fishing"
        const val FILLER = "obj.bucket_empty"
        const val LOBSTER = "obj.raw_lobster"
        const val SHARK = "obj.raw_shark"
        const val SCROLL_BOX = "obj.league_clue_box_beginner"
        const val CATCHES = "You catch a scroll box!"
        const val FALLS = "A scroll box falls to the ground as your inventory is too full."
        val BARREL_ATTR = AttributeKey<MutableMap<String, Int>>(persistenceKey = "fish_barrel")
    }
}
