package org.rsmod.api.player

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.api.config.constants
import org.rsmod.api.player.output.runClientScript
import org.rsmod.api.player.vars.intVarp
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.isType

private const val HEALTH_REGEN_TIMER = "timer.health_regen"
private const val SPEC_REGEN_TIMER = "timer.spec_regen"
private const val HITPOINTS_CAPE_REGEN_TIMER = "timer.hitpoints_cape_regen"

private var Player.specialEnergy by intVarp("varp.sa_energy")

public val Player.specRegenInterval: Int
    get() =
        if (ring.isType("obj.lightbearer")) {
            constants.spec_regen_interval / 2
        } else {
            constants.spec_regen_interval
        }

public fun Player.startHealthRegenTimer(interval: Int = constants.health_regen_interval) {
    softTimer(HEALTH_REGEN_TIMER, interval)
    runClientScript(
        "clientscript.[clientscript,health_regen_timer]".asRSCM(RSCMType.CLIENTSCRIPT),
        interval,
        currentMapClock,
    )
}

public fun Player.startSpecRegenTimer() {
    val interval = specRegenInterval
    softTimer(SPEC_REGEN_TIMER, interval)
    runClientScript(
        "clientscript.[clientscript,spec_regen_timer]".asRSCM(RSCMType.CLIENTSCRIPT),
        interval,
        currentMapClock,
    )
}

public fun Player.startHitpointsCapeRegenTimer() {
    softTimer(HITPOINTS_CAPE_REGEN_TIMER, constants.health_regen_interval)
    runClientScript(
        "clientscript.[clientscript,hitpoints_cape_regen_timer]".asRSCM(RSCMType.CLIENTSCRIPT),
        constants.health_regen_interval,
        currentMapClock,
    )
}

public fun Player.resumeHitpointsCapeRegenTimer() {
    val remaining = softTimerMap.remainingCycles(HITPOINTS_CAPE_REGEN_TIMER, currentMapClock)
    if (remaining == 0) {
        startHitpointsCapeRegenTimer()
        return
    }
    runClientScript(
        "clientscript.[clientscript,hitpoints_cape_regen_timer_equip]"
            .asRSCM(RSCMType.CLIENTSCRIPT),
        constants.health_regen_interval,
    )
}

public fun Player.restoreSpecialEnergy(energy: Int) {
    specialEnergy = (specialEnergy + energy).coerceAtMost(constants.sa_max_energy)
    if (specialEnergy == constants.sa_max_energy) {
        clearSoftTimer(SPEC_REGEN_TIMER)
    }
}
