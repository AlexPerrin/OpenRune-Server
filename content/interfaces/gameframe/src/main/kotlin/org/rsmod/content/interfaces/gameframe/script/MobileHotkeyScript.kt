package org.rsmod.content.interfaces.gameframe.script

import dev.openrune.ServerCacheManager
import dev.openrune.definition.type.widget.IfEvent
import dev.openrune.types.aconverted.interf.IfButtonOp
import jakarta.inject.Inject
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.ui.IfOverlayButton
import org.rsmod.api.player.ui.ifOpenMainModal
import org.rsmod.api.player.ui.ifSetEvents
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.api.script.onIfOverlayButton
import org.rsmod.api.script.onPlayerInit
import org.rsmod.content.interfaces.gameframe.activateLoadout
import org.rsmod.content.interfaces.gameframe.hotkeyOrb
import org.rsmod.content.interfaces.gameframe.pressHotkey
import org.rsmod.events.EventBus
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

private const val MASTER_TOGGLE = "component.osm_hotkeys:master_toggle"

private val HOTKEYS =
    listOf(
        "component.osm_hotkeys:hotkey0",
        "component.osm_hotkeys:hotkey1",
        "component.osm_hotkeys:hotkey2",
        "component.osm_hotkeys:hotkey3",
        "component.osm_hotkeys:hotkey4",
    )

private var Player.hotkeysLocked by boolVarBit("varbit.osm_hotkey_accordion_locked")

class MobileHotkeyScript @Inject constructor(private val eventBus: EventBus) : PluginScript() {
    override fun ScriptContext.startup() {
        onPlayerInit { player.enableHotkeyOps() }

        onIfOverlayButton(MASTER_TOGGLE) {
            when (it.op) {
                IfButtonOp.Op2 -> player.ifOpenMainModal(HOTKEY_SETTINGS, eventBus)
                IfButtonOp.Op3 -> player.activateLoadout(1)
                IfButtonOp.Op4 -> player.activateLoadout(2)
                IfButtonOp.Op5 -> player.activateLoadout(3)
                IfButtonOp.Op6 -> player.hotkeysLocked = !player.hotkeysLocked
                else -> {}
            }
        }
        HOTKEYS.forEachIndexed { slot, hotkey ->
            onIfOverlayButton(hotkey) { pressHotkey(slot, it.op) }
        }
    }

    private suspend fun ProtectedAccess.pressHotkey(slot: Int, op: IfButtonOp) {
        val orb = player.hotkeyOrb(slot, op)
        if (orb == null) {
            player.pressHotkey(slot, showHide = op == IfButtonOp.Op2)
            return
        }
        val button = IfOverlayButton(ServerCacheManager.fromComponent(orb), -1, null, op)
        eventBus.publish(this, button)
    }

    private fun Player.enableHotkeyOps() {
        if (!ui.clientPlatform.isMobile) {
            return
        }
        ifSetEvents(
            MASTER_TOGGLE,
            -1..-1,
            IfEvent.Op2,
            IfEvent.Op3,
            IfEvent.Op4,
            IfEvent.Op5,
            IfEvent.Op6,
        )
        for (hotkey in HOTKEYS) {
            ifSetEvents(hotkey, -1..-1, IfEvent.Op1, IfEvent.Op2)
        }
    }
}
