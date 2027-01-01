package org.rsmod.content.areas.city.taverley.npcs

import jakarta.inject.Inject
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc3
import org.rsmod.api.shops.Shops
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class Gaius @Inject constructor(private val shops: Shops) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.gaius") { startDialogue(it.npc) { gaius(it.npc) } }
        onOpNpc3("npc.gaius") { player.openShop(it.npc) }
    }

    private suspend fun Dialogue.gaius(npc: Npc) {
        chatNpc(happy, "Welcome to my two-handed sword shop.")
        if (choice2("Let's trade.", true, "Thanks, but not today.", false)) {
            player.openShop(npc)
            return
        }
        chatPlayer(neutral, "Thanks, but not today.")
        chatNpc(neutral, "Very well, but do please call again.")
    }

    private fun Player.openShop(npc: Npc) {
        shops.open(this, npc, "Gaius' Two Handed Shop.", "inv.2handedshop")
    }
}
