package org.rsmod.content.skills.infernal

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.obj.charges.ObjChargeManager
import org.rsmod.api.player.input.ResumePauseButtonInput
import org.rsmod.api.player.interact.HeldUInteractions
import org.rsmod.api.table.InfernalToolsRow
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.skills.infernal.InfernalToolCharges.Companion.MAX_CHARGES
import org.rsmod.game.inv.InvObj
import org.rsmod.game.ui.UserInterface

@Execution(ExecutionMode.SAME_THREAD)
class InfernalToolsTest {
    private val objCharges = ObjChargeManager()
    private val charges = InfernalToolCharges(objCharges)

    @Test
    fun GameTestState.`a dragon tool and a stone make one full tool in a full inventory`() =
        forEachTool { tool ->
            hold(tool.dragonGameval, STONE)
            for (slot in 2..27) player.inv[slot] = InvObj(JUNK)

            useOnFirst(slot = 1)
            converse(PROCEED)

            assertHeld(tool, charged = 1, stones = 0, dragons = 0)
            assertEquals(MAX_CHARGES, charges.left(player.inv[0]))
            assertEquals(26, player.inv.count(JUNK))
        }

    @Test
    fun GameTestState.`a refused infusion keeps the stone and the tool`() = forEachTool { tool ->
        hold(tool.dragonGameval, STONE)

        useOnFirst(slot = 1)
        converse(CANCEL)

        assertHeld(tool, charged = 0, stones = 1, dragons = 1)
    }

    @Test
    fun GameTestState.`a level too low makes nothing`() = forEachTool { tool ->
        hold(tool.dragonGameval, STONE)
        player.setBaseLevel(tool.processStat, tool.processLevel - 1)

        useOnFirst(slot = 1)
        converse(PROCEED)

        assertHeld(tool, charged = 0, stones = 1, dragons = 1)
    }

    @Test
    fun GameTestState.`a stone that leaves during the question makes and fills nothing`() =
        forEachTool { tool ->
            for (target in listOf(tool.dragonGameval, tool.emptyGameval)) {
                hold(target, STONE)

                useOnFirst(slot = 1)
                player.inv[1] = null
                converse(PROCEED)

                assertEquals(1, player.inv.count(target))
                assertEquals(0, player.inv.count(tool.chargedGameval))
            }
        }

    @Test
    fun GameTestState.`a tool that leaves during the question costs no stone`() =
        forEachTool { tool ->
            for (target in listOf(tool.dragonGameval, tool.emptyGameval)) {
                hold(target, STONE)

                useOnFirst(slot = 1)
                player.inv[0] = InvObj(JUNK)
                converse(PROCEED)

                assertHeld(tool, charged = 0, stones = 1, dragons = 0)
                assertEquals(1, player.inv.count(JUNK))
            }
        }

    @Test
    fun GameTestState.`a stone fills a part used tool once`() = forEachTool { tool ->
        hold(tool.chargedGameval, STONE, STONE)
        objCharges.setValue(player.inv, 0, CHARGES, 1_234)

        useOnFirst(slot = 1)
        converse(PROCEED)
        useOnFirst(slot = 2)
        converse(PROCEED)

        assertHeld(tool, charged = 1, stones = 1, dragons = 0)
        assertEquals(MAX_CHARGES, charges.left(player.inv[0]))
    }

    @Test
    fun GameTestState.`a dragon tool fills an uncharged tool and is spent`() = forEachTool { tool ->
        hold(tool.emptyGameval, tool.dragonGameval)

        useOnFirst(slot = 1)
        converse(PROCEED)

        assertHeld(tool, charged = 1, stones = 0, dragons = 0)
        assertEquals(0, player.inv.count(tool.emptyGameval))
        assertEquals(MAX_CHARGES, charges.left(player.inv[0]))
    }

    private fun GameTestState.forEachTool(body: GameTestScope.(InfernalToolsRow) -> Unit) =
        runGameTest(InfernalToolsScript::class) {
            for (tool in InfernalToolsRow.all()) {
                for (stat in listOf(tool.gatherStat, tool.processStat)) {
                    player.setBaseLevel(stat, 99)
                    player.setCurrentLevel(stat, 99)
                }
                body(tool)
            }
        }

    private fun GameTestScope.hold(vararg objs: String) {
        player.clearAllInvs()
        objs.forEachIndexed { slot, obj -> player.inv[slot] = InvObj(obj) }
    }

    private fun GameTestScope.useOnFirst(slot: Int) {
        val target = checkNotNull(ServerCacheManager.getItem(checkNotNull(player.inv[0]).id))
        val used = checkNotNull(ServerCacheManager.getItem(checkNotNull(player.inv[slot]).id))
        player.withProtectedAccess {
            HeldUInteractions(eventBus).interact(this, inv, used, slot, target, 0)
        }
    }

    private fun GameTestScope.converse(choice: Int) {
        repeat(DIALOGUE_LIMIT) {
            advance()
            val (chat, button) =
                DIALOGUES.firstOrNull { (chat, _) -> player.ui.containsModal(chat) } ?: return
            val sub = if (chat == "interface.chatmenu") choice else -1
            val modal = player.ui.modals.getComponent(UserInterface(chat.asRSCM(RSCMType.INTERFACE)))
            player.ui.queueClose(checkNotNull(modal))
            player.resumeActiveCoroutine(ResumePauseButtonInput(button, sub))
        }
        error("The dialogue did not end.")
    }

    private fun GameTestScope.assertHeld(
        tool: InfernalToolsRow,
        charged: Int,
        stones: Int,
        dragons: Int,
    ) {
        assertEquals(charged, player.inv.count(tool.chargedGameval))
        assertEquals(stones, player.inv.count(STONE))
        assertEquals(dragons, player.inv.count(tool.dragonGameval))
    }

    private companion object {
        const val STONE = "obj.smouldering_stone"
        const val JUNK = "obj.bucket_empty"
        const val CHARGES = "varobj.charges_16383"
        const val PROCEED = 1
        const val CANCEL = 2
        const val DIALOGUE_LIMIT = 10
        val DIALOGUES =
            listOf(
                "interface.chatmenu" to "component.chatmenu:options",
                "interface.objectbox" to "component.objectbox:universe",
                "interface.objectbox_double" to "component.objectbox_double:pausebutton",
            )
    }
}
