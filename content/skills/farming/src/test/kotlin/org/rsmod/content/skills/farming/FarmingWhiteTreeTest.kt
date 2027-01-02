package org.rsmod.content.skills.farming

import dev.openrune.ServerCacheManager
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.server.config.GameplayConfig
import org.rsmod.api.server.config.QuestRequirementsYaml
import org.rsmod.api.server.config.ServerConfig
import org.rsmod.api.stats.xpmod.XpModifiers
import org.rsmod.api.table.QuestRow
import org.rsmod.content.quest.manager.QuestRequirementResolver
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
@ResourceLock("QuestRequirements")
class FarmingWhiteTreeTest {
    private val previousPolicy = QuestRequirements.activePolicy()

    @AfterEach
    fun restorePolicy() = QuestRequirements.install(previousPolicy)

    @Test
    fun `full inventory spends no fruit or XP and repeated picks cannot exceed the tree`() {
        val tree = tree()
        val player = player()
        complete(player)
        tree.refresh(player, NOW)
        for (slot in 0 until 28) player.inv[slot] = InvObj("obj.spade")
        assertFalse(tree.pick(player, NOW))
        assertEquals(12, player.shownVars[FarmingWhiteTree.TREE])
        assertEquals(0, player.statMap.getFineXP(STAT_FARMING))
        assertEquals(0, player.inv.count(FarmingWhiteTree.FRUIT))
        player.inv[0] = null
        assertTrue(tree.pick(player, NOW))
        assertEquals(11, player.shownVars[FarmingWhiteTree.TREE])
        assertEquals(1, player.inv.count(FarmingWhiteTree.FRUIT))
        assertEquals(120, player.statMap.getFineXP(STAT_FARMING))
        for (slot in 1..3) player.inv[slot] = null
        repeat(3) { assertTrue(tree.pick(player, NOW)) }
        assertFalse(tree.pick(player, NOW))
        assertEquals(8, player.shownVars[FarmingWhiteTree.TREE])
        assertEquals(4, player.inv.count(FarmingWhiteTree.FRUIT))
        assertEquals(480, player.statMap.getFineXP(STAT_FARMING))
    }

    @Test
    fun `depleted tree regrows at boundaries without refilling on reconnect`() {
        val tree = tree()
        val player = player()
        complete(player)
        repeat(4) { assertTrue(tree.pick(player, NOW)) }
        val restored = relog(player)
        for ((later, art) in listOf(0 to 8, 299_999 to 8, 300_000 to 9, 300_000 to 9, 900_000 to 11)) {
            tree.refresh(restored, NOW + later)
            assertEquals(art, restored.shownVars[FarmingWhiteTree.TREE])
        }
        tree.refresh(restored, NOW + 86_400_000)
        assertEquals(12, restored.shownVars[FarmingWhiteTree.TREE])
        assertEquals(0, restored.statMap.getFineXP(STAT_FARMING))
        repeat(4) { assertTrue(tree.pick(restored, NOW + 86_400_000)) }
        assertFalse(tree.pick(restored, NOW + 86_400_000))
        assertEquals(8, restored.inv.count(FarmingWhiteTree.FRUIT))
    }

    @Test
    fun `absent real progress fails closed while sourced completion unlocks fruit`() {
        val tree = tree()
        val player = player()
        tree.refresh(player, NOW)
        assertFalse(tree.pick(player, NOW))
        assertEquals(0, player.shownVars[FarmingWhiteTree.TREE])
        assertEquals(0, player.vars[FarmingWhiteTree.CLOCK])
        assertEquals(0, player.inv.count(FarmingWhiteTree.FRUIT))
        assertEquals(0, player.statMap.getFineXP(STAT_FARMING))
        complete(player)
        assertTrue(tree.pick(player, NOW))
        assertEquals(11, player.shownVars[FarmingWhiteTree.TREE])
        assertEquals(0, player.vars[FarmingWhiteTree.TREE])
        assertEquals(1, player.inv.count(FarmingWhiteTree.FRUIT))
    }

