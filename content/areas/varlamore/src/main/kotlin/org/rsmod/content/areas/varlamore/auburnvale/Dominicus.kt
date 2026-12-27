package org.rsmod.content.areas.varlamore.auburnvale

import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class Dominicus : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.auburn_teoki_ranul") { startDialogue(it.npc) { dominicus() } }
    }

    private suspend fun Dialogue.dominicus() {
        chatNpc(neutral, "Nilsal. Is there something I can do for you, my child?")
        var choice = choice3(HEAL, 1, STUMP, 2, LEAVE, 3)
        while (choice != 3) {
            choice =
                if (choice == 1) {
                    heal()
                    choice2(STUMP, 2, LEAVE, 3)
                } else {
                    stump()
                    choice2(HEAL, 1, LEAVE, 3)
                }
        }
        chatPlayer(neutral, LEAVE)
        chatNpc(happy, "Then go in peace, my child.")
    }

    private suspend fun Dialogue.heal() {
        chatPlayer(sad, HEAL)
        chatNpc(
            neutral,
            "I would suggest you speak to my counterpart instead. Those of us dedicated to Ranul " +
                "do not specialise in that sort of thing.",
        )
    }

    private suspend fun Dialogue.stump() {
        chatPlayer(quiz, STUMP)
        chatNpc(
            neutral,
            "This stump is all that remains of the Great Auburn Redwood. It was, and in many ways " +
                "still is, one of the key holy sites of Varlamore.",
        )
        chatPlayer(quiz, "What happened to it?")
        chatNpc(
            sad,
            "The tree was destroyed during the War of Betrayal many years ago. It was here in the " +
                "Auburn Valley that the fighting was at its most fierce.",
        )
        chatNpc(
            sad,
            "Both sides resorted to tactics that most would consider to be beyond horrifying. The " +
                "tree was sadly a casualty of such tactics.",
        )
        chatPlayer(quiz, "Which side was responsible?")
        chatNpc(
            sad,
            "That has never been clear. Ranul teaches us to find and preserve the truth, but in " +
                "war, the truth is sadly left behind.",
        )
        chatPlayer(
            quiz,
            "So the battles that took place here... Is that why all these animal spirits are here " +
                "now?",
        )
        chatNpc(
            neutral,
            "Yes. They are the spirits of the animals that died here during the War of Betrayal. " +
                "They did not pass on to Mictl, for they have unfinished business in these lands.",
        )
        chatPlayer(quiz, "What business?")
        chatNpc(
            neutral,
            "That is beyond our understanding. We believe they are here to guide the ents that " +
                "live in the valley so that they may one day regrow the Great Auburn Redwood.",
        )
        chatPlayer(quiz, "The ents can do that?")
        chatNpc(
            neutral,
            "Much of the valley was destroyed during the war. Most of what you see around you was " +
                "regrown by the ents.",
        )
        chatPlayer(happy, "That's incredible!")
        chatNpc(
            neutral,
            "Indeed it is, my child. That is why it is our duty to ensure the ents are protected. " +
                "The events of the war cannot be repeated.",
        )
    }

    private companion object {
        private const val HEAL = "Can you heal me? I'm injured."
        private const val STUMP = "What's the giant tree stump all about?"
        private const val LEAVE = "I'd better get going."
    }
}
