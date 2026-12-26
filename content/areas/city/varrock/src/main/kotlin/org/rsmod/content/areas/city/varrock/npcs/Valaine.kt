package org.rsmod.content.areas.city.varrock.npcs

import jakarta.inject.Inject
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc3
import org.rsmod.api.shops.Shops
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class Valaine @Inject constructor(private val shops: Shops) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.valaine") { startDialogue(it.npc) { valaine(it.npc) } }
        onOpNpc3("npc.valaine") { player.openShop(it.npc) }
    }

    private fun Player.openShop(npc: Npc) {
        shops.open(this, npc, "Valaine's Shop of Champions.", "inv.championshop")
    }

    private suspend fun Dialogue.valaine(npc: Npc) {
        chatNpc(happy, "Hello there. Want to have a look at what we're selling today?")
        if (choice2("Yes please.", true, "No thank you.", false)) {
            player.openShop(npc)
            return
        }
        chatPlayer(neutral, "No thank you.")
    }
}
