package org.rsmod.content.interfaces.gameframe.script

import dev.openrune.definition.type.widget.IfEvent
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.api.player.output.runClientScript
import org.rsmod.api.player.ui.ifSetEvents
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.api.script.onIfModalButton
import org.rsmod.api.script.onIfModalDrag
import org.rsmod.api.script.onIfOpen
import org.rsmod.content.interfaces.gameframe.ACTIVE_LOADOUT
import org.rsmod.content.interfaces.gameframe.LOADOUT_INDICES
import org.rsmod.content.interfaces.gameframe.activateLoadout
import org.rsmod.content.interfaces.gameframe.clearHotkey
import org.rsmod.content.interfaces.gameframe.clearLoadout
import org.rsmod.content.interfaces.gameframe.hotkeyActions
import org.rsmod.content.interfaces.gameframe.setHotkey
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal const val HOTKEY_SETTINGS = "interface.hotkey_settings_new"

private const val ACTION_LIST = "component.hotkey_settings_new:action_list_container"
private const val LOADOUT_LIST = "component.hotkey_settings_new:dropdown_loadouts_content"
private const val MAKE_ACTIVE = "component.hotkey_settings_new:btn_make_active"
private const val CLEAR_LOADOUT = "component.hotkey_settings_new:btn_clear_loadout"

private val SLOTS =
    listOf(
        "component.hotkey_settings_new:slot1_clickzone",
        "component.hotkey_settings_new:slot2_clickzone",
        "component.hotkey_settings_new:slot3_clickzone",
        "component.hotkey_settings_new:slot4_clickzone",
        "component.hotkey_settings_new:slot5_clickzone",
    )

private val SLOT_CLEARS =
    listOf(
        "component.hotkey_settings_new:slot1_clear_clickzone",
        "component.hotkey_settings_new:slot2_clear_clickzone",
        "component.hotkey_settings_new:slot3_clear_clickzone",
        "component.hotkey_settings_new:slot4_clear_clickzone",
        "component.hotkey_settings_new:slot5_clear_clickzone",
    )

private const val INIT_SCRIPT = "clientscript.[clientscript,hotkey_settings_new_init]"
private const val DRAW_SLOTS_SCRIPT = "clientscript.[clientscript,script2117]"

private const val ACTION_ROW_COMSUBS = 8
private const val ACTION_ROW_DRAG_COMSUB = 3

private var Player.viewedLoadout by intVarBit("varbit.osm_hotkey_settings_loadout_viewed")

class MobileHotkeySettingsScript : PluginScript() {
    private val actions by lazy { hotkeyActions() }

    override fun ScriptContext.startup() {
        onIfOpen(HOTKEY_SETTINGS) { player.onSettingsOpen() }

        onIfModalButton(LOADOUT_LIST) { player.viewedLoadout = loadoutOf(it.comsub) }
        onIfModalButton(MAKE_ACTIVE) { player.activateLoadout(player.viewedLoadout) }
        onIfModalButton(CLEAR_LOADOUT) {
            player.clearLoadout(player.viewedLoadout)
            player.drawSlots()
        }
        SLOT_CLEARS.forEachIndexed { slot, component ->
            onIfModalButton(component) {
                player.clearHotkey(player.viewedLoadout, slot)
                player.drawSlots()
            }
        }
        SLOTS.forEachIndexed { slot, component ->
            onIfModalDrag(ACTION_LIST, component) {
                val row = (it.selectedSlot ?: return@onIfModalDrag) / ACTION_ROW_COMSUBS
                player.setHotkey(player.viewedLoadout, slot, actions[row])
            }
        }
    }

    private fun Player.onSettingsOpen() {
        viewedLoadout = ACTIVE_LOADOUT
        for (row in actions.indices) {
            val comsub = row * ACTION_ROW_COMSUBS + ACTION_ROW_DRAG_COMSUB
            ifSetEvents(ACTION_LIST, comsub..comsub, IfEvent.Depth1, IfEvent.DragTarget)
        }
        for (slot in SLOTS) {
            ifSetEvents(slot, -1..-1, IfEvent.DragTarget)
        }
        for (button in SLOT_CLEARS + MAKE_ACTIVE + CLEAR_LOADOUT) {
            ifSetEvents(button, -1..-1, IfEvent.Op1)
        }
        for (loadout in LOADOUT_INDICES) {
            val comsub = comsubOf(loadout)
            ifSetEvents(LOADOUT_LIST, comsub..comsub, IfEvent.Op1)
        }
        runClientScript(INIT_SCRIPT.asRSCM(RSCMType.CLIENTSCRIPT))
    }

    private fun Player.drawSlots() {
        runClientScript(DRAW_SLOTS_SCRIPT.asRSCM(RSCMType.CLIENTSCRIPT))
    }

    private fun comsubOf(loadout: Int) = 1 + loadout * 2

    private fun loadoutOf(comsub: Int) = (comsub - 1) / 2
}
