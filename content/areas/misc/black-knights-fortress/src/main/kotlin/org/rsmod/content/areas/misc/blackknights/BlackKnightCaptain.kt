package org.rsmod.content.areas.misc.blackknights

import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class BlackKnightCaptain : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.grillknight") { startDialogue(it.npc) { captain() } }
    }

    private suspend fun Dialogue.captain() {
        chatPlayer(neutral, "Hello.")
        if (FortressGuard.guardUniform(player)) {
            chatNpc(
                angry,
                "That would be Hello SIR to you guard! Get out of here and go guard something!",
            )
        } else {
            chatNpc(
                angry,
                "That would be Hello SIR to you guard! And what are you doing out of uniform? " +
                    "Get out of here and get in uniform!",
            )
        }
        chatPlayer(confused, "Errr... ok...")
        chatNpc(angry, "That's Ok SIR!")
        chatPlayer(confused, "Umm... ok...Sir.")
        mesbox("You think it best not to persue that line of questioning.")
    }
}
