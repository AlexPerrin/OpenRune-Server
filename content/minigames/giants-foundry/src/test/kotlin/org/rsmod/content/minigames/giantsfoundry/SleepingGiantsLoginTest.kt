package org.rsmod.content.minigames.giantsfoundry

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCMType
import io.mockk.mockk
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.server.config.QuestRequirementsYaml
import org.rsmod.api.table.SleepingGiantsRepairsRow
import org.rsmod.content.quest.manager.QuestRequirementMode
import org.rsmod.content.quest.manager.QuestRequirementPolicy
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.events.EventBus
import org.rsmod.game.cheat.CheatCommandMap
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.player.SessionStateEvent
import org.rsmod.game.inv.Inventory
import org.rsmod.game.queue.EngineQueueCache
import org.rsmod.plugin.scripts.ScriptContext

@ResourceLock("ServerCacheManager")
@ResourceLock("QuestRequirements")
class SleepingGiantsLoginTest {
    private val previousPolicy = QuestRequirements.activePolicy()

    @AfterEach
    fun restorePolicy() = QuestRequirements.install(previousPolicy)

    @Test
    fun `assumed completion is shown and the saved stage is kept`() {
        val policies = listOf(
            QuestRequirementPolicy(),
            QuestRequirementPolicy(QuestRequirementMode.parse(QuestRequirementsYaml().mode)),
            QuestRequirementPolicy(
                QuestRequirementMode.VirtualCompletions,
                virtualCompletions = setOf(SleepingGiants.QUEST),
            ),
        )
        for (policy in policies) {
            for (stage in listOf(0, SleepingGiants.MAKING_SWORD)) {
                QuestRequirements.install(policy)
                val player = Player().apply { sleepingGiants = stage }
                repeat(2) { login(player) }
                val varbit = checkNotNull(ServerCacheManager.getVarbit(SLEEPING_GIANTS_VARBIT))
                assertEquals(SleepingGiants.COMPLETE, player.shownVars[varbit])
                assertEquals(stage, player.sleepingGiants)
                assertEquals(0, player.sleepingGiantsTutorial)
                assertFalse(player.makingQuestSword())
            }
        }
    }

    @Test
    fun `respect progress login preserves partial repairs and tutorial progress`() {
        QuestRequirements.install(QuestRequirementPolicy(QuestRequirementMode.RespectProgress))
        for (stage in listOf(0, SleepingGiants.REPAIRING, SleepingGiants.MAKING_SWORD)) {
            val player = Player().apply {
                sleepingGiants = stage
                sleepingGiantsTutorial = SleepingGiants.TUTORIAL_PREFORM_TAKEN
            }
            val repairs = SleepingGiantsRepairsRow.all().toList()
            repairs.forEachIndexed { index, row -> player.setFoundryVar(row.varbit(), index) }
            login(player)
            assertEquals(stage, player.sleepingGiants)
            assertEquals(SleepingGiants.TUTORIAL_PREFORM_TAKEN, player.sleepingGiantsTutorial)
            repairs.forEachIndexed { index, row ->
                assertEquals(index, player.foundryVar(row.varbit()))
            }
        }
    }

    @Test
    fun `completion saved without any completed quest is forgotten`() {
        for (mode in listOf(QuestRequirementMode.AssumeCompleted, QuestRequirementMode.RespectProgress)) {
            QuestRequirements.install(QuestRequirementPolicy(mode))
            val player = Player().apply {
                sleepingGiants = SleepingGiants.COMPLETE
                sleepingGiantsTutorial = SleepingGiants.TUTORIAL_COMPLETE
            }
            SleepingGiantsRepairsRow.all().forEach {
                player.setFoundryVar(it.varbit(), SleepingGiants.REPAIR_DONE)
            }
            login(player)
            assertEquals(0, player.sleepingGiants)
            assertEquals(0, player.sleepingGiantsTutorial)
            SleepingGiantsRepairsRow.all().forEach {
                assertEquals(SleepingGiants.REPAIR_BROKEN, player.foundryVar(it.varbit()))
            }
        }
    }

    @Test
    fun `respect progress fresh account retains broken tools and unstarted tutorial`() {
        QuestRequirements.install(QuestRequirementPolicy(QuestRequirementMode.RespectProgress))
        val player = Player()
        login(player)
        assertEquals(0, player.sleepingGiants)
        assertEquals(0, player.sleepingGiantsTutorial)
        SleepingGiantsRepairsRow.all().forEach {
            assertEquals(SleepingGiants.REPAIR_BROKEN, player.foundryVar(it.varbit()))
        }
    }

    @Test
    fun `earned completion restores dependent progress on repeated login`() {
        QuestRequirements.install(QuestRequirementPolicy(QuestRequirementMode.RespectProgress))
        val player = Player().apply {
            sleepingGiants = SleepingGiants.COMPLETE
            VarPlayerIntMapSetter.set(this, "varbit.quests_completed_count", 1)
        }
        repeat(2) {
            login(player)
            assertEquals(SleepingGiants.COMPLETE, player.sleepingGiants)
            assertEquals(SleepingGiants.TUTORIAL_COMPLETE, player.sleepingGiantsTutorial)
            SleepingGiantsRepairsRow.all().forEach {
                assertEquals(SleepingGiants.REPAIR_DONE, player.foundryVar(it.varbit()))
            }
        }
    }

    private fun login(player: Player) {
        player.worn = Inventory("inv.worn", 14)
        val events = EventBus()
        with(SleepingGiantsQuest(mockk())) {
            ScriptContext(events, CheatCommandMap(), EngineQueueCache()).startup()
        }
        with(FoundryAccessScript(mockk(), events)) {
            ScriptContext(events, CheatCommandMap(), EngineQueueCache()).startup()
        }
        events.publish(SessionStateEvent.Login(player))
    }

    companion object {
        @JvmStatic @BeforeAll fun cache() { ServerCacheManager.init(241).close() }
    }
    private fun SleepingGiantsRepairsRow.varbit(): String =
        RSCM.getReverseMapping(RSCMType.VARBIT, stateVarbit)
}
