package org.rsmod.content.bosses.corporealbeast

import jakarta.inject.Inject
import org.rsmod.api.area.checker.AreaChecker
import org.rsmod.api.bosses.runtime.BossDeps
import org.rsmod.api.bosses.runtime.encounter
import org.rsmod.api.npc.heal
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player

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
        val lastAttack = maxOf(beast.vars[LAST_COMBAT], deps.encounter(beast).lastAbilityTick)
        if (lastAttack == 0) return false
        return deps.mapClock.cycle - lastAttack >= RESET_TICKS
    }

    fun isBeforeAnother(beast: Npc, player: Player): Boolean =
        areas.inArea(DarkEnergyCore.LAIR, player.coords) && !isInRoom(beast, player)

    private fun countPlayers(beast: Npc): Int = deps.playerList.count { isInRoom(beast, it) }

    private fun isInRoom(beast: Npc, player: Player): Boolean =
        player.coords.level == beast.coords.level &&
            player.coords.chebyshevDistance(beast.spawnCoords) <= ROOM_REACH &&
            areas.inArea(DarkEnergyCore.LAIR, player.coords)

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
