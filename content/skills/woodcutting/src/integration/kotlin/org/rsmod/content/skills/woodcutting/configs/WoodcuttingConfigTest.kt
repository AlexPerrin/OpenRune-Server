package org.rsmod.content.skills.woodcutting.configs

import dev.openrune.ServerCacheManager
import dev.openrune.types.ItemServerType
import dev.openrune.types.ObjectServerType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.rsmod.api.config.refs.params
import org.rsmod.api.testing.GameTestState
import org.rsmod.content.skills.woodcutting.scripts.Woodcutting.Companion.cutSuccessRates
import org.rsmod.game.inv.InvObj

class WoodcuttingConfigTest {
    @Test
    fun GameTestState.`ensure all axe objs have required params`() = runBasicGameTest {
        val axes = woodcuttingAxes()
        for (axe in axes) {
            assertTrue(axe.hasParam(params.levelrequire))
            assertTrue(axe.hasParam(params.skill_anim))
        }
    }

    @Test
    fun GameTestState.`ensure all tree locs have required params`() = runBasicGameTest {
        val trees = woodcuttingTrees()
        for (tree in trees) {
            assertTrue(tree.hasParam(params.levelrequire))
            assertTrue(tree.hasParam(params.skill_productitem))
            assertTrue(tree.hasParam(params.skill_xp))
            assertTrue(tree.hasParam(params.next_loc_stage))
            assertTrue(tree.hasParam(params.respawn_time))
            assertTrue(tree.hasParam(WoodcuttingParams.success_rates))
        }

        // Trees which turn into stumps after a set period of time.
        val timed = trees.filter { it.hasParam(params.despawn_time) }
        for (tree in timed) {
            assertFalse(tree.hasParam(params.deplete_chance))
        }

        // Trees which turn into stumps based on random rates.
        val standard = trees - timed.toSet()
        for (tree in standard) {
            assertTrue(tree.hasParam(params.deplete_chance))
            assertTrue(tree.param(params.deplete_chance) in 0..255)
        }

        // Trees which have a variable respawn time.
        val respawnVariable =
            trees.filter {
                it.hasParam(params.respawn_time_low) || it.hasParam(params.respawn_time_high)
            }
        for (tree in respawnVariable) {
            assertTrue(tree.hasParam(params.respawn_time_low))
            assertTrue(tree.hasParam(params.respawn_time_high))
            assertEquals(0, tree.param(params.respawn_time))
        }

        // All trees must have all axe success rates defined.
        val axes = woodcuttingAxes()
        for (tree in trees) {
            val gauntlet = tree.internalName in GAUNTLET_TREES
            for (axe in axes.filter { (it.internalName in GAUNTLET_AXES) == gauntlet }) {
                val (lowRate, highRate) =
                    assertDoesNotThrow("Axe success rates not defined: axe=$axe, tree=$tree") {
                        cutSuccessRates(tree, InvObj(axe))
                    }
                assertTrue(lowRate > 0)
                assertTrue(highRate > 0)
            }
        }
    }

    private fun woodcuttingAxes(): List<ItemServerType> {
        val axes =
            ServerCacheManager.getItems().values.filter {
                it.isContentType("content.woodcutting_axe")
            }
        assertTrue(axes.isNotEmpty())
        return axes
    }

    private fun woodcuttingTrees(): List<ObjectServerType> {
        val trees =
            ServerCacheManager.getObjects().values.filter { it.isContentType("content.tree") }
        assertTrue(trees.isNotEmpty())
        return trees
    }

    private companion object {
        val GAUNTLET_TREES = setOf("loc.gauntlet_tree", "loc.gauntlet_tree_hm")
        val GAUNTLET_AXES = setOf("obj.gauntlet_axe", "obj.gauntlet_axe_hm")
    }
}
