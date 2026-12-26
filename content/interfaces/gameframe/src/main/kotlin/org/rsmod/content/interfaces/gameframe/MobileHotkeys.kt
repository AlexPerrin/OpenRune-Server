package org.rsmod.content.interfaces.gameframe

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.aconverted.interf.IfButtonOp
import dev.openrune.types.enums.enum
import dev.openrune.types.varp.baseVar
import dev.openrune.types.varp.bits
import org.rsmod.api.player.output.runClientScript
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.api.player.vars.boolVarp
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.game.entity.Player
import org.rsmod.utils.bits.withBits

internal const val ACTIVE_LOADOUT = 0

private const val EMPTY_SLOT = 0
private const val ACTION_TAP_TO_DROP = 1
private const val ACTION_SINGLE_TAP = 2
private const val ACTION_TILE_HIGHLIGHTS = 3
private const val ACTION_WALK = 4
private const val ACTION_INTERACTIONS = 5
private const val ACTION_CURE_POISON = 20
private const val ACTION_QUICK_PRAYERS = 21
private const val ACTION_RUN = 22
private const val ACTION_SPECIAL_ATTACK = 23
private const val ACTION_GROUND_ITEMS = 24
private const val ACTION_NPC_TAGS = 25

private const val TILE_HIGHLIGHT_ENABLED = "varbit.settings_mobile_tile_highlight_enabled"
private const val WALK_DISABLED = "varbit.settings_minimenu_filter_walk"
private const val INTERACTIONS_DISABLED = "varbit.settings_minimenu_filter_entity"

private const val REMOVED_SCRIPT = "clientscript.[clientscript,script7426]"

private val LOADOUTS =
    listOf(
        listOf(
            "varbit.osm_hotkey_0",
            "varbit.osm_hotkey_1",
            "varbit.osm_hotkey_2",
            "varbit.osm_hotkey_3",
            "varbit.osm_hotkey_4",
        ),
        listOf(
            "varbit.osm_hotkey_loadout1_0",
            "varbit.osm_hotkey_loadout1_1",
            "varbit.osm_hotkey_loadout1_2",
            "varbit.osm_hotkey_loadout1_3",
            "varbit.osm_hotkey_loadout1_4",
        ),
        listOf(
            "varbit.osm_hotkey_loadout2_0",
            "varbit.osm_hotkey_loadout2_1",
            "varbit.osm_hotkey_loadout2_2",
            "varbit.osm_hotkey_loadout2_3",
            "varbit.osm_hotkey_loadout2_4",
        ),
        listOf(
            "varbit.osm_hotkey_loadout3_0",
            "varbit.osm_hotkey_loadout3_1",
            "varbit.osm_hotkey_loadout3_2",
            "varbit.osm_hotkey_loadout3_3",
            "varbit.osm_hotkey_loadout3_4",
        ),
    )

internal val LOADOUT_INDICES = LOADOUTS.indices

private var Player.tileHighlightEnabled by boolVarBit(TILE_HIGHLIGHT_ENABLED)
private var Player.tileHighlightsHidden by boolVarBit("varbit.settings_mobile_tile_highlights_hidden")
private var Player.walkDisabled by boolVarBit(WALK_DISABLED)
private var Player.interactionsDisabled by boolVarBit(INTERACTIONS_DISABLED)
private var Player.tapToDrop by boolVarBit("varbit.settings_mobile_taptodrop_enabled")
private var Player.singleTap by boolVarp("varp.option_mouse")
private var Player.groundItems by boolVarBit("varbit.ground_items_enabled")
private var Player.groundItemsEdit by boolVarBit("varbit.ground_items_edit_mode_enabled_mobile")
private var Player.npcTagging by boolVarBit("varbit.option_npc_indicators_tagging_enabled")
private var Player.npcIndicators by boolVarBit("varbit.option_npc_indicators_enabled")
private var Player.npcOutline by intVarBit("varbit.option_npc_indicators_outline_enabled")
private var Player.npcTile by intVarBit("varbit.option_npc_indicators_tile")
private var Player.npcName by intVarBit("varbit.option_npc_indicators_name")

internal fun hotkeyActions(): List<Int> {
    val param = "param.osm_hotkey_action".asRSCM(RSCMType.PARAM)
    return enum<Int, Int>("osm_hotkey_actions").backing.toSortedMap().values.map { structId ->
        ServerCacheManager.getStruct(checkNotNull(structId))?.params?.get(param) as Int
    }
}

