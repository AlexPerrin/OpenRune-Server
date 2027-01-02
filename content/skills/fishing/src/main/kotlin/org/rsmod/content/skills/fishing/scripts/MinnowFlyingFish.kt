package org.rsmod.content.skills.fishing.scripts

import dev.openrune.types.hunt.HuntVis
import dev.or2.central.account.Rights
import jakarta.inject.Inject
import org.rsmod.api.hunt.NpcSearch
import org.rsmod.api.npc.vars.boolVarn
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onCommand
import org.rsmod.game.cheat.Cheat
import org.rsmod.game.entity.Npc
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class MinnowFlyingFish @Inject constructor(private val search: NpcSearch) : PluginScript() {
    override fun ScriptContext.startup() {
        onCommand("flyingfish") {
            requiredRights = Rights.ADMINISTRATOR
            desc = "Put a flying fish at the nearest minnow fishing spot until it moves"
            cheat { summon() }
        }
    }

    private fun Cheat.summon() {
        val spot =
            search
                .findAllAny(player.coords, SUMMON_DISTANCE, HuntVis.Off)
                .filter { it.type.isContentType(MINNOW_SPOT) }
                .minByOrNull { it.coords.chebyshevDistance(player.coords) }
        if (spot == null) {
            player.mes("No minnow fishing spot found within $SUMMON_DISTANCE tiles.")
            return
        }
        spot.hasFlyingFish = true
    }

    private companion object {
        private const val MINNOW_SPOT = "content.minnow_fishing_spot"
        private const val SUMMON_DISTANCE = 15
    }
}

internal var Npc.hasFlyingFish: Boolean by boolVarn("varn.minnow_flying_fish")

// UNVERIFIED: a jump every fourth tick and a cast every sixth (measured on the wiki's Flying fish.gif)
private const val JUMP_CYCLE = 4
private const val CAST_CYCLE = 6
private const val MIN_EATEN = 16
private const val MAX_EATEN = 26
private const val MINNOW = "obj.minnow"

internal fun ProtectedAccess.feedFlyingFish(spot: Npc, castAnim: String) {
    if (mapClock >= skillAnimDelay + CAST_CYCLE) {
        anim(castAnim)
        skillAnimDelay = mapClock
    }
    if (actionDelay > mapClock) {
        return
    }
    actionDelay = mapClock + JUMP_CYCLE
    spot.spotanim("spotanim.minnow_fishing_flyingfish")
    // UNVERIFIED: fewer minnows than it eats are eaten whole, and who has none is told nothing (guess)
    val eaten = random.of(MIN_EATEN, MAX_EATEN).coerceAtMost(invTotal(inv, MINNOW))
    if (eaten > 0 && invDel(inv, MINNOW, eaten).success) {
        spam("A flying fish jumps up and eats some of your minnows!")
    }
}
