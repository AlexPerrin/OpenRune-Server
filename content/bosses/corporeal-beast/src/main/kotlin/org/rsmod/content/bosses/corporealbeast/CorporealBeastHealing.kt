package org.rsmod.content.bosses.corporealbeast

import jakarta.inject.Inject
import org.rsmod.api.area.checker.AreaChecker
import org.rsmod.api.bosses.runtime.BossDeps
import org.rsmod.api.bosses.runtime.encounter
import org.rsmod.api.npc.heal
import org.rsmod.game.entity.Npc

class CorporealBeastHealing
@Inject
constructor(private val deps: BossDeps, private val areas: AreaChecker) {
    fun heal(beast: Npc) {
        val players = countPlayers(beast)
        if (players > 0) {
            beast.vars[EMPTY_PULSES] = 0
            if (players >= CROWD) beast.heal(players * CROWD_HEAL_EACH)
            return
        }
        val pulses = beast.vars[EMPTY_PULSES]
        beast.heal(EMPTY_HEAL + pulses * EMPTY_HEAL_GROWTH)
        beast.vars[EMPTY_PULSES] = pulses + 1
    }

    fun isLeftAlone(beast: Npc): Boolean {
        val lastAttacked = beast.vars[LAST_COMBAT]
        if (lastAttacked == 0) return false
        val lastAttack = maxOf(lastAttacked, deps.encounter(beast).lastAbilityTick)
        return deps.mapClock.cycle - lastAttack >= RESET_TICKS
    }

    private fun countPlayers(beast: Npc): Int =
        deps.playerList.count {
            it.coords.level == beast.coords.level &&
                it.coords.chebyshevDistance(beast.spawnCoords) <= ROOM_REACH &&
                areas.inArea(DarkEnergyCore.LAIR, it.coords)
        }

    private companion object {
        private const val EMPTY_PULSES = "varn.corporeal_beast_empty_pulses"
        private const val LAST_COMBAT = "varn.lastcombat"

        private const val EMPTY_HEAL = 75
        private const val EMPTY_HEAL_GROWTH = 10
        private const val CROWD = 8
        private const val CROWD_HEAL_EACH = 5
        private const val RESET_TICKS = 300
        private const val ROOM_REACH = 30
    }
}
