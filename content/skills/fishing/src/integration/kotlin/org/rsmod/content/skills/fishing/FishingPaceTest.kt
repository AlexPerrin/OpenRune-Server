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
class FishingPaceTest {
    @Test
    fun GameTestState.`a small net rolls every sixth tick`() =
        assertCatches("npc.0_43_47_karambwanji", 1, listOf(5, 11, 17), "obj.net")

    @Test
    fun GameTestState.`a big net rolls every sixth tick`() =
        assertCatches("npc.0_40_53_memberfish", 1, listOf(5, 11, 17), "obj.big_net")

    @Test
    fun GameTestState.`a pot rolls every sixth tick`() =
        assertCatches("npc.0_37_59_lobster", 1, listOf(5, 11, 17), "obj.lobster_pot")

    @Test
    fun GameTestState.`a harpoon rolls every sixth tick`() =
        assertCatches("npc.0_37_59_lobster", 3, listOf(6, 12, 18), "obj.harpoon")

    @Test
    fun GameTestState.`bare hands roll every sixth tick`() =
        assertCatches("npc.0_37_59_lobster", 3, listOf(8, 14, 20))

    @Test
    fun GameTestState.`a fishing rod rolls every fifth tick`() =
        assertCatches("npc.0_38_49_freshfish", 3, listOf(6, 11, 16), "obj.fishing_rod", "obj.fishing_bait")

    @Test
    fun GameTestState.`a fly fishing rod rolls every fifth tick`() =
        assertCatches("npc.0_38_49_freshfish", 1, listOf(5, 10, 15), "obj.fly_fishing_rod", "obj.feather")

    @Test
    fun GameTestState.`a barbarian rod rolls every fifth tick`() =
        assertCatches(
            "npc.0_39_54_brut_fishing_spot",
            1,
            listOf(5, 10, 15),
            "obj.brut_fishing_rod",
            "obj.fishing_bait",
        )

    @Test
    fun GameTestState.`minnows are rolled every second tick`() =
        assertCatches("npc.minnow_fishingspot1", 1, listOf(4, 6, 8), "obj.net")

    @Test
    fun GameTestState.`a catch of minnows grows with the level`() {
        for ((level, count) in listOf(82 to 10, 84 to 10, 85 to 11, 90 to 12, 95 to 13, 99 to 14)) {
            runGameTest(Fishing::class) {
                player.clearAllInvs()
                player.setBaseLevel("stat.fishing", level)
                player.setCurrentLevel("stat.fishing", level)
                player.inv[0] = InvObj("obj.net", 1)
                random.next = 0
                val tile = CoordGrid(0, 50, 50, 0, 1)
                allocZoneCollision(player.coords)
                allocZoneCollision(tile)
                player.opNpc1(spawnNpc(tile, checkNotNull(ServerCacheManager.getNpc("npc.minnow_fishingspot1"))))

                advance(ticks = 4)

                assertEquals(count, player.inv.count("obj.minnow"))
            }
        }
    }

    private fun GameTestState.assertCatches(npc: String, op: Int, expected: List<Int>, vararg carried: String) =
        runGameTest(Fishing::class) {
            player.clearAllInvs()
            for (stat in listOf("stat.fishing", "stat.strength", "stat.agility")) {
                player.setBaseLevel(stat, 99)
                player.setCurrentLevel(stat, 99)
            }
            player.xpRate = 1.0
            carried.forEachIndexed { slot, obj -> player.inv[slot] = InvObj(obj, if (slot == 0) 1 else 100) }
            repeat(ROLLS) { random.next = 0 }
            val tile = CoordGrid(0, 50, 50, 0, 1)
            allocZoneCollision(player.coords)
            allocZoneCollision(tile)
            val spot = spawnNpc(tile, checkNotNull(ServerCacheManager.getNpc(npc)))
            if (op == 1) player.opNpc1(spot) else player.opNpc3(spot)

            val catches =
                (1..expected.last()).filter {
                    val before = player.statMap.getFineXP("stat.fishing")
                    advance()
                    player.statMap.getFineXP("stat.fishing") > before
                }

            assertEquals(expected, catches)
        }

    private companion object {
        const val ROLLS = 30
    }
}
