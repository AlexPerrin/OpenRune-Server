package org.rsmod.api.specials.scripts

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import kotlin.math.min
import org.rsmod.api.config.constants
import org.rsmod.api.death.PlayerDeathCleanupHook
import org.rsmod.api.player.specRegenInterval
import org.rsmod.api.player.startRegenTimers
import org.rsmod.api.player.startSpecRegenTimer
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.api.player.vars.intVarp
import org.rsmod.api.script.onPlayerEquip
import org.rsmod.api.script.onPlayerLogin
import org.rsmod.api.script.onPlayerSoftTimer
import org.rsmod.api.script.onPlayerUnequip
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

public class SpecialEnergyScript() : PluginScript(), PlayerDeathCleanupHook {
    private val Player.newAccount by boolVarBit("varbit.new_player_account")
    private var Player.specialAttackEnergy by intVarp("varp.sa_energy")

    override fun ScriptContext.startup() {
        val lightbearerId = LIGHTBEARER.asRSCM(RSCMType.OBJ)
        onPlayerLogin { player.initRegenTimers() }
        onPlayerSoftTimer(REGEN_TIMER) { player.specRegen() }
        onPlayerEquip {
            if (item.id == lightbearerId) {
                val remaining = player.softTimerMap.remainingCycles(REGEN_TIMER, player.currentMapClock)
                if (remaining > player.specRegenInterval) {
                    player.startSpecRegenTimer()
                }
            }
        }
        onPlayerUnequip {
            if (item.id == lightbearerId) {
                player.startSpecRegenTimer()
            }
        }
    }

    override fun cleanup(player: Player) {
        player.startSpecRegenTimer()
    }

    private fun Player.initRegenTimers() {
        if (newAccount) {
            specialAttackEnergy = constants.sa_max_energy
        }
        startRegenTimers()
    }

    private fun Player.specRegen() {
        val increased = min(constants.sa_max_energy, specialAttackEnergy + 100)
        if (increased > specialAttackEnergy) {
            specialAttackEnergy = increased
        }
        startSpecRegenTimer()
    }

    private companion object {
        const val REGEN_TIMER = "timer.spec_regen"
        const val LIGHTBEARER = "obj.lightbearer"
    }
}
