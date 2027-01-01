package org.rsmod.content.other.greegrees

import dev.openrune.types.hunt.HuntVis
import jakarta.inject.Inject
import org.rsmod.api.combat.commons.npc.NpcAttackHook
import org.rsmod.api.config.refs.params
import org.rsmod.api.hunt.Hunt
import org.rsmod.api.mechanics.toxins.impl.PlayerPoison
import org.rsmod.api.player.combatClearQueue
import org.rsmod.api.player.disablePrayersIndividually
import org.rsmod.api.player.hook.TeleportType
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.vars.boolVarp
import org.rsmod.api.player.vars.intVarp
import org.rsmod.api.random.GameRandom
import org.rsmod.api.repo.loc.LocRepository
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onPlayerQueue
import org.rsmod.content.quest.util.swingThrough
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.game.proj.ProjAnim
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

private const val KNOCK_OUT = "queue.ape_atoll_knock_out"

private val CELL = CoordGrid(2770, 2793)
private const val CELL_WIDTH = 7
private const val CELL_LENGTH = 2
private const val CLEAR = 255
private const val BLACK = 0
private const val FADE_CYCLES = 50
internal const val FADE_TICKS = 4
private const val SPEAK_TICKS = 11
internal const val RISE_ON_WALKING = "walktrigger.emote_cancelanim"

internal var Player.knockedOut: Boolean by boolVarp("varp.ape_atoll_knocked_out")

private var Player.captures: Int by intVarp("varp.marim_captures")

internal class RavineArcherArrows
@Inject
constructor(private val tolerance: ApeAtollTolerance, private val random: GameRandom) :
    NpcAttackHook {
    override fun onAttack(npc: Npc, target: Player) {
        if (!npc.type.isType("npc.mm_ravine_archer") || tolerance.isTolerant(npc, target)) return
        // UNVERIFIED: the odds (16 of the 128 arrows recorded up to a fall)
        if (random.of(KNOCK_OUT_ODDS) != 0) return
        val travel = npc.visType.param(params.proj_travel)
        val arrow =
            ProjAnim.fromNpcToPlayer(npc, target, travel.id, npc.visType.param(params.proj_type))
        target.strongQueue(KNOCK_OUT, arrow.durations.serverDelay)
    }

    override fun replacesAttack(npc: Npc, target: Player): Boolean = target.knockedOut

    private companion object {
        const val KNOCK_OUT_ODDS = 8
    }
}

internal fun ProtectedAccess.loseGrip() {
    stopAction()
    clearQueue(KNOCK_OUT)
    player.combatClearQueue()
    player.knockedOut = true
}

internal suspend fun ProtectedAccess.carryToMarimCell(blackAfter: Int = FADE_TICKS) {
    fadeOverlay(0, CLEAR, 0, BLACK, FADE_CYCLES)
    delay(blackAfter)
    val wakeAt = CELL.translate(random.of(CELL_WIDTH), random.of(CELL_LENGTH))
    telejump(wakeAt, TeleportType.Exempt)
    player.knockedOut = false
    player.captures++
    queue(PRISONERS_SPEAK, SPEAK_TICKS, player.captures)
    loadDelay()
    fadeOverlay(0, BLACK, 0, CLEAR, FADE_CYCLES)
}

class MarimJail
@Inject
constructor(
    private val hunt: Hunt,
    private val playerList: PlayerList,
    private val locRepo: LocRepository,
) : PluginScript() {
    override fun ScriptContext.startup() {
        onPlayerQueue(KNOCK_OUT) { knockOut() }
        onOpLoc1("loc.mm_jail_door") { pickLock(it.loc) }
    }

    private suspend fun ProtectedAccess.knockOut() {
        loseGrip()
        hunt.findNpcs(coords, ATTACKERS_RANGE, HuntVis.Off)
            .filter { it.facingTarget(playerList) == player }
            .forEach(Npc::resetMode)
        resetAnim()
        anim("seq.human_death")
        delay(FALL_TICKS)
        carryToMarimCell()
        walkTrigger(RISE_ON_WALKING)
        delay(FADE_TICKS)
        PlayerPoison.tryPoison(player, severity = ARROW_POISON)
        try {
            objbox("obj.iron_arrow_p", "You have been hit by poisoned arrows and knocked out!")
        } finally {
            wake()
        }
    }

    private fun ProtectedAccess.wake() {
        if (player.disablePrayersIndividually() > 0) soundSynth("synth.cancel_prayer")
        closeFadeOverlayNow()
    }

    private suspend fun ProtectedAccess.pickLock(door: BoundLocInfo) {
        arriveDelay()
        mes("You attempt to pick the lock.")
        delay(PICK_TICKS)
        if (!statRandom("stat.thieving", PICK_LOW, PICK_HIGH, invisibleBoost = 0)) {
            mes("You fail to pick the lock.")
            return
        }
        mes("You manage to pick the lock.")
        soundSynth("synth.locked")
        statAdvance("stat.thieving", PICK_XP)
        swingThrough(
            locRepo,
            door,
            "loc.mm_jail_door_inactive",
            "synth.iron_door_open",
            DOOR_OPEN_TICKS,
        )
    }

    private companion object {
        const val ATTACKERS_RANGE = 20
        const val FALL_TICKS = 3
        const val ARROW_POISON = 3
        const val PICK_TICKS = 3
        const val PICK_LOW = 64
        const val PICK_HIGH = 255
        const val PICK_XP = 1.5
        const val DOOR_OPEN_TICKS = 3
    }
}
