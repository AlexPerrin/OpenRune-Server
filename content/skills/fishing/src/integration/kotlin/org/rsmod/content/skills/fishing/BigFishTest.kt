package org.rsmod.content.skills.fishing

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.attr.AttributeKey
import org.rsmod.api.invtx.invAdd
import org.rsmod.api.obj.charges.ObjChargeManager
import org.rsmod.api.player.events.skilling.SkillingProductPrepareEvent
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.api.script.onEvent
import org.rsmod.api.table.InfernalToolsRow
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.interfaces.collectionlog.collectionTransmit
import org.rsmod.content.skills.fishing.scripts.FishBarrelScript
import org.rsmod.content.skills.fishing.scripts.Fishing
import org.rsmod.content.skills.infernal.InfernalToolCharges
import org.rsmod.game.inv.InvObj
import org.rsmod.game.stat.PlayerStatMap
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

@Execution(ExecutionMode.SAME_THREAD)
class BigFishTest {
    @Test
    fun GameTestState.`a big bass takes the place of the raw bass and leaves the open barrel alone`() =
        catchBigFish("obj.big_net", SHARK_SPOT, op = 1, "obj.raw_bass", "obj.poh_trophydrop_bass", xp = 100.0, missed = 8)

    @Test
    fun GameTestState.`the infernal harpoon does not cook a big swordfish`() =
        catchBigFish(INFERNAL_HARPOON, LOBSTER_SPOT, op = 3, "obj.raw_swordfish", "obj.poh_trophydrop_swordfish", xp = 100.0)

    @Test
    fun GameTestState.`the infernal harpoon does not cook a big shark`() =
        catchBigFish(INFERNAL_HARPOON, SHARK_SPOT, op = 3, RAW_SHARK, BIG_SHARK, xp = 110.0)

    @Test
    fun GameTestState.`a missed big fish roll gives the raw fish alone`() =
        runGameTest(Fishing::class, FishBarrelScript::class) {
            prepare("obj.harpoon")

            rolls(0, 1)
            fish(SHARK_SPOT, op = 3)

            assertEquals(1, player.inv.count(RAW_SHARK))
            assertEquals(0, player.inv.count(BIG_SHARK))
            assertEquals(0, player.collectionTransmit.count(BIG_SHARK))
        }

    @Test
    fun GameTestState.`spirit flakes give a second big fish that the collection log does not count`() =
        catchWithFlakes(freeSlots = 2, expected = 2)

    @Test
    fun GameTestState.`a big fish that fills the inventory gives no second one`() =
        catchWithFlakes(freeSlots = 1, expected = 1)

    @Test
    fun GameTestState.`a big fish whose slot is taken during the catch falls to the ground`() =
        runInjectedGameTest(ObjRepository::class, null, Fishing::class, FishBarrelScript::class, SlotTakenScript::class) { objRepo ->
            prepare("obj.harpoon")
            for (slot in 1 until 27) player.inv[slot] = InvObj("obj.bucket_empty", 1)

            catchToGround(objRepo)

            assertEquals(1, player.inv.count(SLOT_TAKER))
            assertEquals(26, player.inv.count("obj.bucket_empty"))
        }

    @Test
    fun GameTestState.`a big fish falls to the ground from a full inventory with room in its open barrel`() =
        runInjectedGameTest(ObjRepository::class, null, Fishing::class, FishBarrelScript::class) { objRepo ->
            prepare("obj.harpoon")
            player.inv[1] = InvObj("obj.fish_barrel_open", 1)
            for (slot in 2 until 28) player.inv[slot] = InvObj("obj.bucket_empty", 1)

            catchToGround(objRepo)

            assertEquals(1, player.inv.count("obj.fish_barrel_open"))
            assertEquals(26, player.inv.count("obj.bucket_empty"))
        }

