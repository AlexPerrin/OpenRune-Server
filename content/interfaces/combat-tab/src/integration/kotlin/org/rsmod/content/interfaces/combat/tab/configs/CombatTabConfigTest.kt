package org.rsmod.content.interfaces.combat.tab.configs

import dev.openrune.ServerCacheManager
import dev.openrune.types.varp.baseVar
import dev.openrune.types.varp.bits
import dev.openrune.util.WeaponCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.rsmod.api.enums.NamedEnums.weapon_last_stance_varbits
import org.rsmod.api.testing.GameTestState

class CombatTabConfigTest {
    @Test
    fun GameTestState.`ensure all weapon categories have a stance-save varbit`() =
        runBasicGameTest {
            val missing = WeaponCategory.entries.filter { it.id !in weapon_last_stance_varbits }
            assertEquals(emptyList<WeaponCategory>(), missing) {
                "Found missing weapon categories in `weapons_last_stance` enum:"
            }
        }

    @Test
    fun GameTestState.`ensure no two weapon categories save their stance in the same bits`() =
        runBasicGameTest {
            val varBits =
                weapon_last_stance_varbits.values.filterNotNull().map {
                    checkNotNull(ServerCacheManager.getVarbit(it))
                }
            val bits = varBits.flatMap { type -> type.bits.map { type.baseVar.id to it } }
            assertEquals(bits.distinct(), bits)
        }
}
