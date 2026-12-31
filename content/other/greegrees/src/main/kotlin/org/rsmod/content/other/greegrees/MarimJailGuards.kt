package org.rsmod.content.other.greegrees

import dev.openrune.types.NpcMode
import dev.openrune.types.hunt.HuntVis
import jakarta.inject.Inject
import kotlin.math.sign
import org.rsmod.annotations.InternalApi
import org.rsmod.api.config.constants
import org.rsmod.api.hunt.Hunt
import org.rsmod.api.npc.access.StandardNpcAccess
import org.rsmod.api.npc.vars.intVarn
import org.rsmod.api.player.hit.takeInstantHit
import org.rsmod.api.player.hook.TeleportType
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.protect.ProtectedAccessLauncher
import org.rsmod.api.player.stat.hitpoints
import org.rsmod.api.route.RayCastValidator
import org.rsmod.api.script.onAiTimer
import org.rsmod.api.script.onNpcQueueWithArgs
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.game.entity.player.PlayerUid
import org.rsmod.game.hit.HitType
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext
import org.rsmod.routefinder.collision.CollisionFlagMap

private var Npc.legEnd: Int by intVarn("varn.marim_guard_leg_end")

class MarimJailGuards
@Inject
internal constructor(
    private val hunt: Hunt,
    private val tolerance: ApeAtollTolerance,
    private val playerList: PlayerList,
    private val collision: CollisionFlagMap,
    private val rayCast: RayCastValidator,
    private val launcher: ProtectedAccessLauncher,
) : PluginScript() {
    override fun ScriptContext.startup() {
        for (guard in GUARDS) onAiTimer(guard) { npc.keepGuard() }
        onNpcQueueWithArgs<PlayerUid>(PUNCH) { punch(it.args) }
    }

    private fun Npc.keepGuard() {
        if (mode == NpcMode.Patrol) patrol() else if (!isCellPatrolled()) startPatrol()
        if (currentMapClock % LOOK_TICKS == 0 && currentMapClock >= actionDelay) lookAround()
    }

    private fun Npc.isCellPatrolled(): Boolean =
        hunt.findNpcs(spawnCoords, JAIL_RANGE, HuntVis.Off).any { guard ->
            guard.mode == NpcMode.Patrol && GUARDS.any(guard::isType)
        }

    private fun Npc.startPatrol() {
        mode = NpcMode.Patrol
        patrolWaypointIndex = 0
        patrolPauseCycles = 0
        patrolIdleCycles = -1
        legEnd = currentMapClock + LEG_TICKS
    }

    private fun Npc.patrol() {
        val route = type.patrol ?: return
        val waypoint = route[patrolWaypointIndex].destination
        val stop = CoordGrid(waypoint.x, waypoint.z, waypoint.level)
        when {
            coords != stop -> if (currentMapClock >= legEnd) teleport(collision, stop)
            patrolWaypointIndex == route.lastIndex -> {
                defaultMode()
                // UNVERIFIED: he heads for his own spot (seen of Trefaji, not always of Aberab)
                walk(spawnCoords)
            }
            else -> legEnd = currentMapClock + LEG_TICKS
        }
    }

    private fun Npc.lookAround() {
        val intruder =
            hunt.findPlayers(coords, REACH, HuntVis.Off).firstOrNull {
                !tolerance.isTolerant(this, it)
            } ?: return
        actionDelay = currentMapClock + PUNCH_TICKS
        faceSquare(intruder.coords)
        // UNVERIFIED: whoever is busy is swung at and missed (seen once)
        if (intruder.isAccessProtected) anim(PUNCH_SEQ) else queue(PUNCH, NEXT_TICK, intruder.uid)
    }

    private fun StandardNpcAccess.punch(target: PlayerUid) {
        anim(PUNCH_SEQ)
        val intruder = target.resolve(playerList) ?: return
        val guard = npc
        launcher.launch(intruder) { throwBack(guard) }
    }

    @OptIn(InternalApi::class)
    private suspend fun ProtectedAccess.throwBack(guard: Npc) {
        ifClose()
        loseGrip()
        anim("seq.human_mm_flyback", delay = FLYBACK_DELAY)
        soundSynth("synth.gorilla_bigpunch")
        // UNVERIFIED: the range (24 punches recorded; the wiki has up to 20)
        val damage = random.of(MIN_DAMAGE, MAX_DAMAGE)
        player.takeInstantHit(guard, HitType.Typeless, damage, { processQueuedHit(it) })
        flyBack(guard)
        if (player.hitpoints == 0) {
            player.knockedOut = false
            return
        }
        delay(1)
        carryToMarimCell()
        closeFadeOverlayNow()
    }

    private fun ProtectedAccess.flyBack(guard: Npc) {
        val centre = guard.coords.translate(guard.size / 2, guard.size / 2)
        val dx = (coords.x - centre.x).sign
        val dz = (coords.z - centre.z).sign
        val start = coords
        val landing =
            (1..MAX_FLIGHT)
                .map { start.translate(dx * it, dz * it) }
                .takeWhile { rayCast.hasLineOfWalk(it, start) }
                .lastOrNull() ?: return
        val facing =
            when {
                dx < 0 -> constants.em_face_east
                dx > 0 -> constants.em_face_west
                dz < 0 -> constants.em_face_north
                else -> constants.em_face_south
            }
        exactMove(start, landing, FLYBACK_DELAY, LANDING_DELAY, facing, TeleportType.Exempt)
    }

    private companion object {
        val GUARDS = listOf("npc.mm_aberab", "npc.mm_trefaji")
        const val PUNCH = "queue.marim_guard_punch"
        const val PUNCH_SEQ = "seq.m_gorilla_attack"
        const val JAIL_RANGE = 15
        const val REACH = 1
        const val LOOK_TICKS = 2
        const val LEG_TICKS = 6
        const val PUNCH_TICKS = 4
        const val NEXT_TICK = 2
        const val MIN_DAMAGE = 10
        const val MAX_DAMAGE = 15
        const val FLYBACK_DELAY = 20
        const val LANDING_DELAY = 40

        // UNVERIFIED: no flight seen was longer, and a wall ended each
        const val MAX_FLIGHT = 5
    }
}