    private fun GameTestScope.catchToGround(objRepo: ObjRepository) {
        val before = player.statMap.getFineXP("stat.fishing")
        val bigShark = BIG_SHARK.asRSCM(RSCMType.OBJ)

        rolls(0, 0)
        fish(SHARK_SPOT, op = 3)

        assertEquals(1, objRepo.findAll(player.coords).filter { it.type == bigShark }.sumOf { it.count })
        assertEquals(0, player.inv.count(BIG_SHARK))
        assertEquals(0, player.inv.count(RAW_SHARK))
        assertEquals(0, player.attr.getOrPut(BARREL_ATTR) { mutableMapOf() }.values.sum())
        assertEquals(1, player.collectionTransmit.count(BIG_SHARK))
        assertEquals(PlayerStatMap.toFineXP(110.0).toInt(), player.statMap.getFineXP("stat.fishing") - before)
        assertMessageSent("You catch an enormous shark!")
    }

    private fun GameTestState.catchWithFlakes(freeSlots: Int, expected: Int) =
        runGameTest(Fishing::class, FishBarrelScript::class) {
            prepare("obj.harpoon")
            player.inv[1] = InvObj(FLAKES, 10)
            for (slot in 2 until 28 - freeSlots) player.inv[slot] = InvObj("obj.bucket_empty", 1)

            rolls(0, 0, 0)
            fish(SHARK_SPOT, op = 3)

            assertEquals(expected, player.inv.count(BIG_SHARK))
            assertEquals(0, player.inv.count(RAW_SHARK))
            assertEquals(9, player.inv.count(FLAKES))
            assertEquals(26 - freeSlots, player.inv.count("obj.bucket_empty"))
            assertEquals(1, player.collectionTransmit.count(BIG_SHARK))
        }

    private fun GameTestState.catchBigFish(tool: String, npc: String, op: Int, raw: String, big: String, xp: Double, missed: Int = 0) =
        runGameTest(Fishing::class, FishBarrelScript::class) {
            prepare(tool)
            player.inv[1] = InvObj("obj.fish_barrel_open", 1)
            player.inv[2] = InvObj(raw, 1)
            val fishingBefore = player.statMap.getFineXP("stat.fishing")
            val cookingBefore = player.statMap.getFineXP("stat.cooking")

            repeat(missed) { random.next = 100 }
            rolls(0, 0)
            fish(npc, op)

            assertEquals(1, player.inv.count(big))
            assertEquals(1, player.inv.count(raw))
            assertEquals(0, player.attr.getOrPut(BARREL_ATTR) { mutableMapOf() }.values.sum())
            assertEquals(1, player.collectionTransmit.count(big))
            assertEquals(PlayerStatMap.toFineXP(xp).toInt(), player.statMap.getFineXP("stat.fishing") - fishingBefore)
            assertEquals(cookingBefore, player.statMap.getFineXP("stat.cooking"))
        }

    private fun GameTestScope.prepare(tool: String) {
        player.observerUUID = 1L
        player.clearAllInvs()
        player.collectionTransmit.fillNulls()
        player.setBaseLevel("stat.fishing", 99)
        player.setCurrentLevel("stat.fishing", 99)
        player.xpRate = 1.0
        player.inv[0] = InvObj(tool, 1)
        if (tool == INFERNAL_HARPOON) {
            InfernalToolCharges(ObjChargeManager())
                .fill(player.inv, 0, InfernalToolsRow.getRow("dbrow.infernal_tool_harpoon"))
        }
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
        val before = player.statMap.getFineXP("stat.fishing")
        if (op == 1) player.opNpc1(spot) else player.opNpc3(spot)
        advanceUntil({ player.statMap.getFineXP("stat.fishing") > before }, timeoutTicks = 12)
    }

    private class SlotTakenScript : PluginScript() {
        override fun ScriptContext.startup() {
            onEvent<SkillingProductPrepareEvent> { product.player.invAdd(product.player.inv, SLOT_TAKER) }
        }
    }

    private companion object {
        const val SLOT_TAKER = "obj.bucket_water"
        const val INFERNAL_HARPOON = "obj.infernal_harpoon"
        const val RAW_SHARK = "obj.raw_shark"
        const val BIG_SHARK = "obj.poh_trophydrop_shark"
        const val FLAKES = "obj.spirit_flakes"
        const val LOBSTER_SPOT = "npc.0_37_59_lobster"
        const val SHARK_SPOT = "npc.0_40_53_memberfish"
        val BARREL_ATTR = AttributeKey<MutableMap<String, Int>>(persistenceKey = "fish_barrel")
    }
}
