package org.rsmod.content.interfaces.xpdrops

import dev.openrune.types.aconverted.interf.IfButtonOp
import jakarta.inject.Inject
import org.rsmod.annotations.InternalApi
import org.rsmod.api.config.constants
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.protect.ProtectedAccessLauncher
import org.rsmod.api.player.ui.ifClose
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.api.script.onIfOverlayButton
import org.rsmod.api.script.onPlayerLogin
import org.rsmod.events.EventBus
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class XpDropsToggleScript
@Inject
constructor(
    private val eventBus: EventBus,
    private val protectedAccess: ProtectedAccessLauncher,
) : PluginScript() {
    override fun ScriptContext.startup() {
        for (orb in XP_DROPS_ORBS) {
            onIfOverlayButton(orb) { selectOrbOp(it.op) }
        }
        onPlayerLogin { updateXpState(player) }
    }

    private fun ProtectedAccess.selectOrbOp(op: IfButtonOp) {
        when (op) {
            IfButtonOp.Op1 -> toggleXpDrops()
            IfButtonOp.Op2 -> player.selectSetup()
            else -> error("Invalid option on the XP drops orb: $op")
        }
    }

    private fun Player.selectSetup() {
        ifClose(eventBus)
        val opened = protectedAccess.launch(this) { openXpDropsSetup() }
        if (!opened) {
            mes(constants.dm_busy)
        }
    }

    private fun ProtectedAccess.toggleXpDrops() {
        val enabled = player.xpDropsEnabled
        player.xpDropsEnabled = !enabled
        applyXpState()
    }

    private fun ProtectedAccess.applyXpState() {
        if (!player.xpDropsEnabled) {
            ifCloseSub("interface.xp_drops")
        } else {
            ifOpenOverlay("interface.xp_drops", "component.toplevel_osrs_stretch:xp_drops")
        }
    }

    @OptIn(InternalApi::class)
    fun updateXpState(player: Player) {
        protectedAccess.launchLenient(player) { applyXpState() }
    }
}

private var Player.xpDropsEnabled by boolVarBit("varbit.xpdrops_enabled")

private val XP_DROPS_ORBS =
    listOf(
        "component.orbs:xp_drops",
        "component.orbs_nomap:xp_drops",
        "component.orbs_osm:xp_drops",
        "component.orbs_osm_nomap:xp_drops",
    )
