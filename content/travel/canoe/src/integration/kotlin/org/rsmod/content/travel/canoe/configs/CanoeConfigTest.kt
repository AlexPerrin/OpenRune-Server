package org.rsmod.content.travel.canoe.configs

import dev.openrune.ServerCacheManager
import dev.openrune.types.ItemServerType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.rsmod.api.enums.CanoeShapingAxeEnums.canoe_shaping_axe_anims
import org.rsmod.api.enums.CanoeShapingAxeEnums.canoe_shaping_axe_rates
import org.rsmod.api.enums.NamedEnums.canoe_station_axe_rates
import org.rsmod.api.testing.GameTestState

class CanoeConfigTest {
    @Test
    fun GameTestState.`ensure all axe objs have canoe shaping anim`() = runBasicGameTest {
        val axes = canoeAxes()
        val required = canoe_shaping_axe_anims.keys.map(ItemServerType::id)
        val missing = axes.filter { it.id !in required }
        assertEquals(emptyList<ItemServerType>(), missing) {
            "Found missing axe objs in `shaping_axe_anims` enum:"
        }
    }

    @Test
    fun GameTestState.`ensure all axe objs have station axe rates`() = runBasicGameTest {
        val axes = canoeAxes()
        val required = canoe_station_axe_rates.keys.map(ItemServerType::id)
        val missing = axes.filter { it.id !in required }
        assertEquals(emptyList<ItemServerType>(), missing) {
            "Found missing axe objs in `station_axe_rates` enum:"
        }
    }

    @Test
    fun GameTestState.`ensure all axe objs have shaping axe rates`() = runBasicGameTest {
        val axes = canoeAxes()
        val required = canoe_shaping_axe_rates.keys.map(ItemServerType::id)
        val missing = axes.filter { it.id !in required }
        assertEquals(emptyList<ItemServerType>(), missing) {
            "Found missing axe objs in `shaping_axe_rates` enum:"
        }
    }

    private fun canoeAxes(): List<ItemServerType> {
        val axes =
            ServerCacheManager.getItems().values.filter {
                it.isContentType("content.woodcutting_axe") && it.internalName !in GAUNTLET_AXES
            }
        assertTrue(axes.isNotEmpty())
        return axes
    }

    private companion object {
        val GAUNTLET_AXES = setOf("obj.gauntlet_axe", "obj.gauntlet_axe_hm")
    }
}
