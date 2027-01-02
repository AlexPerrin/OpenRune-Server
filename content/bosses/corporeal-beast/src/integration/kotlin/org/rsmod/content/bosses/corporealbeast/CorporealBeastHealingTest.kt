package org.rsmod.content.bosses.corporealbeast

import com.google.inject.AbstractModule
import com.google.inject.multibindings.Multibinder
import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.junit.jupiter.api.Test
import org.rsmod.api.bosses.runtime.BossDeps
import org.rsmod.api.bosses.runtime.encounter
import org.rsmod.api.death.NpcDeathDropHook
import org.rsmod.api.death.NpcDeathKillHook
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.area.AreaIndex
import org.rsmod.game.entity.Npc
import org.rsmod.map.CoordGrid

class CorporealBeastHealingTest {
    @Test
    fun GameTestState.`an empty room heals more at each pulse until somebody is back`() =
        runBeastTest { _, beast ->
            player.placeAt(PASSAGE)
            registerPlayer(OTHER_ROOM)
            assertEquals(listOf(75, 85, 95), List(3) { healedInPulse(beast) })

            player.placeAt(ROOM)
            assertEquals(0, healedInPulse(beast))
            player.setCurrentLevel("stat.hitpoints", 0)
            assertEquals(0, healedInPulse(beast))

            player.placeAt(PASSAGE)
            assertEquals(75, healedInPulse(beast))
        }

    @Test
    fun GameTestState.`a crowd of eight or more heals it by five each`() = runBeastTest { _, beast ->
        player.placeAt(ROOM)
        repeat(6) { registerPlayer(ROOM) }
        assertEquals(0, healedInPulse(beast))
        registerPlayer(ROOM)
        assertEquals(40, healedInPulse(beast))
        registerPlayer(ROOM)
        assertEquals(45, healedInPulse(beast))
    }

    @Test
    fun GameTestState.`a drained stat comes back once in twenty ticks`() = runBeastTest { _, beast ->
        player.placeAt(ROOM)
        beast.regenClock = 0
        beast.defenceLvl = 100
        beast.magicLvl = 349
        advance(19)
        assertEquals(100 to 349, beast.defenceLvl to beast.magicLvl)
        advance(1)
        assertEquals(101 to 350, beast.defenceLvl to beast.magicLvl)
        advance(20)
        assertEquals(102 to 350, beast.defenceLvl to beast.magicLvl)
    }

    @Test
    fun GameTestState.`three minutes after the last attack by it or on it it is whole again`() =
        runBeastTest { deps, beast ->
            player.placeAt(ROOM)
            beast.heroPoints(player, 1000)
            player.setVarBit(COUNT, 1000)
            beast.defenceLvl = 100
            advance()
            beast.vars[LAST_COMBAT] = mapClock.cycle
            advance(70)
            deps.encounter(beast).lastAbilityTick = mapClock.cycle
            advance(300)
            assertEquals(1000 to 1000, beast.hitpoints to player.vars[COUNT])
            advance(7)
            assertEquals(2000 to 0, beast.hitpoints to player.vars[COUNT])
            assertEquals(310, beast.defenceLvl)
        }

    @Test
    fun GameTestState.`a dead beast never heals`() = runBeastTest { _, beast ->
        beast.hitpoints = 0
        assertEquals(0, healedInPulse(beast))
    }

    private fun GameTestScope.healedInPulse(beast: Npc): Int {
        val before = beast.hitpoints
        advance(7)
        return beast.hitpoints - before
    }

    private fun GameTestState.runBeastTest(body: GameTestScope.(BossDeps, Npc) -> Unit) =
        runInjectedGameTest(Deps::class, NoDeathHooks, CorporealBeast::class) { deps ->
            val lair = DarkEnergyCore.LAIR.asRSCM(RSCMType.AREA).toShort()
            for (coords in listOf(ROOM, OTHER_ROOM)) {
                deps.areas.registerAll(coords, listOf(lair).iterator())
            }
            val type = checkNotNull(ServerCacheManager.getNpc("npc.corp_beast"))
            val beast =
                spawnNpc(SPAWN, type) {
                    setHunt(0)
                    hitpoints = 1000
                    regenClock = -1000
                }
            body(deps.boss, beast)
        }

    private class Deps @Inject constructor(val boss: BossDeps, val areas: AreaIndex)

    private object NoDeathHooks : AbstractModule() {
        override fun configure() {
            Multibinder.newSetBinder(binder(), NpcDeathDropHook::class.java)
            Multibinder.newSetBinder(binder(), NpcDeathKillHook::class.java)
        }
    }

    private companion object {
        private const val COUNT = "varbit.corp_beast_damage"
        private const val LAST_COMBAT = "varn.lastcombat"
        private val SPAWN = CoordGrid(2993, 4254, 2)
        private val ROOM = CoordGrid(2976, 4242, 2)
        private val PASSAGE = CoordGrid(2970, 4254, 2)
        private val OTHER_ROOM = CoordGrid(2976, 4370, 2)
    }
}
