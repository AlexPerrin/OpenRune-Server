package org.rsmod.content.skills.cooking

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import net.rsprot.protocol.game.incoming.resumed.ResumePauseButton
import net.rsprot.protocol.util.CombinedId
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.api.net.rsprot.handlers.ResumePauseButtonHandler
import org.rsmod.api.player.events.PlayerSkillRollEvents
import org.rsmod.api.player.interact.HeldUInteractions
import org.rsmod.api.player.stat.PlayerSkillXP
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.inv.InvObj
import org.rsmod.game.stat.PlayerSkillXPTable
import org.rsmod.game.stat.PlayerStatMap
import org.rsmod.map.CoordGrid

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("PlayerSkillXP.eventBus")
class SpitRoastTest {
    @Test
    fun GameTestState.`a full inventory skewers one meat for one spit and a repeat takes nothing`() =
        MEATS.forEach { meat ->
            runGameTest(SkewerEvents::class) {
                levels(meat.cooking, firemaking = 20)
                player.clearInv()
                player.fillInv(InvObj(meat.raw, 1))
                player.inv[0] = InvObj(SPIT, 1)
                skewer(meat)
                skewer(meat)
                assertHeld(SPIT to 0, meat.raw to 26, meat.skewered to 1)
                assertEquals(27, player.inv.objs.count { it != null })
            }
        }

    @Test
    fun GameTestState.`one level short of either skill skewers nothing`() =
        MEATS.forEach { meat ->
            runGameTest(SkewerEvents::class) {
                for ((cooking, firemaking) in listOf(meat.cooking - 1 to 20, meat.cooking to 19)) {
                    levels(cooking, firemaking)
                    player.clearInv()
                    player.inv[0] = InvObj(SPIT, 1)
                    player.inv[1] = InvObj(meat.raw, 1)
                    skewer(meat)
                    assertHeld(SPIT to 1, meat.raw to 1, meat.skewered to 0)
                }
            }
        }

    @Test
    fun GameTestState.`roasting stops when meat and spits fill the inventory`() =
        MEATS.forEach { meat ->
            runGameTest(CookingEvents::class) {
                val xp = roast(meat, skewered = 26, filler = 0, burn = false)
                assertHeld(meat.skewered to 24, meat.roasted to 2, meat.burnt to 0, SPIT to 2)
                assertEquals(PlayerStatMap.toFineXP(2 * meat.xp).toInt(), xp)
            }
        }

    @Test
    fun GameTestState.`a burnt meat gives the spit back and no experience`() =
        MEATS.forEach { meat ->
            runGameTest(CookingEvents::class) {
                val xp = roast(meat, skewered = 2, filler = 0, burn = true)
                assertHeld(meat.skewered to 0, meat.roasted to 0, meat.burnt to 2, SPIT to 2)
                assertEquals(0, xp)
            }
        }

    @Test
    fun GameTestState.`a full inventory roasts nothing`() =
        MEATS.forEach { meat ->
            runGameTest(CookingEvents::class) {
                val xp = roast(meat, skewered = 2, filler = 26, burn = false)
                assertHeld(meat.skewered to 2, meat.roasted to 0, meat.burnt to 0, SPIT to 0)
                assertEquals(0, xp)
            }
        }

    private fun GameTestScope.roast(meat: SpitMeat, skewered: Int, filler: Int, burn: Boolean): Int {
        val previousBus = PlayerSkillXP.eventBus
        PlayerSkillXP.eventBus = eventBus
        eventBus.subscribeUnbound(PlayerSkillRollEvents.Modify::class.java) { success = !burn }
        try {
            levels(meat.cooking, firemaking = 20)
            player.xpRate = 1.0
            val before = PlayerSkillXPTable.getFineXPFromLevel(meat.cooking)
            player.statMap.setFineXP(COOKING, before)
            player.clearInv()
            repeat(skewered) { player.inv[it] = InvObj(meat.skewered, 1) }
            repeat(filler) { player.inv[skewered + it] = InvObj("obj.bones", 1) }
            val fire = placeMapLoc(CoordGrid(0, 50, 50, 34, 31), "loc.fire_cook")
            player.teleport(fire.coords.translateX(-1))
            player.opLoc1(fire)
            advanceUntil({ player.isAccessProtected })
            assertModalOpen("interface.skillmulti")
            val packed = "component.skillmulti:a".asRSCM(RSCMType.COMPONENT)
            ResumePauseButtonHandler().handle(
                player,
                ResumePauseButton(CombinedId(packed ushr 16, packed and 0xffff), skewered),
            )
            advance(ticks = 25)
            return player.statMap.getFineXP(COOKING) - before
        } finally {
            PlayerSkillXP.eventBus = previousBus
        }
    }

    private fun GameTestScope.skewer(meat: SpitMeat) {
        val spit = checkNotNull(ServerCacheManager.getItem(SPIT))
        val raw = checkNotNull(ServerCacheManager.getItem(meat.raw))
        player.withProtectedAccess {
            HeldUInteractions(eventBus).interact(this, inv, spit, 0, raw, 1)
        }
    }

    private fun GameTestScope.levels(cooking: Int, firemaking: Int) {
        player.setBaseLevel(COOKING, cooking)
        player.setCurrentLevel(COOKING, cooking)
        player.setBaseLevel("stat.firemaking", firemaking)
        player.setCurrentLevel("stat.firemaking", firemaking)
    }

    private fun GameTestScope.assertHeld(vararg expected: Pair<String, Int>) {
        for ((obj, count) in expected) assertEquals(obj to count, obj to player.inv.count(obj))
    }

    private data class SpitMeat(
        val raw: String,
        val skewered: String,
        val roasted: String,
        val burnt: String,
        val cooking: Int,
        val xp: Double,
    )

    private companion object {
        const val COOKING = "stat.cooking"
        const val SPIT = "obj.spit_iron"

        val MEATS =
            listOf(
                SpitMeat(
                    raw = "obj.spit_raw_beast_meat",
                    skewered = "obj.spit_skewered_beast_meat",
                    roasted = "obj.spit_roasted_beast_meat",
                    burnt = "obj.spit_burned_beast_meat",
                    cooking = 21,
                    xp = 82.5,
                ),
                SpitMeat(
                    raw = "obj.raw_rabbit",
                    skewered = "obj.spit_skewered_rabbit_meat",
                    roasted = "obj.spit_roasted_rabbit_meat",
                    burnt = "obj.spit_burned_rabbit_meat",
                    cooking = 16,
                    xp = 72.5,
                ),
                SpitMeat(
                    raw = "obj.raw_chompy",
                    skewered = "obj.spit_skewered_chompy",
                    roasted = "obj.cooked_chompy",
                    burnt = "obj.ruined_chompy",
                    cooking = 30,
                    xp = 100.0,
                ),
            )
    }
}
