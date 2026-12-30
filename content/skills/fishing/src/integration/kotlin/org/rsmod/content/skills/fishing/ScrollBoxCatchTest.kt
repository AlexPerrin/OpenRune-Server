package org.rsmod.content.skills.fishing

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import net.rsprot.protocol.game.outgoing.misc.player.MessageGame
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.api.testing.GameTestState
import org.rsmod.content.other.treasuretrails.ClueVesselScript
import org.rsmod.content.skills.fishing.scripts.Fishing
import org.rsmod.game.inv.InvObj
import org.rsmod.game.stat.PlayerStatMap
import org.rsmod.map.CoordGrid

@Execution(ExecutionMode.SAME_THREAD)
class ScrollBoxCatchTest {
    @Test
    fun GameTestState.`the fish takes the last slot and the scroll box falls to the ground`() =
        catchWithBox(freeSlots = 1, held = 0, line = "A scroll box falls to the ground as your inventory is too full.")

    @Test
    fun GameTestState.`the scroll box takes the slot after the fish`() =
        catchWithBox(freeSlots = 2, held = 1, line = "You catch a scroll box!")

    private fun GameTestState.catchWithBox(freeSlots: Int, held: Int, line: String) =
        runInjectedGameTest(ObjRepository::class, null, Fishing::class, ClueVesselScript::class) { objRepo ->
            player.observerUUID = 1L
            player.clearAllInvs()
            player.setBaseLevel(FISHING, 99)
            player.setCurrentLevel(FISHING, 99)
            player.xpRate = 1.0
            player.inv[0] = InvObj("obj.lobster_pot", 1)
            for (slot in 1 until 28 - freeSlots) player.inv[slot] = InvObj(FILLER, 1)
            val target = CoordGrid(0, 50, 50, 0, 1)
            allocZoneCollision(player.coords)
            allocZoneCollision(target)
            val spot = spawnNpc(target, checkNotNull(ServerCacheManager.getNpc("npc.0_37_59_lobster")))
            val before = player.statMap.getFineXP(FISHING)
            random.next = 0
            random.then = 0
            repeat(4) { random.then = 1 }

            player.opNpc1(spot)
            advanceUntil({ player.statMap.getFineXP(FISHING) > before }, timeoutTicks = 12)

            val box = SCROLL_BOX.asRSCM(RSCMType.OBJ)
            val dropped = objRepo.findAll(player.coords).filter { it.type == box }.sumOf { it.count }
            assertEquals(1, player.inv.count("obj.raw_lobster"))
            assertEquals(held, player.inv.count(SCROLL_BOX))
            assertEquals(1 - held, dropped)
            assertEquals(27 - freeSlots, player.inv.count(FILLER))
            assertEquals(PlayerStatMap.toFineXP(90.0).toInt(), player.statMap.getFineXP(FISHING) - before)
            val messages = client.mapOf(MessageGame::message)
            assertEquals(listOf("You catch a lobster.", line), messages.takeLast(2))
        }

    private companion object {
        const val FISHING = "stat.fishing"
        const val FILLER = "obj.bucket_empty"
        const val SCROLL_BOX = "obj.league_clue_box_beginner"
    }
}
