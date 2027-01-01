package org.rsmod.content.areas.varlamore.stonecutteroutpost

import jakarta.inject.Inject
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc3
import org.rsmod.api.shops.Shops
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class Metla @Inject constructor(private val shops: Shops) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.stonecutter_stonemason") { startDialogue(it.npc) { metla() } }
        onOpNpc3("npc.stonecutter_stonemason") { player.openShop() }
    }

    private suspend fun Dialogue.metla() {
        chatNpc(neutral, "Yeah? Need something?")
        while (true) {
            val choice = choice3("What do you have?", 1, "What brings you here?", 2, "I'm good.", 3)
            when (choice) {
                1 -> {
                    chatPlayer(quiz, "What do you have?")
                    chatNpc(neutral, "Rock. Lots of it.")
                    player.openShop()
                    return
                }
                2 -> outpost()
                3 -> {
                    chatPlayer(neutral, "I'm good.")
                    chatNpc(angry, "Then why you keep staring? Get gone!")
                    return
                }
            }
        }
    }

    private suspend fun Dialogue.outpost() {
        chatPlayer(quiz, "What brings you here?")
        chatNpc(
            neutral,
            "Rock. This here is Stonecutter Outpost. We get rock, cut it, then sell it.",
        )
        chatPlayer(quiz, "So you're pretty far from home then?")
        chatNpc(neutral, "What? No. We go back to Cam Torum sometimes, but this is home.")
        chatPlayer(neutral, "Fair enough.")
        chatNpc(neutral, "Need something else?")
    }

    private fun Player.openShop() {
        shops.open(
            player = this,
            title = "Stonecutter Supplies",
            shopInv = "inv.stonecutter_stonemason",
            buyPercentage = 50.0,
            sellPercentage = 130.0,
            changePercentage = 3.0,
        )
    }
}
