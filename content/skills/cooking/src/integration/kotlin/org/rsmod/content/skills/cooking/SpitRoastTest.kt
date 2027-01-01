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
        runGameTest(SkewerEvents::class) {
            levels(cooking = 21, firemaking = 20)
            player.clearInv()
            player.fillInv(InvObj(RAW, 1))
            player.inv[0] = InvObj(SPIT, 1)
            skewer()
            skewer()
            assertHeld(SPIT to 0, RAW to 26, SKEWERED to 1)
            assertEquals(27, player.inv.objs.count { it != null })
        }

    @Test
    fun GameTestState.`one level short of either skill skewers nothing`() =
        runGameTest(SkewerEvents::class) {
            for ((cooking, firemaking) in listOf(20 to 20, 21 to 19)) {
                levels(cooking, firemaking)
                player.clearInv()
                player.inv[0] = InvObj(SPIT, 1)
                player.inv[1] = InvObj(RAW, 1)
                skewer()
                assertHeld(SPIT to 1, RAW to 1, SKEWERED to 0)
            }
        }

    @Test
    fun GameTestState.`roasting stops when meat and spits fill the inventory`() =
        runGameTest(CookingEvents::class) {
            val xp = roast(skewered = 26, filler = 0, burn = false)
            assertHeld(SKEWERED to 24, ROASTED to 2, BURNT to 0, SPIT to 2)
            assertEquals(PlayerStatMap.toFineXP(165.0).toInt(), xp)
        }

    @Test
    fun GameTestState.`a burnt meat gives the spit back and no experience`() =
        runGameTest(CookingEvents::class) {
            val xp = roast(skewered = 2, filler = 0, burn = true)
            assertHeld(SKEWERED to 0, ROASTED to 0, BURNT to 2, SPIT to 2)
            assertEquals(0, xp)
        }

    @Test
    fun GameTestState.`a full inventory roasts nothing`() =
        runGameTest(CookingEvents::class) {
            val xp = roast(skewered = 2, filler = 26, burn = false)
            assertHeld(SKEWERED to 2, ROASTED to 0, BURNT to 0, SPIT to 0)
            assertEquals(0, xp)
        }

    private fun GameTestScope.roast(skewered: Int, filler: Int, burn: Boolean): Int {
        val previousBus = PlayerSkillXP.eventBus
        PlayerSkillXP.eventBus = eventBus
        eventBus.subscribeUnbound(PlayerSkillRollEvents.Modify::class.java) { success = !burn }
        try {
            levels(cooking = 21, firemaking = 20)
            player.xpRate = 1.0
            val before = PlayerSkillXPTable.getFineXPFromLevel(21)
            player.statMap.setFineXP(COOKING, before)
            player.clearInv()
            repeat(skewered) { player.inv[it] = InvObj(SKEWERED, 1) }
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

    private fun GameTestScope.skewer() {
        val spit = checkNotNull(ServerCacheManager.getItem(SPIT))
        val raw = checkNotNull(ServerCacheManager.getItem(RAW))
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

    private companion object {
        const val COOKING = "stat.cooking"
        const val SPIT = "obj.spit_iron"
        const val RAW = "obj.spit_raw_beast_meat"
        const val SKEWERED = "obj.spit_skewered_beast_meat"
        const val ROASTED = "obj.spit_roasted_beast_meat"
        const val BURNT = "obj.spit_burned_beast_meat"
    }
}
