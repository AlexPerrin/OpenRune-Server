package org.rsmod.api.stats.plugin

import dev.openrune.ServerCacheManager
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.api.player.stat.StatBoostDecayPrevention
import org.rsmod.api.player.stat.stat
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.game.entity.Player

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
class BoostDecayTest {
    @Test
    fun `boosted hitpoints decay one level per cycle`() {
        val player = player(HITPOINTS to 115)
        player.decayBoostedStats(combatStats)
        assertEquals(114, player.stat(HITPOINTS))
    }

    @Test
    fun `boosted prayer points do not decay`() {
        val player = player(PRAYER to 103)
        player.decayBoostedStats(combatStats)
        assertEquals(103, player.stat(PRAYER))
    }

    @Test
    fun `other boosts still decay and drained or base levels are left alone`() {
        val player = player(ATTACK to 118, STRENGTH to 88, DEFENCE to 99, HITPOINTS to 90)
        player.decayBoostedStats(combatStats)
        assertEquals(117, player.stat(ATTACK))
        assertEquals(88, player.stat(STRENGTH))
        assertEquals(99, player.stat(DEFENCE))
        assertEquals(90, player.stat(HITPOINTS))
    }

    @Test
    fun `decay prevention still holds a boosted stat`() {
        val player = player(ATTACK to 118)
        StatBoostDecayPrevention.add(player, ATTACK, "test")
        player.decayBoostedStats(combatStats)
        assertEquals(118, player.stat(ATTACK))
    }

    @Test
    fun `natural regeneration still skips hitpoints and prayer`() {
        val names = statNames()
        assertTrue(HITPOINTS in names && PRAYER in names)
        assertFalse(StatDecayRules.regenerates(HITPOINTS))
        assertFalse(StatDecayRules.regenerates(PRAYER))
        assertTrue(StatDecayRules.regenerates(ATTACK))
        assertTrue(StatDecayRules.combatBoostDecays(HITPOINTS))
        assertFalse(StatDecayRules.combatBoostDecays(PRAYER))
        assertFalse(StatDecayRules.skillBoostDecays(PRAYER))
    }

    @Test
    fun `skill boosts decay when their cycle wraps and an idle cycle is held`() {
        val player = player()
        assertEquals(listOf(100, 100), player.remaining(2))

        player.statMap.setCurrentLevel(FISHING, 100.toByte())
        assertEquals(listOf(75, 50, 25), player.remaining(3))
        assertEquals(100, player.stat(FISHING))
        assertEquals(listOf(100, 100), player.remaining(2))
        assertEquals(99, player.stat(FISHING))
    }

    @Test
    fun `a combat boost runs the cycle and does not decay by it`() {
        val player = player(ATTACK to 118)
        assertEquals(listOf(75, 50, 25, 100, 75), player.remaining(5))
        assertEquals(118, player.stat(ATTACK))

        player.statMap.setCurrentLevel(ATTACK, 99.toByte())
        assertEquals(listOf(100), player.remaining(1))
    }

    @Test
    fun `preserve lengthens the cycle only while it is in effect`() {
        val player = player(FISHING to 104)
        assertEquals(listOf(75, 50), player.remaining(2))

        VarPlayerIntMapSetter.set(player, "varbit.prayer_preserve", 1)
        assertEquals(listOf(75, 50, 25), player.remaining(3))
        assertEquals(104, player.stat(FISHING))

        VarPlayerIntMapSetter.set(player, "varbit.prayer_preserve", 0)
        assertEquals(listOf(100), player.remaining(1))
        assertEquals(103, player.stat(FISHING))
    }

    private fun Player.remaining(segments: Int): List<Int> =
        List(segments) {
            advanceStatCycles()
            statBoostInterval - statBoostElapsed
        }

    private fun player(vararg current: Pair<String, Int>): Player =
        Player().apply {
            statNames().forEach { stat ->
                statMap.setBaseLevel(stat, 99.toByte())
                statMap.setCurrentLevel(stat, 99.toByte())
            }
            current.forEach { (stat, level) -> statMap.setCurrentLevel(stat, level.toByte()) }
        }

    private companion object {
        const val HITPOINTS = "stat.hitpoints"
        const val PRAYER = "stat.prayer"
        const val ATTACK = "stat.attack"
        const val STRENGTH = "stat.strength"
        const val DEFENCE = "stat.defence"
        const val FISHING = "stat.fishing"

        @JvmStatic
        @BeforeAll
        fun cache() {
            ServerCacheManager.init(240).close()
        }
    }
}
