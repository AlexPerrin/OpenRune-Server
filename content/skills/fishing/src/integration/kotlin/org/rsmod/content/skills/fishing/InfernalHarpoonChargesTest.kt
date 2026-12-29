package org.rsmod.content.skills.fishing

import dev.openrune.ServerCacheManager
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.obj.charges.ObjChargeManager
import org.rsmod.api.player.interact.HeldUInteractions
import org.rsmod.api.player.righthand
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.skills.fishing.InfernalHarpoonCharges.Companion.CHARGED
import org.rsmod.content.skills.fishing.InfernalHarpoonCharges.Companion.EMPTY
import org.rsmod.content.skills.fishing.InfernalHarpoonCharges.Companion.MAX_CHARGES
import org.rsmod.content.skills.fishing.scripts.Fishing
import org.rsmod.content.skills.fishing.scripts.InfernalHarpoonScript
import org.rsmod.game.inv.InvObj
import org.rsmod.map.CoordGrid

@Execution(ExecutionMode.SAME_THREAD)
class InfernalHarpoonChargesTest {
    private val objCharges = ObjChargeManager()
    private val charges = InfernalHarpoonCharges(objCharges)

    @Test
    fun GameTestState.`a dragon harpoon and a stone make one full harpoon in a full inventory`() =
        runHarpoonTest {
            hold(DRAGON, STONE)
            for (slot in 2..27) player.inv[slot] = InvObj(JUNK, 1)

            useOnFirst(slot = 1)
            useOnFirst(slot = 1)

            assertHeld(charged = 1, stones = 0, dragons = 0)
            assertEquals(MAX_CHARGES, charges.left(player.inv[0]))
            assertEquals(26, player.inv.count(JUNK))
        }

    @Test
    fun GameTestState.`a stone fills a part used harpoon once`() =
        runHarpoonTest {
            hold(CHARGED, STONE, STONE)
            setCharges(1_234)

            useOnFirst(slot = 1)
            useOnFirst(slot = 2)

            assertHeld(charged = 1, stones = 1, dragons = 0)
            assertEquals(MAX_CHARGES, charges.left(player.inv[0]))
        }

    @Test
    fun GameTestState.`a dragon harpoon fills an uncharged harpoon and is spent`() =
        runHarpoonTest {
            hold(EMPTY, DRAGON)

            useOnFirst(slot = 1)

            assertHeld(charged = 1, stones = 0, dragons = 0)
            assertEquals(0, player.inv.count(EMPTY))
            assertEquals(MAX_CHARGES, charges.left(player.inv[0]))
        }

    @Test
    fun GameTestState.`a stone that is gone fills nothing`() =
        runHarpoonTest {
            hold(EMPTY, STONE)
            player.inv[1] = null

            useOnFirst(slot = 1)

            assertHeld(charged = 0, stones = 0, dragons = 0)
            assertEquals(1, player.inv.count(EMPTY))
        }

    @Test
    fun GameTestState.`the last charge leaves an uncharged harpoon in the hand`() =
        runHarpoonTest {
            charges.fill(player.inv, 0)
            setCharges(1)
            player.righthand = player.inv[0]
            player.inv[0] = null

            fishTuna(cooks = true)

            assertTrue(player.righthand?.id == InvObj(EMPTY).id)
            assertEquals(0, player.inv.count(TUNA))
            assertHeld(charged = 0, stones = 0, dragons = 0)
        }

    @Test
    fun GameTestState.`an uncharged harpoon still fishes and cooks nothing`() =
        runHarpoonTest {
            hold(EMPTY)

            fishTuna(cooks = true)

            assertEquals(1, player.inv.count(EMPTY))
            assertEquals(1, player.inv.count(TUNA))
        }

    @Test
    fun GameTestState.`a harpoon that is switched off spends no charge`() =
        runHarpoonTest {
            charges.fill(player.inv, 0)
            player.setVarBit("varbit.infernal_harpoon_keeps_raw", 1)

            fishTuna(cooks = true)

            assertEquals(MAX_CHARGES, charges.left(player.inv[0]))
            assertEquals(1, player.inv.count(TUNA))
        }

    @Test
    fun GameTestState.`a fish that is not cooked spends no charge`() =
        runHarpoonTest {
            charges.fill(player.inv, 0)

            fishTuna(cooks = false)

            assertEquals(MAX_CHARGES, charges.left(player.inv[0]))
            assertEquals(1, player.inv.count(TUNA))
        }

    @Test
    fun GameTestState.`a cooked fish and its cooked extra take a charge each`() =
        runHarpoonTest {
            charges.fill(player.inv, 0)
            player.inv[1] = InvObj("obj.spirit_flakes", 5)

            fishTuna(cooks = true, extra = true)

            assertEquals(MAX_CHARGES - 2, charges.left(player.inv[0]))
            assertEquals(0, player.inv.count(TUNA))
            assertEquals(4, player.inv.count("obj.spirit_flakes"))
        }

    private fun GameTestState.runHarpoonTest(body: GameTestScope.() -> Unit) =
        runGameTest(Fishing::class, InfernalHarpoonScript::class) {
            player.clearAllInvs()
            for (stat in listOf("stat.fishing", "stat.cooking")) {
                player.setBaseLevel(stat, 99)
                player.setCurrentLevel(stat, 99)
            }
            body()
        }

    private fun GameTestScope.hold(vararg objs: String) {
        objs.forEachIndexed { slot, obj -> player.inv[slot] = InvObj(obj, 1) }
    }

    private fun GameTestScope.setCharges(left: Int) =
        objCharges.setValue(player.inv, 0, "varobj.charges_16383", left)

    private fun GameTestScope.useOnFirst(slot: Int) {
        val target = checkNotNull(ServerCacheManager.getItem(checkNotNull(player.inv[0]).id))
        val used = checkNotNull(ServerCacheManager.getItem(player.inv[slot]?.id ?: InvObj(STONE).id))
        player.withProtectedAccess {
            HeldUInteractions(eventBus).interact(this, inv, used, slot, target, 0)
        }
    }

    private fun GameTestScope.fishTuna(cooks: Boolean, extra: Boolean = false) {
        val cook = if (cooks) 0 else 1
        random.next = 100
        random.then = 0
        random.then = cook
        if (extra) {
            random.then = 0
            random.then = cook
        }
        val tile = CoordGrid(0, 50, 50, 0, 1)
        allocZoneCollision(player.coords)
        allocZoneCollision(tile)
        player.opNpc3(spawnNpc(tile, checkNotNull(ServerCacheManager.getNpc("npc.0_37_59_lobster"))))
        advance(ticks = 6)
    }

    private fun GameTestScope.assertHeld(charged: Int, stones: Int, dragons: Int) {
        assertEquals(charged, player.inv.count(CHARGED))
        assertEquals(stones, player.inv.count(STONE))
        assertEquals(dragons, player.inv.count(DRAGON))
    }

    private companion object {
        const val DRAGON = "obj.dragon_harpoon"
        const val STONE = "obj.smouldering_stone"
        const val JUNK = "obj.bucket_empty"
        const val TUNA = "obj.raw_tuna"
    }
}
