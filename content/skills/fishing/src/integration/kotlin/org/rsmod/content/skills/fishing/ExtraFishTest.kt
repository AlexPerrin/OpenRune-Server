package org.rsmod.content.skills.fishing

import dev.openrune.ServerCacheManager
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.attr.AttributeKey
import org.rsmod.api.obj.charges.ObjChargeManager
import org.rsmod.api.table.InfernalToolsRow
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.skills.fishing.scripts.FishBarrelScript
import org.rsmod.content.skills.fishing.scripts.Fishing
import org.rsmod.content.skills.infernal.InfernalToolCharges
import org.rsmod.content.skills.infernal.InfernalToolCharges.Companion.INFERNAL_HARPOON
import org.rsmod.game.inv.InvObj
import org.rsmod.game.stat.PlayerStatMap
import org.rsmod.map.CoordGrid

@Execution(ExecutionMode.SAME_THREAD)
class ExtraFishTest {
    @Test
    fun GameTestState.`both fish go into an open barrel`() =
        catchTwoTuna(firstCooks = false, extraCooks = false)

    @Test
    fun GameTestState.`the infernal harpoon cooks the first fish and leaves the extra`() =
        catchTwoTuna(firstCooks = true, extraCooks = false)

    @Test
    fun GameTestState.`the infernal harpoon cooks the extra fish and leaves the first`() =
        catchTwoTuna(firstCooks = false, extraCooks = true)

    @Test
    fun GameTestState.`the infernal harpoon cooks both fish`() =
        catchTwoTuna(firstCooks = true, extraCooks = true)

    @Test
    fun GameTestState.`the catch that fills the inventory gives no extra fish`() =
        runGameTest(Fishing::class, FishBarrelScript::class) {
            prepare("obj.harpoon")
            for (slot in 2..26) player.inv[slot] = InvObj("obj.bucket_empty", 1)

            rolls(100, 0, 0)
            fish("npc.0_37_59_lobster", op = 3)

            assertEquals(1, player.inv.count(TUNA))
            assertEquals(FLAKES_HELD - 1, player.inv.count(FLAKES))
        }

    @Test
    fun GameTestState.`an extra catch that overflows its stack is not given`() =
        catchKarambwanji(held = Int.MAX_VALUE - 20, expected = Int.MAX_VALUE, flakesSpent = 1)

    @Test
    fun GameTestState.`a catch that overflows its stack gives nothing and spends no flake`() =
        catchKarambwanji(held = Int.MAX_VALUE - 19, expected = Int.MAX_VALUE - 19, flakesSpent = 0)

    @Test
    fun GameTestState.`an extra catch doubles a stack and stays out of the barrel`() =
        catchKarambwanji(held = 1, expected = 41, flakesSpent = 1)

    private fun GameTestState.catchTwoTuna(firstCooks: Boolean, extraCooks: Boolean) =
        runGameTest(Fishing::class, FishBarrelScript::class) {
            prepare("obj.infernal_harpoon")
            InfernalToolCharges(ObjChargeManager())
                .fill(player.inv, 0, InfernalToolsRow.getRow(INFERNAL_HARPOON))
            player.inv[2] = InvObj("obj.fish_barrel_open", 1)
            val fishingBefore = player.statMap.getFineXP("stat.fishing")
            val cookingBefore = player.statMap.getFineXP("stat.cooking")

            rolls(100, 0, if (firstCooks) 0 else 1, 0, if (extraCooks) 0 else 1)
            fish("npc.0_37_59_lobster", op = 3)

            val cooked = listOf(firstCooks, extraCooks).count { it }
            assertEquals(2 - cooked, barrel()[TUNA] ?: 0)
            assertEquals(0, player.inv.count(TUNA))
            assertEquals(FLAKES_HELD - 1, player.inv.count(FLAKES))
            assertEquals(
                PlayerStatMap.toFineXP(80.0).toInt(),
                player.statMap.getFineXP("stat.fishing") - fishingBefore,
            )
            assertEquals(
                PlayerStatMap.toFineXP(50.0 * cooked).toInt(),
                player.statMap.getFineXP("stat.cooking") - cookingBefore,
            )
        }

    private fun GameTestState.catchKarambwanji(held: Int, expected: Int, flakesSpent: Int) =
        runGameTest(Fishing::class, FishBarrelScript::class) {
            prepare("obj.net")
            player.inv[2] = InvObj("obj.fish_barrel_open", 1)
            player.inv[3] = InvObj(KARAMBWANJI, held)

            rolls(0, 0)
            fish("npc.0_43_47_karambwanji", op = 1)

            assertEquals(expected, player.inv.count(KARAMBWANJI))
            assertEquals(FLAKES_HELD - flakesSpent, player.inv.count(FLAKES))
            assertEquals(0, barrel()[KARAMBWANJI] ?: 0)
        }

    private fun GameTestScope.prepare(tool: String) {
        player.clearAllInvs()
        player.setBaseLevel("stat.fishing", 99)
        player.setCurrentLevel("stat.fishing", 99)
        player.xpRate = 1.0
        player.inv[0] = InvObj(tool, 1)
        player.inv[1] = InvObj(FLAKES, FLAKES_HELD)
    }

    private fun GameTestScope.rolls(first: Int, vararg rest: Int) {
        random.next = first
        for (roll in rest) random.then = roll
    }

    private fun GameTestScope.fish(npc: String, op: Int) {
        val target = CoordGrid(0, 50, 50, 0, 1)
        allocZoneCollision(player.coords)
        allocZoneCollision(target)
        val spot = spawnNpc(target, checkNotNull(ServerCacheManager.getNpc(npc)))
        if (op == 1) player.opNpc1(spot) else player.opNpc3(spot)
        advance(ticks = 7)
    }

    private fun GameTestScope.barrel(): Map<String, Int> =
        player.attr.getOrPut(BARREL_ATTR) { mutableMapOf() }

    private companion object {
        const val TUNA = "obj.raw_tuna"
        const val KARAMBWANJI = "obj.tbwt_raw_karambwanji"
        const val FLAKES = "obj.spirit_flakes"
        const val FLAKES_HELD = 10
        val BARREL_ATTR = AttributeKey<MutableMap<String, Int>>(persistenceKey = "fish_barrel")
    }
}
