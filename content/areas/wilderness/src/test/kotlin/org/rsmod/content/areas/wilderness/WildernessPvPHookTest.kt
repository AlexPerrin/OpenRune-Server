package org.rsmod.content.areas.wilderness

import dev.openrune.ServerCacheManager
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.api.area.checker.AreaChecker
import org.rsmod.api.death.PvPAttackValidateResult
import org.rsmod.content.areas.wilderness.WildernessAreaScript.Companion.setCanPvp
import org.rsmod.game.entity.Player
import org.rsmod.map.CoordGrid

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
class WildernessPvPHookTest {
    private val areas = mockk<AreaChecker> {
        every { inArea(any(), any()) } returns false
        every { inArea("area.wilderness", WILDERNESS) } returns true
    }
    private val hook = WildernessPvPHook(areas)

    @Test
    fun `only an attacker in a pvp area attacks, and only a target in one`() {
        val outside = PvPAttackValidateResult.Deny(
            "You can't attack players when you're not in the Wilderness.",
        )
        val targetOutside = PvPAttackValidateResult.Deny("That player is not in the wilderness.")

        assertEquals(outside, hook.validate(player(LUMBRIDGE), player(LUMBRIDGE)))
        assertEquals(outside, hook.validate(player(LUMBRIDGE), fighter(WILDERNESS)))
        assertEquals(targetOutside, hook.validate(fighter(WILDERNESS), player(LUMBRIDGE)))
        assertEquals(
            PvPAttackValidateResult.Pass,
            hook.validate(fighter(WILDERNESS), fighter(WILDERNESS)),
        )
        assertEquals(
            PvPAttackValidateResult.Pass,
            hook.validate(fighter(LUMBRIDGE, duel = true), fighter(LUMBRIDGE, duel = true)),
        )
    }

    private fun player(at: CoordGrid): Player = Player().apply { coords = at }

    private fun fighter(at: CoordGrid, duel: Boolean = false): Player =
        player(at).apply { setCanPvp(true, duel) }

    companion object {
        private val LUMBRIDGE = CoordGrid(3222, 3218, 0)
        private val WILDERNESS = CoordGrid(3105, 3556, 0)

        @JvmStatic
        @BeforeAll
        fun loadCache() {
            ServerCacheManager.init(242).close()
        }
    }
}
