package org.rsmod.content.skills.fishing

import dev.openrune.ServerCacheManager
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.obj.charges.ObjChargeManager
import org.rsmod.api.player.righthand
import org.rsmod.api.table.InfernalToolsRow
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.skills.fishing.scripts.Fishing
import org.rsmod.content.skills.infernal.InfernalToolCharges
import org.rsmod.content.skills.infernal.InfernalToolCharges.Companion.INFERNAL_HARPOON
import org.rsmod.content.skills.infernal.InfernalToolCharges.Companion.MAX_CHARGES
import org.rsmod.game.inv.InvObj
import org.rsmod.map.CoordGrid

@Execution(ExecutionMode.SAME_THREAD)
class InfernalHarpoonChargesTest {
    private val objCharges = ObjChargeManager()
    private val charges = InfernalToolCharges(objCharges)

    @Test
    fun GameTestState.`the last charge leaves an uncharged harpoon in the hand`() =
        runHarpoonTest {
            fillHarpoon()
            setCharges(1)
            player.righthand = player.inv[0]
            player.inv[0] = null

            fishTuna(cooks = true)

            assertTrue(player.righthand?.id == InvObj(EMPTY).id)
            assertEquals(0, player.inv.count(TUNA))
            assertEquals(0, player.inv.count(CHARGED))
        }

    @Test
    fun GameTestState.`an uncharged harpoon still fishes and cooks nothing`() =
        runHarpoonTest {
            player.inv[0] = InvObj(EMPTY)

            fishTuna(cooks = true)

            assertEquals(1, player.inv.count(EMPTY))
            assertEquals(1, player.inv.count(TUNA))
        }

    @Test
    fun GameTestState.`a harpoon that is switched off spends no charge`() =
        runHarpoonTest {
            fillHarpoon()
            player.setVarBit("varbit.infernal_harpoon_switched_off", 1)

            fishTuna(cooks = true)

            assertEquals(MAX_CHARGES, charges.left(player.inv[0]))
            assertEquals(1, player.inv.count(TUNA))
        }

    @Test
    fun GameTestState.`a fish that is not cooked spends no charge`() =
        runHarpoonTest {
            fillHarpoon()

            fishTuna(cooks = false)

            assertEquals(MAX_CHARGES, charges.left(player.inv[0]))
            assertEquals(1, player.inv.count(TUNA))
        }

    @Test
    fun GameTestState.`a cooked fish and its cooked extra take a charge each`() =
        runHarpoonTest {
            fillHarpoon()
            player.inv[1] = InvObj("obj.spirit_flakes", 5)

            fishTuna(cooks = true, extra = true)

            assertEquals(MAX_CHARGES - 2, charges.left(player.inv[0]))
            assertEquals(0, player.inv.count(TUNA))
            assertEquals(4, player.inv.count("obj.spirit_flakes"))
        }

    private fun GameTestState.runHarpoonTest(body: GameTestScope.() -> Unit) =
        runGameTest(Fishing::class) {
            player.clearAllInvs()
            for (stat in listOf("stat.fishing", "stat.cooking")) {
                player.setBaseLevel(stat, 99)
                player.setCurrentLevel(stat, 99)
            }
            body()
        }

    private fun GameTestScope.fillHarpoon() =
        charges.fill(player.inv, 0, InfernalToolsRow.getRow(INFERNAL_HARPOON))

    private fun GameTestScope.setCharges(left: Int) =
        objCharges.setValue(player.inv, 0, "varobj.charges_16383", left)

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

    private companion object {
        const val CHARGED = "obj.infernal_harpoon"
        const val EMPTY = "obj.infernal_harpoon_empty"
        const val TUNA = "obj.raw_tuna"
    }
}
