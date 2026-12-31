package org.rsmod.api.inv.map

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import org.rsmod.api.testing.GameTestState
import org.rsmod.game.entity.Player

class InvMapInitTest {
    @Test
    fun GameTestState.`init default player invs`() = runBasicGameTest {
        val initializer = InvMapInit()
        val defaults = initializer.defaultInvs
        val player = Player()
        initializer.init(player)
        Assertions.assertEquals(defaults.size, player.invMap.size)
        for (default in defaults) {
            Assertions.assertNotNull(player.invMap[default])
        }
    }

    @Test
    fun GameTestState.`cache common player invs`() = runBasicGameTest {
        withPlayerInit {
            Assertions.assertTrue(invMap.isNotEmpty())
            Assertions.assertDoesNotThrow { inv[0] }
            Assertions.assertDoesNotThrow { worn[0] }
        }
    }
}