    @Test
    fun `assumed tree is never saved and its picks outlast a change of the quest mode`() {
        for (mode in listOf("assume-completed", "virtual-completions")) {
            val player = player()
            tree(mode, setOf(FarmingWhiteTree.QUEST)).refresh(player, NOW)
            assertEquals(12, player.shownVars[FarmingWhiteTree.TREE])
            assertEquals(0, player.vars[FarmingWhiteTree.TREE])
            assertEquals(0, player.vars[FarmingWhiteTree.CLOCK])
            val assumed = tree(mode, setOf(FarmingWhiteTree.QUEST))
            repeat(4) { assertTrue(assumed.pick(player, NOW)) }
            assertFalse(assumed.pick(player, NOW))

            val respected = relog(player)
            val respecting = tree()
            respecting.refresh(respected, NOW)
            assertEquals(0, respected.shownVars[FarmingWhiteTree.TREE])
            assertFalse(respecting.pick(respected, NOW))

            val again = relog(respected)
            val assumedAgain = tree(mode, setOf(FarmingWhiteTree.QUEST))
            assumedAgain.refresh(again, NOW)
            assertEquals(8, again.shownVars[FarmingWhiteTree.TREE])
            assertEquals(0, again.vars[FarmingWhiteTree.TREE])
            assertFalse(assumedAgain.pick(again, NOW))
            assertEquals(4, again.inv.count(FarmingWhiteTree.FRUIT))
        }
        val player = player()
        tree("virtual-completions").refresh(player, NOW)
        assertEquals(0, player.shownVars[FarmingWhiteTree.TREE])
    }

    @Test
    fun `tree saved by an assumed quest is taken out with its picked fruit still picked`() {
        for (mode in listOf("respect-progress", "assume-completed")) {
            for (art in 8..12) {
                val player = player()
                set(player, FarmingWhiteTree.TREE, art)
                set(player, FarmingWhiteTree.CLOCK, FarmingClock.cycle(player, 5, NOW).toInt())
                tree(mode).refresh(player, NOW)
                assertEquals(0, player.vars[FarmingWhiteTree.TREE])
                val restored = relog(player)
                val tree = tree("assume-completed")
                tree.refresh(restored, NOW)
                assertEquals(art, restored.shownVars[FarmingWhiteTree.TREE])
                repeat(art - 8) { assertTrue(tree.pick(restored, NOW)) }
                assertFalse(tree.pick(restored, NOW))
                assertEquals(art - 8, restored.inv.count(FarmingWhiteTree.FRUIT))
            }
        }
    }

    private fun relog(player: Player): Player = player().apply {
        vars.backing.putAll(player.vars.backing)
        for (slot in player.inv.indices) inv[slot] = player.inv[slot]
    }

    private fun tree(mode: String = "respect-progress", completed: Set<String> = emptySet()): FarmingWhiteTree {
        val config = ServerConfig("test", 0, 240, "test", 1,
            gameplay = GameplayConfig(QuestRequirementsYaml(mode, completed)))
        return FarmingWhiteTree(QuestRequirementResolver(config), XpModifiers(emptySet()))
    }

    private fun player(): Player = Player().apply {
        client = SilentClient()
        inv = Inventory("inv.inv", 28)
        set(this, "varp.farming_growth_offset", 32)
    }

    private fun complete(player: Player) = set(player, FarmingWhiteTree.QUEST_PROGRESS,
        QuestRow.getRow("dbrow.${FarmingWhiteTree.QUEST}").endstate)

    private fun set(player: Player, key: String, value: Int) = VarPlayerIntMapSetter.set(player, key, value)

    companion object {
        private const val NOW = 600_000_000L
        private val RESTORED = mutableListOf<() -> Unit>()

        @JvmStatic @BeforeAll fun cache() {
            loadFarmingTestCache()
            installFarmingTestInventory(RESTORED)
        }

        @JvmStatic @AfterAll fun restore() {
            RESTORED.asReversed().forEach { it() }
            RESTORED.clear()
        }
    }
}
