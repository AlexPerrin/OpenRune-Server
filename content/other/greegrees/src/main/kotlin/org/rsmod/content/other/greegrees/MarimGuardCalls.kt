package org.rsmod.content.other.greegrees

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.aconverted.SpotanimType
import dev.openrune.types.hunt.HuntVis
import jakarta.inject.Inject
import org.rsmod.api.area.checker.AreaChecker
import org.rsmod.api.combat.commons.npc.NpcAttackHook
import org.rsmod.api.hunt.Hunt
import org.rsmod.api.npc.access.StandardNpcAccess
import org.rsmod.api.npc.events.interact.AiPlayerDefaultEvents
import org.rsmod.api.npc.interact.AiPlayerInteractions
import org.rsmod.api.npc.opPlayer2
import org.rsmod.api.npc.vars.boolVarn
import org.rsmod.api.npc.vars.intVarn
import org.rsmod.api.player.dialogue.mesanims
import org.rsmod.api.player.output.soundSynth
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.protect.ProtectedAccessLauncher
import org.rsmod.api.random.GameRandom
import org.rsmod.api.repo.npc.NpcRepository
import org.rsmod.api.repo.world.WorldRepository
import org.rsmod.api.route.RayCastValidator
import org.rsmod.api.script.onAiOpPlayer2
import org.rsmod.api.script.onAiTimer
import org.rsmod.api.script.onNpcQueueWithArgs
import org.rsmod.api.script.onPlayerQueueWithArgs
import org.rsmod.events.EventBus
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.game.entity.player.PlayerUid
import org.rsmod.game.map.collision.get
import org.rsmod.map.CoordGrid
import org.rsmod.map.util.Bounds
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext
import org.rsmod.routefinder.collision.CollisionFlagMap
import org.rsmod.routefinder.flag.CollisionFlag

internal const val SET_ON = "queue.marim_guard_set_on"

private const val BLOW = "queue.marim_guard_blow"
private const val MONKEY_GUARD = "npc.mm_monkey_guard"

private var Npc.nextCall: Int by intVarn("varn.marim_next_guard_call")
private var Npc.awake: Boolean by boolVarn("varn.marim_sleeper_awake")

internal class MarimGuardBlows @Inject constructor() : NpcAttackHook {
    override fun onAttack(npc: Npc, target: Player) {
        // UNVERIFIED: moving on in time escapes the blow (the recordings with such a strike)
        if (npc.type.isType(MONKEY_GUARD)) target.queue(BLOW, BLOW_TICKS, target.coords)
    }

    private companion object {
        const val BLOW_TICKS = 2
    }
}

