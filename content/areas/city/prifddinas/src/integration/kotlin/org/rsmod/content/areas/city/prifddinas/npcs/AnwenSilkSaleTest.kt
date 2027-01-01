package org.rsmod.content.areas.city.prifddinas.npcs

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import net.rsprot.protocol.game.incoming.resumed.ResumePauseButton
import net.rsprot.protocol.util.CombinedId
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.net.rsprot.handlers.ResumePauseButtonHandler
import org.rsmod.api.player.events.interact.NpcEvents
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.entity.Npc
import org.rsmod.game.inv.InvObj

@Execution(ExecutionMode.SAME_THREAD)
class AnwenSilkSaleTest {
    @Test
    fun GameTestState.`a full pack of silk is paid for whole and its notes are kept`() =
        runGameTest(Anwen::class) {
            hold(silk = 27, notes = 5)
            agreeOnTwenty()
            resume("component.chat_left:continue")
            assertHeld(silk = 0, notes = 5, coins = 540)
        }

    @Test
    fun GameTestState.`continuing the last line twice pays once`() =
        runGameTest(Anwen::class) {
            hold(silk = 3)
            agreeOnTwenty()
            resume("component.chat_left:continue")
            resume("component.chat_left:continue")
            assertHeld(silk = 0, coins = 60)
        }

    @Test
    fun GameTestState.`silk gone before the sale is not paid for`() =
        runGameTest(Anwen::class) {
            hold(silk = 3)
            agreeOnTwenty()
            player.inv[0] = null
            resume("component.chat_left:continue")
            assertHeld(silk = 0, coins = 40)
        }

    @Test
    fun GameTestState.`all silk gone before the sale pays nothing`() =
        runGameTest(Anwen::class) {
            hold(silk = 1)
            agreeOnTwenty()
            player.inv[0] = null
            resume("component.chat_left:continue")
            assertHeld(silk = 0, coins = 0)
        }

    @Test
    fun GameTestState.`coins that just fit are paid`() =
        runGameTest(Anwen::class) {
            hold(silk = 2, coins = Int.MAX_VALUE - 40)
            agreeOnTwenty()
            resume("component.chat_left:continue")
            assertHeld(silk = 0, coins = Int.MAX_VALUE)
        }

    @Test
    fun GameTestState.`coins that would overflow keep the silk`() =
        runGameTest(Anwen::class) {
            hold(silk = 2, coins = Int.MAX_VALUE - 39)
            agreeOnTwenty()
            resume("component.chat_left:continue")
            assertHeld(silk = 2, coins = Int.MAX_VALUE - 39)
        }

    private fun GameTestScope.hold(silk: Int, notes: Int = 0, coins: Int = 0) {
        player.clearInv()
        for (slot in 0 until silk) {
            player.inv[slot] = InvObj("obj.silk", 1)
        }
        if (notes > 0) player.inv[silk] = InvObj("obj.cert_silk", notes)
        if (coins > 0) player.inv[silk] = InvObj("obj.coins", coins)
    }

    private fun GameTestScope.agreeOnTwenty() {
        val npc = Npc("npc.prif_silk", player.coords.translateZ(1))
        player.withProtectedAccess { check(eventBus.publish(this, NpcEvents.Op1(npc))) }
        resume("component.chat_right:continue")
        resume("component.chat_left:continue")
        resume("component.chatmenu:options", 1)
        resume("component.chat_right:continue")
    }

    private fun GameTestScope.resume(component: String, sub: Int = -1) {
        val packed = component.asRSCM(RSCMType.COMPONENT)
        ResumePauseButtonHandler()
            .handle(
                player,
                ResumePauseButton(CombinedId(packed ushr 16, packed and 0xffff), sub),
            )
    }

    private fun GameTestScope.assertHeld(silk: Int, coins: Int, notes: Int = 0) {
        assertEquals(silk, player.inv.count("obj.silk"))
        assertEquals(notes, player.inv.count("obj.cert_silk"))
        assertEquals(coins, player.inv.count("obj.coins"))
    }
}
