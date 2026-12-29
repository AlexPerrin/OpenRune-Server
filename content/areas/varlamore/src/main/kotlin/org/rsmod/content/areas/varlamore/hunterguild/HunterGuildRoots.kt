package org.rsmod.content.areas.varlamore.hunterguild

import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpLoc1
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class HunterGuildRoots : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1("loc.hg_cavekit_roots01_bottom01") { takeLog() }
    }

    private fun ProtectedAccess.takeLog() {
        if (KNIVES.none { it in inv || it in worn }) {
            // UNVERIFIED: the line without a knife (the wiki only says that one is needed).
            mes("You need a knife to take logs from the roots.")
            return
        }
        if (invTotal(inv, LOGS) >= MAX_LOGS) {
            mes("You already have some logs. Taking more could risk the stability of the cavern.")
            return
        }
        if (invAdd(inv, LOGS).failure) {
            // UNVERIFIED: the line with a full inventory (the usual one elsewhere).
            mes("You don't have enough inventory space.")
            return
        }
        mes("You manage to ease some logs off the roots.")
    }

    private companion object {
        const val LOGS = "obj.logs"
        const val MAX_LOGS = 3
        val KNIVES = listOf("obj.knife", "obj.fletching_knife")
    }
}
