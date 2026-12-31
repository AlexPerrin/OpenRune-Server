package org.rsmod.content.skills.fishing

import dev.openrune.ServerCacheManager
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.testing.GameTestState
import org.rsmod.content.skills.fishing.scripts.Fishing
import org.rsmod.game.inv.InvObj
import org.rsmod.map.CoordGrid

@Execution(ExecutionMode.SAME_THREAD)
class KarambwanjiFullInventoryTest {
    @Test
    fun GameTestState.`a held stack grows in a full inventory and shrimps are not caught`() =
        fish(held = 5, expected = 25)

    @Test
    fun GameTestState.`a full inventory without karambwanji catches nothing`() = fish(held = 0, expected = 0)

    @Test
    fun GameTestState.`a stack with room for one catch takes it whole`() =
        fish(held = Int.MAX_VALUE - 20, expected = Int.MAX_VALUE)

    @Test
    fun GameTestState.`a stack without room for a whole catch is left as it was`() =
        fish(held = Int.MAX_VALUE - 19, expected = Int.MAX_VALUE - 19)

    private fun GameTestState.fish(held: Int, expected: Int) =
        runGameTest(Fishing::class) {
            player.clearAllInvs()
            player.setBaseLevel("stat.fishing", 99)
            player.setCurrentLevel("stat.fishing", 99)
            player.inv[0] = InvObj("obj.net", 1)
            for (slot in 1..27) player.inv[slot] = InvObj(JUNK, 1)
            if (held > 0) player.inv[27] = InvObj(KARAMBWANJI, held)
            val junk = player.inv.count(JUNK)
            random.next = 0
            val tile = CoordGrid(0, 50, 50, 0, 1)
            allocZoneCollision(player.coords)
            allocZoneCollision(tile)
            player.opNpc1(spawnNpc(tile, checkNotNull(ServerCacheManager.getNpc("npc.0_43_47_karambwanji"))))

            advance(ticks = 5)

            assertEquals(expected, player.inv.count(KARAMBWANJI))
            assertEquals(0, player.inv.count("obj.raw_shrimp"))
            assertEquals(junk, player.inv.count(JUNK))
        }

    private companion object {
        const val KARAMBWANJI = "obj.tbwt_raw_karambwanji"
        const val JUNK = "obj.bucket_empty"
    }
}
