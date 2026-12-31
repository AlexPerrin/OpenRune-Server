package org.rsmod.content.skills.infernal

import dev.openrune.ServerCacheManager
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.obj.charges.ObjChargeManager
import org.rsmod.api.player.events.skilling.SkillingProduct
import org.rsmod.api.player.events.skilling.SkillingProductSource
import org.rsmod.api.player.righthand
import org.rsmod.api.player.skilling.SkillingAwardResult
import org.rsmod.api.player.skilling.awardSkillingProduct
import org.rsmod.api.player.torso
import org.rsmod.api.table.InfernalToolsRow
import org.rsmod.api.table.mining.MiningRocksRow
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.skills.infernal.InfernalToolCharges.Companion.INFERNAL_AXE
import org.rsmod.content.skills.infernal.InfernalToolCharges.Companion.INFERNAL_PICKAXE
import org.rsmod.content.skills.infernal.InfernalToolCharges.Companion.MAX_CHARGES
import org.rsmod.content.skills.mining.scripts.MiningEnhancerScript
import org.rsmod.content.skills.mining.scripts.MiningProductPrepareScript
import org.rsmod.content.skills.woodcutting.scripts.WoodcuttingProductPrepareScript
import org.rsmod.game.inv.InvObj
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.game.stat.PlayerStatMap
import org.rsmod.map.CoordGrid

@Execution(ExecutionMode.SAME_THREAD)
class InfernalProductsTest {
    private val objCharges = ObjChargeManager()
    private val charges = InfernalToolCharges(objCharges)

    @Test
    fun GameTestState.`burnt logs leave no log and take a charge, with a full inventory too`() =
        runProductTest(INFERNAL_AXE) {
            for (slot in 1..27) player.inv[slot] = InvObj(JUNK)

            val result = cut(OAK, roll = 0)

            assertEquals(SkillingAwardResult.Success, result)
            assertEquals(0, player.inv.count(OAK))
            assertEquals(27, player.inv.count(JUNK))
            assertEquals(MAX_CHARGES - 1, charges.left(player.inv[0]))
            assertXp("stat.firemaking", 30.0)
            assertXp("stat.woodcutting", 37.5)
        }

    @Test
    fun GameTestState.`logs that do not burn are kept and take no charge`() =
        runProductTest(INFERNAL_AXE) {
            cut(OAK, roll = 1)

            assertEquals(1, player.inv.count(OAK))
            assertEquals(MAX_CHARGES, charges.left(player.inv[0]))
            assertXp("stat.firemaking", 0.0)
        }

    @Test
    fun GameTestState.`an axe that is switched off keeps every log`() =
        runProductTest(INFERNAL_AXE) {
            player.setVarBit("varbit.infernal_axe_switched_off", 1)

            cut(OAK, roll = 0)

            assertEquals(1, player.inv.count(OAK))
            assertEquals(MAX_CHARGES, charges.left(player.inv[0]))
        }

    @Test
    fun GameTestState.`bark is never burnt`() =
        runProductTest(INFERNAL_AXE) {
            cut(BARK, roll = 0)

            assertEquals(1, player.inv.count(BARK))
            assertEquals(MAX_CHARGES, charges.left(player.inv[0]))
        }

    @Test
    fun GameTestState.`the last charge leaves an uncharged axe in the hand that burns nothing`() =
        runProductTest(INFERNAL_AXE) {
            objCharges.setValue(player.inv, 0, "varobj.charges_16383", 1)
            player.righthand = player.inv[0]
            player.inv[0] = null

            cut(OAK, roll = 0)
            cut(OAK, roll = 0)

            assertTrue(player.righthand?.id == InvObj("obj.infernal_axe_empty").id)
            assertEquals(1, player.inv.count(OAK))
        }

    @Test
    fun GameTestState.`smelted ore leaves neither ore nor bar and takes a charge`() =
        runProductTest(INFERNAL_PICKAXE) {
            mineCopper(0)

            assertEquals(0, player.inv.count(COPPER))
            assertEquals(0, player.inv.count("obj.bronze_bar"))
            assertEquals(MAX_CHARGES - 1, charges.left(player.inv[0]))
            assertXp("stat.smithing", 3.6)
            assertXp("stat.mining", 17.5)
        }

    @Test
    fun GameTestState.`an extra ore is smelted for a charge of its own`() =
        runProductTest(INFERNAL_PICKAXE) {
            player.torso = InvObj("obj.varrock_armour_easy")

            mineCopper(1, 0, 0)

            assertEquals(1, player.inv.count(COPPER))
            assertEquals(MAX_CHARGES - 1, charges.left(player.inv[0]))
            assertXp("stat.smithing", 3.6)
        }

    @Test
    fun GameTestState.`the last charge smelts the ore and leaves the extra one`() =
        runProductTest(INFERNAL_PICKAXE) {
            player.torso = InvObj("obj.varrock_armour_easy")
            objCharges.setValue(player.inv, 0, "varobj.charges_16383", 1)

            mineCopper(0, 0, 0)

            assertEquals(1, player.inv.count(COPPER))
            assertEquals(1, player.inv.count("obj.infernal_pickaxe_empty"))
            assertEquals(0, player.inv.count("obj.infernal_pickaxe"))
        }

    private fun GameTestState.runProductTest(tool: String, body: GameTestScope.() -> Unit) =
        runGameTest(
            WoodcuttingProductPrepareScript::class,
            MiningProductPrepareScript::class,
            MiningEnhancerScript::class,
        ) {
            player.clearAllInvs()
            player.xpRate = 1.0
            charges.fill(player.inv, 0, InfernalToolsRow.getRow(tool))
            for (stat in STATS) player.statMap.setFineXP(stat, 0)
            body()
        }

    private fun GameTestScope.cut(logs: String, roll: Int): SkillingAwardResult {
        random.next = roll
        val type = checkNotNull(ServerCacheManager.getItem(InvObj(logs).id))
        val source = SkillingProductSource.Woodcutting(place("loc.oaktree"), type)
        return award("stat.woodcutting", logs, xp = 37.5, source)
    }

    private fun GameTestScope.mineCopper(first: Int, vararg rest: Int) {
        random.next = first
        for (roll in rest) random.then = roll
        val row = MiningRocksRow.getRow("dbrow.mining_copperrock")
        val source = SkillingProductSource.Mining(place("loc.copperrock1"), row)
        award("stat.mining", COPPER, xp = 17.5, source)
    }

    private fun GameTestScope.award(
        skill: String,
        item: String,
        xp: Double,
        source: SkillingProductSource,
    ): SkillingAwardResult =
        player.awardSkillingProduct(
            eventBus,
            SkillingProduct(player, skill, item, experience = xp, source = source),
        )

    private fun GameTestScope.place(loc: String): BoundLocInfo =
        placeMapLoc(CoordGrid(0, 50, 50, 5, 5), loc)

    private fun GameTestScope.assertXp(stat: String, xp: Double) =
        assertEquals(PlayerStatMap.toFineXP(xp).toInt(), player.statMap.getFineXP(stat))

    private companion object {
        const val OAK = "obj.oak_logs"
        const val BARK = "obj.wint_bruma_root"
        const val COPPER = "obj.copper_ore"
        const val JUNK = "obj.bucket_empty"
        val STATS = listOf("stat.woodcutting", "stat.firemaking", "stat.mining", "stat.smithing")
    }
}
