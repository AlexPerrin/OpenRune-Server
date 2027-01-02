package org.rsmod.content.bosses.corporealbeast

import com.google.inject.AbstractModule
import com.google.inject.multibindings.Multibinder
import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.bosses.runtime.BossDeps
import org.rsmod.api.bosses.runtime.encounter
import org.rsmod.api.bosses.runtime.runAbility
import org.rsmod.api.death.NpcDeathDropHook
import org.rsmod.api.death.NpcDeathKillHook
import org.rsmod.api.hit.plugin.NpcHitScript
import org.rsmod.api.player.ironman.PlayerGamemode
import org.rsmod.api.player.ironman.setGamemode
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.area.AreaIndex
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.hit.HitType
import org.rsmod.game.loc.LocAngle
import org.rsmod.map.CoordGrid

@Execution(ExecutionMode.SAME_THREAD)
class CorporealBeastIronmanRoomTest {
    @Test
    fun GameTestState.`an ironman of level 90 is sent to the room of their own`() = runRoomTest {
        val cave = scope.placeMapLoc(CAVE, "loc.corp_cave_entrance", angle = LocAngle.South)
        val cases =
            listOf(
                Triple(PlayerGamemode.NORMAL, 90, LOBBY),
                Triple(PlayerGamemode.NORMAL, 126, LOBBY),
                Triple(PlayerGamemode.IRONMAN, 89, LOBBY),
                Triple(PlayerGamemode.IRONMAN, 90, IRONMAN_LOBBY),
                Triple(PlayerGamemode.ULTIMATE_IRONMAN, 90, IRONMAN_LOBBY),
                Triple(PlayerGamemode.HARDCORE_IRONMAN, 126, IRONMAN_LOBBY),
                Triple(PlayerGamemode.GROUP_IRONMAN, 90, IRONMAN_LOBBY),
            )
        scope.advance(OUT_OF_COMBAT)
        for ((mode, level, lobby) in cases) {
            val visitor = scope.registerPlayer(BESIDE_CAVE)
            visitor.setGamemode(mode)
            visitor.appearance.combatLevel = level
            with(scope) { visitor.opLoc1(cave) }
            scope.advance(5)
            assertEquals(lobby, visitor.coords, "$mode at level $level")
            scope.unregisterPlayer(visitor)
        }
    }

    @Test
    fun GameTestState.`who fights alone has the credit, also after a login`() = runRoomTest {
        val beast = spawn(IRONMAN_BEAST)
        val fighter = ironman(ROOM)
        hit(beast, fighter, 500)
        attack(beast, fighter)
        val uuid = checkNotNull(fighter.uuid)
        scope.unregisterPlayer(fighter)
        scope.registerPlayer(LUMBRIDGE)
        val back = scope.registerPlayer(ROOM, uuid = uuid)
        attack(beast, back)
        hit(beast, back, LETHAL)
        die(beast)
        assertCredit(back)
    }

    @Test
    fun GameTestState.`nobody has the credit once another has hurt the beast`() = runRoomTest {
        val beast = spawn(IRONMAN_BEAST)
        val fighter = ironman(ROOM)
        val helper = ironman(ROOM)
        hit(beast, fighter, 1500)
        hit(beast, helper, 1)
        hit(beast, fighter, LETHAL)
        assertEquals(listOf(true, false), dieAndReadMessages(beast, fighter, helper))
        assertNoCredit()
    }

    @Test
    fun GameTestState.`nobody has the credit once the beast has attacked another`() = runRoomTest {
        val beast = spawn(IRONMAN_BEAST)
        val fighter = ironman(ROOM)
        val visitor = ironman(ROOM)
        hit(beast, fighter, 100)
        attack(beast, visitor)
        hit(beast, fighter, LETHAL)
        assertEquals(listOf(true, false), dieAndReadMessages(beast, fighter, visitor))
        assertNoCredit()
    }

    @Test
    fun GameTestState.`nobody has the credit if only the one attacked first did not kill it`() =
        runRoomTest {
            val beast = spawn(IRONMAN_BEAST)
            val visitor = ironman(ROOM)
            val fighter = ironman(ROOM)
            attack(beast, visitor)
            hit(beast, fighter, LETHAL)
            die(beast)
            assertNoCredit()
        }

    @Test
    fun GameTestState.`in the other room who dealt the most has the credit`() = runRoomTest {
        val beast = spawn(OTHER_BEAST)
        val most = scope.registerPlayer(OTHER_ROOM)
        val least = scope.registerPlayer(OTHER_ROOM)
        hit(beast, least, 500)
        attack(beast, least)
        hit(beast, most, LETHAL)
        assertBrazier(lit = false)
        die(beast)
        assertCredit(most)
    }

    @Test
    fun GameTestState.`three minutes after the last attack the next fighter has the credit`() =
        runRoomTest {
            val beast = spawn(IRONMAN_BEAST)
            val visitor = ironman(ROOM)
            scope.advance()
            attack(beast, visitor)
            deps.boss.encounter(beast).lastAbilityTick = scope.mapClock.cycle
            assertBrazier(lit = true)
            scope.advance(290)
            assertBrazier(lit = true)
            scope.advance(20)
            assertBrazier(lit = false)

            val fighter = ironman(ROOM)
            hit(beast, fighter, 100)
            assertBrazier(lit = true)
            hit(beast, fighter, LETHAL)
            die(beast)
            assertBrazier(lit = false)
            assertCredit(fighter)
        }