class MarimGuardCalls
@Inject
internal constructor(
    private val hunt: Hunt,
    private val areas: AreaChecker,
    private val tolerance: ApeAtollTolerance,
    private val playerList: PlayerList,
    private val launcher: ProtectedAccessLauncher,
    private val interactions: AiPlayerInteractions,
    private val npcRepo: NpcRepository,
    private val worldRepo: WorldRepository,
    private val collision: CollisionFlagMap,
    private val rayCast: RayCastValidator,
    private val random: GameRandom,
    private val eventBus: EventBus,
    private val karam: MarimKaram,
) : PluginScript() {
    private val puff = SpotanimType("spotanim.smokepuff".asRSCM(RSCMType.SPOTANIM))

    override fun ScriptContext.startup() {
        onAiTimer("npc.mm_sleeping_monkey_guard") { npc.watchFloor() }
        onAiTimer("npc.mm_monkeys_aunt") { npc.watchGarden() }
        onNpcQueueWithArgs<Call>("queue.marim_guards_called") { answer(it.args) }
        onNpcQueueWithArgs<PlayerUid>(SET_ON) { setOn(it.args) }
        for (guard in LEADERS + MONKEY_GUARD) {
            onAiOpPlayer2(checkNotNull(ServerCacheManager.getNpc(guard))) { reach(it.target) }
        }
        onPlayerQueueWithArgs<CoordGrid?>(BLOW) {
            val struckAt = it.args
            if (struckAt == null || struckAt == coords) knockOut()
        }
    }

    private fun Npc.watchFloor() {
        val intruder =
            hunt.findPlayers(spawnCoords, HOUSE_RANGE, HuntVis.Off).firstOrNull {
                areas.inArea("area.marim_light_floor", it.coords) && !tolerance.isAtPeace(this, it)
            }
        when {
            intruder == null -> if (awake) lieDown()
            currentMapClock >= nextCall -> {
                nextCall = currentMapClock + GUARD_TICKS
                val guards = summon(intruder, intruder.coords)
                for (guard in guards) {
                    guard.currentMapClock = currentMapClock
                    guard.opPlayer2(intruder, interactions)
                }
                sendKaram(guards, intruder)
            }
            !awake -> getUp()
        }
    }

    private fun Npc.getUp() {
        awake = true
        anim("seq.m_monkey_jailofficer_getup")
    }

    private fun Npc.lieDown() {
        awake = false
        anim("seq.m_monkey_jailofficer_liedown")
    }

    private fun Npc.watchGarden() {
        if (currentMapClock < nextCall) return
        // UNVERIFIED: she has to see him (nothing stood between them in the recordings)
        val intruder =
            hunt.findPlayers(coords, AUNT_RANGE, HuntVis.LineOfSight).firstOrNull {
                !tolerance.isTolerant(this, it)
            } ?: return
        if (!launcher.launch(intruder) { callGuards() }) return
        nextCall = currentMapClock + GUARD_TICKS
        queue("queue.marim_guards_called", CALL_TICKS, Call(intruder.uid, intruder.coords))
    }

    private suspend fun ProtectedAccess.callGuards() {
        chatNpcSpecific(
            "The Monkey's Aunt",
            "npc.mm_monkeys_aunt",
            mesanims.neutral,
            "How dare you come near my farmhouse! Guards! Guards! Remove this human!",
        )
    }

    private fun answer(call: Call) {
        val intruder = call.intruder.resolve(playerList) ?: return
        val guards = summon(intruder, call.seenAt)
        for (guard in guards) {
            guard.noneMode()
            guard.queue(SET_ON, SET_ON_TICKS, call.intruder)
        }
        sendKaram(guards, intruder)
    }

    private fun sendKaram(guards: List<Npc>, intruder: Player) {
        val leader = guards.firstOrNull { !it.type.isType(MONKEY_GUARD) } ?: return
        karam.setOn(leader, intruder)
    }

    private fun StandardNpcAccess.setOn(target: PlayerUid) {
        val intruder = target.resolve(playerList) ?: return npc.defaultMode()
        opPlayer2(intruder, interactions)
    }

    private fun summon(intruder: Player, seenAt: CoordGrid): List<Npc> {
        // UNVERIFIED: the distance (every recorded call fits a meeting point 5 to 7 tiles off)
        val meetingPoint = freeTile(seenAt, NEAREST, FARTHEST) ?: return emptyList()
        val company = listOf(random.pick(LEADERS)) + List(random.of(COMPANY)) { MONKEY_GUARD }
        return company.mapNotNull { type ->
            val guard = Npc(type, freeTile(meetingPoint, 0, 1) ?: return@mapNotNull null)
            npcRepo.add(guard, GUARD_TICKS + 1)
            puff(guard, intruder)
            guard
        }
    }

    private fun freeTile(around: CoordGrid, nearest: Int, farthest: Int): CoordGrid? {
        val width = 2 * farthest + 1
        return Bounds(around.translate(-farthest, -farthest), width, width).shuffled().firstOrNull {
            around.chebyshevDistance(it) >= nearest &&
                collision[it] and CollisionFlag.BLOCK_NPCS == 0 &&
                rayCast.hasLineOfWalk(around, it)
        }
    }

    private fun puff(guard: Npc, intruder: Player) {
        worldRepo.spotanimMap(puff, guard.coords, PUFF_HEIGHT)
        intruder.soundSynth("synth.smokepuff")
    }

    private suspend fun StandardNpcAccess.reach(target: Player) {
        when {
            target.knockedOut -> {
                puff(npc, target)
                npcRepo.del(npc, Int.MAX_VALUE)
            }
            npc.type.isType(MONKEY_GUARD) ->
                eventBus.publish(this, AiPlayerDefaultEvents.Op2(target))
            else -> {
                target.clearQueue(BLOW)
                target.strongQueue(BLOW, 1)
            }
        }
    }

    private suspend fun ProtectedAccess.knockOut() {
        loseGrip()
        clearQueue(BLOW)
        resetAnim()
        anim("seq.human_death")
        delay(FALL_TICKS)
        carryToMarimCell(blackAfter = BLACK_TICKS)
        walkTrigger(RISE_ON_WALKING)
        val seen = mapClock + FADE_IN_TICKS
        try {
            objbox("obj.steel_scimitar", "You are knocked unconscious<br>by a blow to the head!")
        } finally {
            if (mapClock < seen) closeFadeOverlay(seen - mapClock) else closeFadeOverlayNow()
        }
    }

    private class Call(val intruder: PlayerUid, val seenAt: CoordGrid)

    private companion object {
        val LEADERS =
            listOf("npc.mm_duke", "npc.mm_oipuis", "npc.mm_uyoro", "npc.mm_ouhai", "npc.mm_uodai")
        const val COMPANY = 3
        const val GUARD_TICKS = 50
        const val CALL_TICKS = 7
        const val SET_ON_TICKS = 2
        const val HOUSE_RANGE = 8
        const val AUNT_RANGE = 4
        const val NEAREST = 5
        const val FARTHEST = 7
        const val PUFF_HEIGHT = 50
        const val FALL_TICKS = 3
        const val BLACK_TICKS = 3
        const val FADE_IN_TICKS = 2
    }
}
