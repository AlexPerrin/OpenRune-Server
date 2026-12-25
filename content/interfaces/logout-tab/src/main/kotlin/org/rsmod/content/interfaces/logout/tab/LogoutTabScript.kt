package org.rsmod.content.interfaces.logout.tab

import dev.openrune.ServerCacheManager
import dev.openrune.definition.type.widget.IfEvent
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.aconverted.interf.IfButtonOp
import dev.or2.central.db.repositories.WorldFlag
import dev.or2.sql.OpenRuneSql
import jakarta.inject.Inject
import org.rsmod.api.db.jdbc.GameDatabase
import org.rsmod.api.player.input.DialogInput
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.protect.ProtectedAccessLauncher
import org.rsmod.api.player.ui.ifClose
import org.rsmod.api.player.ui.ifCloseSub
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.script.onEvent
import org.rsmod.api.script.onIfClose
import org.rsmod.api.script.onIfModalButton
import org.rsmod.api.script.onIfOverlayButton
import org.rsmod.api.server.config.ServerConfig
import org.rsmod.events.EventBus
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.player.WorldTransfer
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class LogoutTabScript
@Inject
constructor(
    private val eventBus: EventBus,
    private val protectedAccess: ProtectedAccessLauncher,
    private val database: GameDatabase,
    private val config: ServerConfig,
) : PluginScript() {
    override fun ScriptContext.startup() {
        onIfOverlayButton("component.logout:logout") { player.requestLogout() }
        onIfOverlayButton("component.logout:world_switcher") { openWorldSwitcher() }
        onIfOverlayButton("component.worldswitcher:close") { closeWorldSwitcher() }
        onIfOverlayButton("component.worldswitcher:logout") { player.requestLogout() }
        onIfOverlayButton("component.worldswitcher:buttons") { worldOp(it.op, it.comsub) }
        onIfOverlayButton("component.worldswitcher:options") { openOptions() }
        onIfOverlayButton("component.worldswitcher:favourite_1") {
            favouriteOp(it.op, FAVOURITE_1)
        }
        onIfOverlayButton("component.worldswitcher:favourite_2") {
            favouriteOp(it.op, FAVOURITE_2)
        }
        onIfModalButton("component.worldswitcher_options:buttons") { worldOp(it.op, it.comsub) }
        onIfModalButton("component.worldswitcher_options:favourite_1") {
            favouriteOp(it.op, FAVOURITE_1)
        }
        onIfModalButton("component.worldswitcher_options:favourite_2") {
            favouriteOp(it.op, FAVOURITE_2)
        }
        onIfModalButton("component.worldswitcher_options:filter_member") {
            openFilter(FILTER_MEMBER)
        }
        onIfModalButton("component.worldswitcher_options:filter_country") {
            openFilter(FILTER_COUNTRY)
        }
        onIfModalButton("component.worldswitcher_options:filter_theme") {
            openFilter(FILTER_THEME)
        }
        onIfOverlayButton("component.worldswitcher_filter:options") { toggleFilter(it.comsub) }
        onIfClose("interface.worldswitcher_options") { closeOptions(player) }
        onEvent<DialogInput> { closeFilter(player) }
    }

    private fun Player.requestLogout() {
        ifClose(eventBus)
        protectedAccess.launch(this) {
            if (isBusy2 && mapClock > preventLogoutUntil) {
                playerWalk(coords)
            }
            logOut()
        }
    }

    private fun ProtectedAccess.openWorldSwitcher() {
        runClientScript(SIDEBUTTON_SWITCH.asRSCM(RSCMType.CLIENTSCRIPT), LOGOUT_TAB)
        ifOpenOverlay("interface.worldswitcher", "component.toplevel_osrs_stretch:side10")
        ifSetEvents("component.toplevel_osrs_stretch:stone10", -1..-1, IfEvent.Op1)
        ifSetEvents("component.worldswitcher:buttons", 0..600, IfEvent.Op1, IfEvent.Op2)
    }

    private fun ProtectedAccess.closeWorldSwitcher() {
        ifOpenOverlay("interface.logout", "component.toplevel_osrs_stretch:side10")
        ifSetEvents("component.toplevel_osrs_stretch:stone10", -1..-1, IfEvent.Op1)
    }

    private fun ProtectedAccess.worldOp(op: IfButtonOp, world: Int) {
        when (op) {
            IfButtonOp.Op1 -> switchWorld(world)
            IfButtonOp.Op2 -> addFavourite(world)
            else -> {}
        }
    }

    private fun ProtectedAccess.openOptions() {
        vars[OPTIONS_OPEN] = 1
        ifOpenMainModal("interface.worldswitcher_options", transparency = MODAL_TRANSPARENCY)
        ifSetEvents("component.worldswitcher_options:buttons", 0..600, IfEvent.Op1, IfEvent.Op2)
    }

    private fun closeOptions(player: Player) {
        VarPlayerIntMapSetter.set(player, FILTER_OPEN, 0)
        VarPlayerIntMapSetter.set(player, OPTIONS_OPEN, 0)
    }

    private fun ProtectedAccess.openFilter(page: Int) {
        vars[FILTER_OPEN] = page
        ifOpenOverlay("interface.worldswitcher_filter", "component.worldswitcher_options:popup")
        val rows = 0..(filterRows(page).keys.maxOrNull() ?: 0)
        ifSetEvents("component.worldswitcher_filter:options", rows, IfEvent.Op1)
    }

    private fun closeFilter(player: Player) {
        if (player.ui.containsOverlay("interface.worldswitcher_filter")) {
            player.ifCloseSub("interface.worldswitcher_filter", eventBus)
        }
    }

    private fun ProtectedAccess.toggleFilter(row: Int) {
        val page = vars[FILTER_OPEN]
        val varbit = FILTER_VARBITS[page] ?: return
        val struct = filterRows(page)[row]?.let(ServerCacheManager::getStruct) ?: return
        val bit = struct.params?.get(FILTER_BIT.asRSCM(RSCMType.PARAM)) as? Int ?: return
        vars[varbit] = vars[varbit] xor (1 shl bit)
    }

    private fun filterRows(page: Int): Map<Int, Int> {
        val pages = ServerCacheManager.getEnum(FILTER_PAGES.asRSCM(RSCMType.ENUM))
        val rows = (pages?.values?.get(page) as? Number)?.toInt() ?: return emptyMap()
        val enum = ServerCacheManager.getEnum(rows) ?: return emptyMap()
        return enum.values.entries.associate { (key, struct) ->
            (key as Number).toInt() to (struct as Number).toInt()
        }
    }

    private fun ProtectedAccess.addFavourite(world: Int) {
        if (vars[FAVOURITE_1] == world || vars[FAVOURITE_2] == world) {
            return
        }
        val free = FAVOURITES.firstOrNull { vars[it] == 0 } ?: return
        if (findWorld(world) != null) {
            vars[free] = world
        }
    }

    private fun ProtectedAccess.favouriteOp(op: IfButtonOp, varbit: String) {
        val world = vars[varbit]
        when {
            world == 0 -> return
            op == IfButtonOp.Op1 -> switchWorld(world)
            op == IfButtonOp.Op2 -> vars[varbit] = 0
        }
    }

    private fun ProtectedAccess.switchWorld(world: Int) {
        if (mapClock - player.vars["varp.lastcombat"] < SWITCH_COMBAT_DELAY) {
            mes("You cannot switch worlds so soon after combat.")
            return
        }
        if (world == config.world) {
            return
        }
        player.worldTransfer = findWorld(world) ?: return
        player.requestLogout()
    }

    private fun findWorld(world: Int): WorldTransfer? =
        database.withTransactionBlocking { connection ->
            connection.prepareStatement(OpenRuneSql.text("central/world/find_all_for_list.sql")).use {
                it.executeQuery().use { rows ->
                    var found: WorldTransfer? = null
                    while (found == null && rows.next()) {
                        if (rows.getInt("world_id") == world) {
                            val flags = WorldFlag.maskFromCsv(rows.getString("flags") ?: "")
                            found = WorldTransfer(rows.getString("host"), world, flags)
                        }
                    }
                    found
                }
            }
        }

    private companion object {
        const val SIDEBUTTON_SWITCH = "clientscript.[clientscript,toplevel_sidebutton_switch]"
        const val LOGOUT_TAB = 10
        const val SWITCH_COMBAT_DELAY = 20
        const val MODAL_TRANSPARENCY = -2
        const val OPTIONS_OPEN = "varbit.worldswitcher_optionsopen"
        const val FILTER_OPEN = "varbit.worldswitcher_filteropen"
        const val FAVOURITE_1 = "varbit.worldswitcher_favourite_1"
        const val FAVOURITE_2 = "varbit.worldswitcher_favourite_2"
        const val FILTER_PAGES = "enum.worldswitcher_filter_pages"
        const val FILTER_BIT = "param.worldswitcher_filter_bit"
        const val FILTER_MEMBER = 1
        const val FILTER_COUNTRY = 2
        const val FILTER_THEME = 3
        val FAVOURITES = listOf(FAVOURITE_1, FAVOURITE_2)
        val FILTER_VARBITS =
            mapOf(
                FILTER_MEMBER to "varbit.worldswitcher_filter_member",
                FILTER_COUNTRY to "varbit.worldswitcher_filter_country",
                FILTER_THEME to "varbit.worldswitcher_filter_theme",
            )
    }
}