    @Test
    fun GameTestState.`the end of one fight leaves the count of the other`() = runRoomTest {
        val beast = spawn(IRONMAN_BEAST)
        val other = spawn(OTHER_BEAST)
        val leaver = ironman(ROOM)
        val fighter = ironman(ROOM)
        hit(beast, leaver, 100)
        hit(beast, fighter, 100)
        with(scope) {
            leaver.placeAt(OTHER_ROOM)
            hit(other, leaver, 700)
            leaver.setVarBit(COUNT, 700)
            hit(beast, leaver, 50)
            assertEquals(700, leaver.vars[COUNT])
            assertEquals(100, fighter.vars[COUNT])
        }
        hit(beast, fighter, LETHAL)
        die(beast)
        assertEquals(listOf(700, 0), listOf(leaver.vars[COUNT], fighter.vars[COUNT]))
        assertEquals(true, other.hitpoints > 0)

        hit(other, leaver, LETHAL)
        die(other)
        assertEquals(listOf(leaver), deps.hooks.killers)
    }

    private fun GameTestState.runRoomTest(body: Fixture.() -> Unit) {
        val hooks = CreditHooks()
        runInjectedGameTest(
            Deps::class,
            hooks,
            NpcHitScript::class,
            CorporealBeast::class,
            CorporealBeastIronmanRoom::class,
            DarkEnergyCore::class,
        ) { deps ->
            deps.hooks = hooks
            val lair = DarkEnergyCore.LAIR.asRSCM(RSCMType.AREA).toShort()
            for (coords in listOf(ROOM, OTHER_ROOM)) {
                deps.areas.registerAll(coords, listOf(lair).iterator())
            }
            placeMapLoc(BRAZIER, UNLIT, angle = LocAngle.North)
            Fixture(this, deps).body()
        }
    }

    private class Deps @Inject constructor(val boss: BossDeps, val areas: AreaIndex) {
        lateinit var hooks: CreditHooks
    }

    private class CreditHooks : AbstractModule() {
        val killers = mutableListOf<Player>()
        val remainsOwners = mutableListOf<Player>()

        override fun configure() {
            Multibinder.newSetBinder(binder(), NpcDeathDropHook::class.java)
                .addBinding()
                .toInstance(NpcDeathDropHook { remainsOwners.add(it.hero) })
            Multibinder.newSetBinder(binder(), NpcDeathKillHook::class.java)
                .addBinding()
                .toInstance(NpcDeathKillHook { killers += it.hero })
        }
    }

    private class Fixture(val scope: GameTestScope, val deps: Deps) {
        fun spawn(coords: CoordGrid): Npc {
            val type = checkNotNull(ServerCacheManager.getNpc("npc.corp_beast"))
            return scope.spawnNpc(coords, type) {
                setHunt(0)
                respawns = true
            }
        }

        fun ironman(coords: CoordGrid): Player =
            scope.registerPlayer(coords).apply { setGamemode(PlayerGamemode.IRONMAN) }

        fun hit(beast: Npc, player: Player, damage: Int) {
            with(scope) { beast.queueHit(player, 1, HitType.Melee, damage) }
            scope.advance(2)
        }

        fun attack(beast: Npc, player: Player) = deps.boss.runAbility(beast, player, "splash")

        fun die(beast: Npc) =
            scope.advanceUntil({ beast.isNotVisible() }, timeoutTicks = 30)

        fun dieAndReadMessages(beast: Npc, vararg players: Player): List<Boolean> {
            val told = MutableList(players.size) { false }
            repeat(30) {
                scope.advance()
                players.forEachIndexed { i, player ->
                    if (runCatching { scope.assertMessageSent(SHARED, player) }.isSuccess) {
                        told[i] = true
                    }
                }
            }
            check(beast.isNotVisible())
            return told
        }

        fun assertCredit(player: Player) {
            assertEquals(listOf(player), deps.hooks.killers)
            assertEquals(listOf(player), deps.hooks.remainsOwners)
        }

        fun assertNoCredit() {
            assertEquals(emptyList<Player>(), deps.hooks.killers + deps.hooks.remainsOwners)
        }

        fun assertBrazier(lit: Boolean) {
            val type = if (lit) "loc.corp_ironman_brazier_on" else UNLIT
            assertEquals(
                listOf(type.asRSCM(RSCMType.LOC)),
                scope.findLocs(BRAZIER).map { it.id }.toList(),
            )
        }

        private fun Npc.isNotVisible(): Boolean = !isVisible
    }

    private companion object {
        private const val COUNT = "varbit.corp_beast_damage"
        private const val UNLIT = "loc.corp_ironman_brazier_off"
        private const val LETHAL = 2000
        private const val OUT_OF_COMBAT = 20
        private const val SHARED =
            "As an Ironman, you don't get loot if other players helped you kill the monster."
        private val CAVE = CoordGrid(3201, 3679, 0)
        private val BESIDE_CAVE = CoordGrid(3206, 3681, 0)
        private val LOBBY = CoordGrid(2964, 4382, 2)
        private val IRONMAN_LOBBY = CoordGrid(2964, 4254, 2)
        private val BRAZIER = CoordGrid(2969, 4259, 2)
        private val IRONMAN_BEAST = CoordGrid(2993, 4254, 2)
        private val OTHER_BEAST = CoordGrid(2993, 4382, 2)
        private val ROOM = CoordGrid(2976, 4242, 2)
        private val OTHER_ROOM = CoordGrid(2976, 4370, 2)
        private val LUMBRIDGE = CoordGrid(3222, 3218, 0)
    }
}
