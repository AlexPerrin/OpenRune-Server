package org.rsmod.api.stats.plugin

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.util.Wearpos
import org.rsmod.api.config.constants
import org.rsmod.api.player.hands
import org.rsmod.api.player.healthRegenInterval
import org.rsmod.api.player.output.runClientScript
import org.rsmod.api.player.rapidHeal
import org.rsmod.api.player.resumeHitpointsCapeRegenTimer
import org.rsmod.api.player.startHealthRegenTimer
import org.rsmod.api.player.startHitpointsCapeRegenTimer
import org.rsmod.api.player.stat.StatBoostDecayPrevention
import org.rsmod.api.player.stat.baseHitpointsLvl
import org.rsmod.api.player.stat.hitpoints
import org.rsmod.api.player.stat.stat
import org.rsmod.api.player.stat.statAdd
import org.rsmod.api.player.stat.statBase
import org.rsmod.api.player.stat.statHeal
import org.rsmod.api.player.stat.statSub
import org.rsmod.api.player.vars.intVarp
import org.rsmod.api.player.wearsHitpointsCape
import org.rsmod.api.script.onPlayerEquip
import org.rsmod.api.script.onPlayerLogin
import org.rsmod.api.script.onPlayerSoftTimer
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.isType
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

public class StatRegenScript : PluginScript() {
    override fun ScriptContext.startup() {
        onPlayerLogin { player.initRegenTimers() }

        onPlayerSoftTimer("timer.stat_boost_restore") { player.decayBoostedStats(combatStats) }
        onPlayerSoftTimer("timer.stat_regen") {
            player.advanceStatCycles()
            player.sendRestoreTimers()
        }
        onPlayerSoftTimer("timer.health_regen") {
            player.healthRegen()
            player.startHealthRegenTimer(player.healthRegenInterval)
        }

        onPlayerEquip {
            if (wearpos == Wearpos.Back && player.wearsHitpointsCape) {
                player.resumeHitpointsCapeRegenTimer()
            }
        }
        onPlayerSoftTimer("timer.hitpoints_cape_regen") { player.hitpointsCapeRegen() }

        onPlayerSoftTimer("timer.rapidrestore_regen") { player.statRegen() }
    }

    private fun Player.initRegenTimers() {
        softTimer("timer.stat_boost_restore", constants.stat_boost_restore_interval)
        softTimer("timer.stat_regen", STAT_CYCLE_SEGMENT)
        sendRestoreTimers()
    }

    private fun Player.hitpointsCapeRegen() {
        if (!wearsHitpointsCape) {
            clearSoftTimer("timer.hitpoints_cape_regen")
            return
        }
        if (!rapidHeal) {
            healthRegen()
        }
        startHitpointsCapeRegenTimer()
    }

    private fun Player.sendRestoreTimers() {
        runClientScript(
            "clientscript.[clientscript,script4517]".asRSCM(RSCMType.CLIENTSCRIPT),
            0,
            constants.stat_regen_interval,
            constants.stat_regen_interval - statRegenElapsed,
        )
        runClientScript(
            "clientscript.[clientscript,script4518]".asRSCM(RSCMType.CLIENTSCRIPT),
            statBoostInterval,
            statBoostInterval - statBoostElapsed,
        )
    }

    private fun Player.healthRegen() {
        if (hitpoints >= baseHitpointsLvl) {
            return
        }
        val amount = if (hands.isType("obj.jewl_bracelet_regen")) 2 else 1
        statHeal("stat.hitpoints", constant = amount, percent = 0)
    }
}

internal fun statNames(): List<String> =
    ServerCacheManager.getStats().values.map { RSCM.getReverseMapping(RSCMType.STAT, it.id) }

private const val STAT_CYCLE_SEGMENT = 25
private const val STAT_BOOST_PRESERVE_INTERVAL = 150

private val regenStats by lazy { statNames().filter(StatDecayRules::regenerates) }
internal val combatStats: List<String> by lazy { statNames().filter(StatDecayRules::combatBoostDecays) }
private val skillStats by lazy { statNames().filter(StatDecayRules::skillBoostDecays) }

private var Player.statRegenElapsed by intVarp("varp.stat_regen_elapsed")
internal var Player.statBoostElapsed: Int by intVarp("varp.stat_boost_elapsed")

internal val Player.statBoostInterval: Int
    get() {
        val preserved =
            vars["varbit.prayer_preserve"] != 0 && "queue.preserve_activation" !in queueList
        return if (preserved) {
            STAT_BOOST_PRESERVE_INTERVAL
        } else {
            constants.stat_boost_restore_interval
        }
    }

internal fun Player.advanceStatCycles() {
    statRegenElapsed += STAT_CYCLE_SEGMENT
    if (statRegenElapsed >= constants.stat_regen_interval) {
        statRegenElapsed = 0
        statRegen()
    }

    if (regenStats.none { stat(it) > statBase(it) }) {
        statBoostElapsed = 0
        return
    }
    statBoostElapsed += STAT_CYCLE_SEGMENT
    if (statBoostElapsed >= statBoostInterval) {
        statBoostElapsed = 0
        decayBoostedStats(skillStats)
    }
}

private fun Player.statRegen() {
    for (statInternal in regenStats) {
        val base = statBase(statInternal)
        val current = stat(statInternal)
        if (current < base) {
            statAdd(statInternal, constant = 1, percent = 0)
        }
    }
}

internal fun Player.decayBoostedStats(stats: List<String>) {
    for (statInternal in stats) {
        val base = statBase(statInternal)
        val current = stat(statInternal)
        if (current > base && !StatBoostDecayPrevention.prevents(player = this, stat = statInternal)) {
            statSub(statInternal, constant = 1, percent = 0)
        }
    }
}

internal object StatDecayRules {
    fun regenerates(stat: String): Boolean = stat != PRAYER && stat != HITPOINTS

    fun combatBoostDecays(stat: String): Boolean = stat in combat

    fun skillBoostDecays(stat: String): Boolean = stat != PRAYER && stat !in combat

    private const val PRAYER = "stat.prayer"
    private const val HITPOINTS = "stat.hitpoints"

    private val combat =
        setOf(
            HITPOINTS,
            "stat.attack",
            "stat.strength",
            "stat.defence",
            "stat.ranged",
            "stat.magic",
        )
}