internal fun Player.setHotkey(loadout: Int, slot: Int, action: Int) = changeHotkeys {
    VarPlayerIntMapSetter.set(this, LOADOUTS[loadout][slot], action)
}

internal fun Player.clearHotkey(loadout: Int, slot: Int) = setHotkey(loadout, slot, EMPTY_SLOT)

internal fun Player.clearLoadout(loadout: Int) = changeHotkeys {
    for (slot in LOADOUTS[loadout]) {
        VarPlayerIntMapSetter.set(this, slot, EMPTY_SLOT)
    }
}

internal fun Player.activateLoadout(loadout: Int) = changeHotkeys {
    LOADOUTS[ACTIVE_LOADOUT].zip(LOADOUTS[loadout]) { active, slot ->
        VarPlayerIntMapSetter.set(this, active, vars[slot])
    }
}

internal fun Player.hotkeyOrb(slot: Int, op: IfButtonOp): String? {
    val action = vars[LOADOUTS[ACTIVE_LOADOUT][slot]]
    return when {
        action == ACTION_QUICK_PRAYERS -> "component.orbs:prayerbutton"
        op != IfButtonOp.Op1 -> null
        action == ACTION_CURE_POISON -> "component.orbs:healthbutton"
        action == ACTION_RUN -> "component.orbs:runbutton"
        action == ACTION_SPECIAL_ATTACK -> "component.orbs:specbutton"
        else -> null
    }
}

internal fun Player.pressHotkey(slot: Int, showHide: Boolean) {
    when (vars[LOADOUTS[ACTIVE_LOADOUT][slot]]) {
        ACTION_TAP_TO_DROP -> if (!showHide) tapToDrop = !tapToDrop
        ACTION_SINGLE_TAP -> if (!showHide) singleTap = !singleTap
        ACTION_TILE_HIGHLIGHTS -> if (showHide) toggleTileHighlightsHidden() else toggleTileHighlight()
        ACTION_WALK -> {
            if (walkDisabled) tileHighlightEnabled = false
            walkDisabled = !walkDisabled
        }
        ACTION_INTERACTIONS -> {
            if (interactionsDisabled) tileHighlightEnabled = false
            interactionsDisabled = !interactionsDisabled
        }
        ACTION_GROUND_ITEMS ->
            if (showHide) groundItems = !groundItems else groundItemsEdit = !groundItemsEdit
        ACTION_NPC_TAGS -> if (showHide) toggleNpcIndicators() else npcTagging = !npcTagging
    }
}

private fun Player.toggleTileHighlight() {
    tileHighlightEnabled = !tileHighlightEnabled
    if (tileHighlightEnabled) tileHighlightsHidden = false
}

private fun Player.toggleTileHighlightsHidden() {
    tileHighlightsHidden = !tileHighlightsHidden
    if (tileHighlightsHidden) tileHighlightEnabled = false
}

private fun Player.toggleNpcIndicators() {
    npcIndicators = !npcIndicators
    if (npcIndicators && npcOutline == 0 && npcTile == 0 && npcName == 0) {
        npcOutline = 1
        npcTile = 2
        npcName = 1
    }
}

private fun Player.changeHotkeys(change: () -> Unit) {
    val before = activeActions()
    change()
    for (action in (before - activeActions()).sorted()) {
        endSideEffects(action)
    }
}

private fun Player.activeActions(): Set<Int> =
    LOADOUTS[ACTIVE_LOADOUT].map { vars[it] }.filter { it != EMPTY_SLOT }.toSet()

private fun Player.endSideEffects(action: Int) {
    if (action == ACTION_WALK && !walkDisabled) return
    if (action == ACTION_INTERACTIONS && !interactionsDisabled) return
    runClientScript(REMOVED_SCRIPT.asRSCM(RSCMType.CLIENTSCRIPT), action)
    when (action) {
        ACTION_TILE_HIGHLIGHTS -> storeOffUnsent(TILE_HIGHLIGHT_ENABLED)
        ACTION_WALK -> if (!tileHighlightEnabled) storeOffUnsent(WALK_DISABLED)
        ACTION_INTERACTIONS -> if (!tileHighlightEnabled) storeOffUnsent(INTERACTIONS_DISABLED)
    }
}

private fun Player.storeOffUnsent(internal: String) {
    val varbit = checkNotNull(ServerCacheManager.getVarbit(internal))
    vars.backing[varbit.baseVar.id] = vars[varbit.baseVar].withBits(varbit.bits, 0)
}
