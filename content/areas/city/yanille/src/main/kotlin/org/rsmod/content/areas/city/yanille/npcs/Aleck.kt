package org.rsmod.content.areas.city.yanille.npcs

import jakarta.inject.Inject
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.shops.Shops
import org.rsmod.game.entity.Npc
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class Aleck @Inject constructor(private val shops: Shops) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.hunting_shop_owner_yanille") { startDialogue(it.npc) { aleck(it.npc) } }
    }

    private suspend fun Dialogue.aleck(npc: Npc) {
        chatPlayer(neutral, "Hello.")
        chatNpc(
            happy,
            "Hello, hello, and a most warm welcome to my Hunter Emporium. We have everything the " +
                "discerning Hunter could need.",
        )
        chatNpc(
            happy,
            "Would you like me to show you our range of equipment? Or was there something specific " +
                "you were after?",
        )
        val choice =
            choice3(
                "Ok, let's see what you've got!",
                1,
                "I'm not interested, thanks.",
                2,
                "Who's that guy over there?",
                3,
            )
        when (choice) {
            1 -> {
                chatPlayer(happy, "Ok, let's see what you've got!")
                shops.open(player, npc, "Aleck's Hunter Emporium.", "inv.hunting_shop_yanille")
            }
            2 -> {
                chatPlayer(neutral, "I'm not interested, thanks.")
                chatNpc(
                    neutral,
                    "Well, if you do ever find yourself in need of the finest Hunter equipment " +
                        "available, then you know where to come.",
                )
            }
            3 -> {
                chatPlayer(quiz, "Who's that guy over there?")
                chatNpc(neutral, "Him? I think he might be crazy. Either that or he's seeking attention.")
                chatNpc(
                    neutral,
                    "He keeps trying to sell me these barmy looking weapons he's invented. I can't " +
                        "see them working, personally.",
                )
            }
        }
    }
}
