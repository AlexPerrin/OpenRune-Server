package org.rsmod.content.areas.varlamore.aldarin.npcs

import jakarta.inject.Inject
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.shops.Shops
import org.rsmod.game.entity.Npc
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class Antonius @Inject constructor(private val shops: Shops) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.aldarin_wine_store") { startDialogue(it.npc) { antonius(it.npc) } }
    }

    private suspend fun Dialogue.antonius(npc: Npc) {
        chatNpc(
            happy,
            "Welcome to the Moonrise Brewery and Winery, the oldest and largest producer of " +
                "alcohol in all of Varlamore.",
        )
        options(npc)
    }

    private suspend fun Dialogue.options(npc: Npc) {
        while (true) {
            val choice =
                choice3(
                    "Could I buy some wine?",
                    1,
                    "Could you tell me more about this place?",
                    2,
                    "I'd better be on my way.",
                    3,
                )
            when (choice) {
                1 -> {
                    chatPlayer(quiz, "Could I buy some wine?")
                    chatNpc(happy, "Certainly!")
                    shops.open(player, npc)
                    return
                }
                2 -> history()
                3 -> {
                    chatPlayer(neutral, "I'd better be on my way.")
                    chatNpc(happy, "Do come back soon!")
                    return
                }
            }
        }
    }

    private suspend fun Dialogue.history() {
        chatPlayer(quiz, "Could you tell me more about this place?")
        chatNpc(
            happy,
            "Of course! The Moonrise Winery was originally opened over 400 years ago by Bracus " +
                "Ramio.",
        )
        chatNpc(
            happy,
            "While we originally started off as just a winery, the brewing side of the business " +
                "was established by Bracus' grandson, Ludovic, when he created the now famous " +
                "sunbeam ale!",
        )
        chatPlayer(quiz, "So it was a family business? Do the family still own it today?")
        chatNpc(
            sad,
            "Unfortunately not. Ludovic found himself in a tragic and unexpected wine-related " +
                "incident before ever having children himself. After his death, the business was " +
                "taken over by a collective.",
        )
        chatPlayer(quiz, "A collective?")
        chatNpc(
            neutral,
            "That's right. Some of the most influential people all across Varlamore have a stake " +
                "in the Moonrise Brewery and Winery these days, though most prefer to stay " +
                "anonymous.",
        )
        chatPlayer(quiz, "Anonymous? How come?")
        chatNpc(neutral, "Ah, well their reasoning is something only they know.")
        chatPlayer(neutral, "I see. Thanks for the information.")
        chatNpc(happy, "Not at all. Now, is there anything else I can do for you?")
    }
}
