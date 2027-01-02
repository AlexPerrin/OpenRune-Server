package org.rsmod.content.areas.city.lumbridge.npcs

import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class Sigmund : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.lost_tribe_sigmund") { startDialogue(it.npc) { sigmundDialogue() } }
    }

    private suspend fun Dialogue.sigmundDialogue() {
        chatNpc(neutral, "Can I help you?")
        when (choice2("Do you have any quests for me?", 1, "Who are you?", 2)) {
            1 -> {
                chatPlayer(quiz, "Do you have any quests for me?")
                chatNpc(
                    neutral,
                    "I hear the Duke has a task for an adventurer. Otherwise, if you want to make " +
                        "yourself useful, there are always evil monsters to slay.",
                )
                chatPlayer(happy, "Okay, I might just do that.")
            }
            2 -> {
                chatPlayer(quiz, "Who are you?")
                chatNpc(neutral, "I'm the Duke's advisor.")
                chatPlayer(quiz, "Can you give me any advice then?")
                chatNpc(
                    neutral,
                    "I only advise the Duke. But if you want to make yourself useful, there are " +
                        "evil goblins to slay on the other side of the river.",
                )
            }
        }
    }
}
