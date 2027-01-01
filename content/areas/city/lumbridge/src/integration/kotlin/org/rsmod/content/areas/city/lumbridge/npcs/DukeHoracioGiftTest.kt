package org.rsmod.content.areas.city.lumbridge.npcs

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import net.rsprot.protocol.game.incoming.resumed.ResumePauseButton
import net.rsprot.protocol.util.CombinedId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.net.rsprot.handlers.ResumePauseButtonHandler
import org.rsmod.api.player.events.interact.NpcEvents
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.quest.area.lumbridge.RuneMysteriesQuest.Companion.AIR_TALISMAN
import org.rsmod.content.quest.area.lumbridge.RuneMysteriesQuest.Companion.STAGE_TALISMAN
import org.rsmod.content.quest.manager.Quest
import org.rsmod.game.entity.Npc
import org.rsmod.game.inv.InvObj

@Execution(ExecutionMode.SAME_THREAD)
class DukeHoracioGiftTest {
    @Test
    fun GameTestState.`leaving before the talisman is handed over still ends with exactly one`() =
        runGameTest(DukeHoracio::class) {
            player.clearInv()
            acceptQuest()
            assertEquals(STAGE_TALISMAN, stage())
            assertEquals(0, player.inv.count(AIR_TALISMAN))

            player.clearPendingAction()
            repeat(2) {
                pickFromGreeting(1)
                readOn()
                player.clearPendingAction()
                assertEquals(1, player.inv.count(AIR_TALISMAN))
                assertEquals(STAGE_TALISMAN, stage())
            }
        }

    @Test
    fun GameTestState.`a full pack neither starts the quest nor loses an item`() =
        runGameTest(DukeHoracio::class) {
            player.fillInv(InvObj(FILLER, 1))
            acceptQuest()
            readOn()
            player.clearPendingAction()
            assertEquals(0, stage())
            assertEquals(player.inv.size, player.inv.count(FILLER))

            player.inv[0] = null
            acceptQuest()
            readOn()
            assertEquals(STAGE_TALISMAN, stage())
            assertEquals(1, player.inv.count(AIR_TALISMAN))
            assertEquals(player.inv.size - 1, player.inv.count(FILLER))
        }

    @Test
    fun GameTestState.`a shield is given once per request and never to a full pack`() =
        runGameTest(DukeHoracio::class) {
            for (progress in listOf(IN_PROGRESS, COMPLETE)) {
                VarPlayerIntMapSetter.set(player, "varbit.dragon_slayer_progress", progress)
                player.fillInv(InvObj(FILLER, 1))
                requestShield(progress)
                player.clearPendingAction()
                assertEquals(0, player.inv.count(SHIELD))
                assertEquals(player.inv.size, player.inv.count(FILLER))

                player.inv[0] = null
                requestShield(progress)
                player.clearPendingAction()
                assertEquals(1, player.inv.count(SHIELD))
                assertEquals(player.inv.size - 1, player.inv.count(FILLER))
            }
        }

    private fun GameTestScope.acceptQuest() {
        pickFromGreeting(1)
        readOn()
        resume(1)
        resume()
    }

    private fun GameTestScope.requestShield(progress: Int) {
        pickFromGreeting(1)
        readOn()
        if (progress == IN_PROGRESS) {
            for (option in listOf(1, 1, 2)) {
                resume(option)
                readOn()
            }
        }
    }

    private fun GameTestScope.pickFromGreeting(option: Int) {
        val npc = Npc("npc.duke_of_lumbridge", player.coords.translateZ(1))
        player.withProtectedAccess { check(eventBus.publish(this, NpcEvents.Op1(npc))) }
        readOn()
        resume(option)
    }

    private fun GameTestScope.readOn() {
        while (player.isModalButtonProtected && page() != MENU) {
            resume()
        }
    }

    private fun GameTestScope.page(): String? =
        PAGES.keys.firstOrNull { player.ui.containsModal(it) }

    private fun GameTestScope.resume(option: Int = -1) {
        val page = checkNotNull(page())
        val packed = PAGES.getValue(page).asRSCM(RSCMType.COMPONENT)
        val sub = if (page == "interface.objectbox") 0 else option
        ResumePauseButtonHandler()
            .handle(player, ResumePauseButton(CombinedId(packed ushr 16, packed and 0xffff), sub))
    }

    private fun GameTestScope.stage(): Int =
        checkNotNull(Quest.get("quest_runemysteries")).getQuestStage(player)

    private companion object {
        const val FILLER = "obj.kebab"
        const val SHIELD = "obj.antidragonbreathshield"
        const val MENU = "interface.chatmenu"
        const val IN_PROGRESS = 2
        const val COMPLETE = 10
        val PAGES =
            mapOf(
                "interface.chat_left" to "component.chat_left:continue",
                "interface.chat_right" to "component.chat_right:continue",
                "interface.objectbox" to "component.objectbox:universe",
                MENU to "component.chatmenu:options",
            )
    }
}
