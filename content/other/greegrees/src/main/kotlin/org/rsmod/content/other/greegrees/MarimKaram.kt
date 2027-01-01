package org.rsmod.content.other.greegrees

import dev.openrune.types.hunt.HuntVis
import jakarta.inject.Inject
import org.rsmod.api.config.constants
import org.rsmod.api.hunt.Hunt
import org.rsmod.api.npc.access.StandardNpcAccess
import org.rsmod.api.npc.clearInteractionRoute
import org.rsmod.api.npc.vars.typeNpcUidVarn
import org.rsmod.api.player.output.soundSynth
import org.rsmod.api.repo.npc.NpcRepository
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.api.script.onAiTimer
import org.rsmod.api.script.onNpcQueue
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.NpcList
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.npc.NpcUid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

private const val KARAM = "npc.mm_karam"
private const val FELLED = "queue.marim_guard_felled"

private var Npc.quarry: NpcUid? by typeNpcUidVarn("varn.marim_karam_quarry")

class MarimKaram
@Inject
constructor(
    private val hunt: Hunt,
    private val npcList: NpcList,
    private val npcRepo: NpcRepository,
    private val objRepo: ObjRepository,
) : PluginScript() {
    override fun ScriptContext.startup() {
        onAiTimer(KARAM) { npc.chase() }
        onNpcQueue(FELLED) { fall() }
    }

    fun setOn(guard: Npc, intruder: Player) {
        // UNVERIFIED: the range (he sets out with the player 8 tiles off, and does not at 11)
        for (npc in hunt.findNpcs(intruder.coords, CALL_RANGE, HuntVis.Off)) {
            if (npc.type.isType(KARAM)) npc.quarry = guard.uid
        }
    }

    private fun Npc.chase() {
        val guard = quarry?.resolve(npcList)
        if (guard == null) {
            quarry = null
            return
        }
        say("!")
        walk(guard.coords)
        if (coords.chebyshevDistance(guard.coords) <= REACH) kill(guard)
    }

    private fun Npc.kill(guard: Npc) {
        quarry = null
        resetAnim()
        faceSquare(guard.coords)
        guard.clearInteractionRoute()
        guard.noneMode()
        guard.clearQueue(SET_ON)
        guard.queue(FELLED, 1)
    }

    private suspend fun StandardNpcAccess.fall() {
        val rested = npc.lastMovement + REST_TICKS
        if (rested > npc.currentMapClock) delay(rested - npc.currentMapClock)
        anim("seq.m_monkey_death")
        // UNVERIFIED: how far it is heard (recorded at 1 and 2 tiles, not at 7)
        for (player in hunt.findPlayers(coords, HEARD_RANGE, HuntVis.Off)) {
            player.soundSynth("synth.monkey_death")
        }
        delay(FALL_TICKS)
        val grave = coords
        npcRepo.del(npc, Int.MAX_VALUE)
        objRepo.add("obj.mm_medium_ninja_monkey_bones", grave, constants.lootdrop_duration)
    }

    private companion object {
        const val CALL_RANGE = 8
        const val REACH = 1
        const val REST_TICKS = 3
        const val FALL_TICKS = 2
        const val HEARD_RANGE = 5
    }
}
