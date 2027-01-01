package org.rsmod.content.areas.city.varrock.npcs

import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class AmbassadorFerrnook : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.aluft_gnome_diplomat_varrock") { startDialogue(it.npc) { ferrnook() } }
    }

    private suspend fun Dialogue.ferrnook() {
        chatPlayer(quiz, "Hello Ambassador. Are you here visiting King Roald?")
        chatNpc(neutral, "Well, in theory, but he always seems to be busy.")
        chatPlayer(quiz, "You don't seem that upset by that, though...")
        chatNpc(
            happy,
            "Oh no, I like travelling, and if you become a diplomat patience is a vital skill.",
        )
        chatPlayer(neutral, "I'll try to remember that.")
    }
}
