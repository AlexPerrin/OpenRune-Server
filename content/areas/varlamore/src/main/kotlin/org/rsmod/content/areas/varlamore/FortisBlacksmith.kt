package org.rsmod.content.areas.varlamore

import jakarta.inject.Inject
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.dialogue.mesanims
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc3
import org.rsmod.api.script.onOpNpc4
import org.rsmod.api.shops.Shops
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class FortisBlacksmith @Inject constructor(private val shops: Shops) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.fortis_shop_blacksmith") { startDialogue(it.npc) { blacksmith() } }
        onOpNpc3("npc.fortis_shop_blacksmith") { player.openShop() }
        onOpNpc4("npc.fortis_shop_blacksmith") {
            chatNpc(it.npc, mesanims.neutral, NOTHING_TO_REPAIR)
        }
    }

    private suspend fun Dialogue.blacksmith() {
        chatNpc(quiz, "Nilsal. Interested in buying some weapons or armour?")
        while (true) {
            val choice =
                choice4(
                    "Yes please.",
                    1,
                    "Do you make these yourself?",
                    2,
                    "Can you repair something for me?",
                    3,
                    "No thanks.",
                    4,
                )
            when (choice) {
                1 -> {
                    chatPlayer(happy, "Yes please.")
                    player.openShop()
                    return
                }
                2 -> makeTheseYourself()
                3 -> {
                    chatPlayer(quiz, "Can you repair something for me?")
                    chatNpc(neutral, NOTHING_TO_REPAIR)
                    return
                }
                else -> {
                    chatPlayer(neutral, "No thanks.")
                    chatNpc(
                        neutral,
                        "As you wish. You are always welcome to return if you change your mind.",
                    )
                    return
                }
            }
        }
    }

    private suspend fun Dialogue.makeTheseYourself() {
        chatPlayer(quiz, "Do you make these yourself?")
        chatNpc(
            happy,
            "Of course, and you won't find anything finer than what I offer. I didn't become the " +
                "official blacksmith to the Royal Family of Varlamore by producing subpar goods.",
        )
        chatPlayer(
            quiz,
            "You're the official blacksmith? Does that mean you can sell me some armour like the " +
                "knights around here wear?",
        )
        chatNpc(quiz, "Are you a Knight of Varlamore?")
        chatPlayer(neutral, "No.")
        chatNpc(
            quiz,
            "Than I cannot. However, I still have plenty of other items that might interest you. " +
                "Would you like to take a look?",
        )
    }

    private fun Player.openShop() {
        shops.open(
            player = this,
            title = "Fortis Blacksmith",
            shopInv = "inv.fortis_shop_blacksmith",
            buyPercentage = 60.0,
            sellPercentage = 100.0,
            changePercentage = 2.0,
        )
    }

    private companion object {
        const val NOTHING_TO_REPAIR = "You don't have anything I can repair."
    }
}
