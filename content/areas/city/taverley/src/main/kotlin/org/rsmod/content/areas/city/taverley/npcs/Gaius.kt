package org.rsmod.content.areas.city.taverley.npcs

import jakarta.inject.Inject
import org.rsmod.api.script.onOpNpc3
import org.rsmod.api.shops.Shops
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class Gaius @Inject constructor(private val shops: Shops) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc3("npc.gaius") {
            shops.open(player, it.npc, "Gaius' Two Handed Shop.", "inv.2handedshop")
        }
    }
}
