package org.rsmod.content.areas.misc.goblinvillage.npcs

import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.api.script.onOpNpc1
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

/** Mudknuckles, in the cave below Goblin Village, inventing explosive cooking. */
class GoblinCook : PluginScript() {
    private var Player.goblinsStage by intVarBit("varbit.100goblin")

    override fun ScriptContext.startup() {
        onOpNpc1("npc.goblin_cook") { startDialogue(it.npc) { newWayOfCooking() } }
        onOpNpc1("npc.goblin_cook_charred") { startDialogue(it.npc) { fastFood() } }
    }

    private suspend fun Dialogue.newWayOfCooking() {
        chatNpc(angry, "Go away human, me's busy here!")
        chatPlayer(quiz, "Busy doing what?")
        chatNpc(
            happy,
            "Me's working on new way of cooking. Will be most famous-est goblin cook ever.",
        )
        val topic =
            if (knowsOfCurse()) {
                choice3(ASK_METHOD, Topic.Method, ASK_HELP, Topic.Help, LEAVE, Topic.Leave)
            } else {
                choice2(ASK_METHOD, Topic.Method, LEAVE, Topic.Leave)
            }
        when (topic) {
            Topic.Method -> cookingMethod()
            Topic.Help -> needHelp()
            Topic.Leave -> leaveToIt()
        }
    }

    // UNVERIFIED: no help option before Aris sets the stage (recorded at stages 5 and 10 only)
    private fun Dialogue.knowsOfCurse(): Boolean = player.goblinsStage >= STAGE_SENT_BY_ARIS

    private suspend fun Dialogue.cookingMethod() {
        // UNVERIFIED: expressions down to "great things" (wiki transcript, which has none)
        chatPlayer(quiz, ASK_METHOD)
        chatNpc(
            happy,
            "Got the idea from the dwarves. Saw them playing with something. They called it a " +
                "malty canned nun or summat. Used lotsa heat and bright light.",
        )
        chatNpc(
            happy,
            "Wouldn't tell Mudknuckles how it worked of course. But I figured it out. " +
                "Mudknuckles is smarter than them. Now I'm gonna be able to cook better'n " +
                "anyone. And faster too, yes.",
        )
        if (knowsOfCurse() && choice2(ASK_HELP, true, GOOD_LUCK, false)) {
            needHelp()
            return
        }
        chatPlayer(neutral, GOOD_LUCK)
        chatNpc(happy, "No luck. Will work cos Mudknuckles destined for great things.")
    }

    private suspend fun Dialogue.needHelp() {
        chatPlayer(
            shocked,
            "I need your help. Wartface and Bentnoze have been trapped by a terrible curse!",
        )
        chatNpc(shifty, "Oh, maybe that why Mudknuckles not been shouted at recently.")
        chatNpc(
            shifty,
            "Hmmm, s'pose me should help. But first Mudknuckles must finish experiment. " +
                "Unfortunately is missing one vital ingredient.",
        )
        if (!choice2(ASK_INGREDIENT, true, COME_BACK_LATER, false)) {
            // UNVERIFIED: expression (wiki transcript, which has none)
            chatPlayer(neutral, COME_BACK_LATER)
            return
        }
        chatPlayer(quiz, ASK_INGREDIENT)
        if (player.goblinsStage < STAGE_ASKED_FOR_CHARCOAL) {
            player.goblinsStage = STAGE_ASKED_FOR_CHARCOAL
        }
        chatNpc(
            neutral,
            "Is called charcoal. Mudknuckles hear you can get it from shops on Karamja, but " +
                "the customs officers, they no like goblins any more.",
        )
        chatNpc(
            neutral,
            "Burnt trees, they good too. Smash 'em up with axes. But Mudknuckles only knows of " +
                "burnt trees in the wilderness, and Mudknuckles too afraid to go there.",
        )
        chatPlayer(neutral, "Ok, I'll see what I can do.")
    }

    private suspend fun Dialogue.leaveToIt() {
        // UNVERIFIED: expressions (wiki transcript, which has none)
        chatPlayer(neutral, LEAVE)
        chatNpc(angry, "Yes, Mudknuckles too busy to talk.")
    }

    private suspend fun Dialogue.fastFood() {
        chatNpc(
            happy,
            "You the human who helped me. Mudknuckles is very grateful, will be famous real " +
                "soon now. Is just collecting results. And so many results! On walls, on " +
                "ceiling, everywhere!",
        )
        chatNpc(
            happy,
            "I thinking of calling it fast food, 'cos of how fast it goes from raw to burnt, see?",
        )
        when (
            choice3(
                "That sounds like a great idea.",
                1,
                "Do you think that will sell?",
                2,
                "I'll leave you to your experimentation then.",
                3,
            )
        ) {
            1 -> greatIdea()
            2 -> willItSell()
            else -> chatPlayer(neutral, "I'll leave you to your experimentation then.")
        }
    }

    private suspend fun Dialogue.greatIdea() {
        chatPlayer(happy, "That sounds like a great idea.")
        chatNpc(
            quiz,
            "You think so? Everyone else think Mudknuckles crazy. Seem think explosive cooking " +
                "might be dangerous or summat.",
        )
        chatNpc(quiz, "Can't see why. Not like you gonna get food poisoning. Food is very well cooked.")
        chatPlayer(confused, "Er... yes... I'm sure food poisoning was what they were worried about.")
    }

    private suspend fun Dialogue.willItSell() {
        chatPlayer(quiz, "Do you think that will sell? Like you said, it's burnt.")
        chatNpc(
            neutral,
            "So maybe some imperfections, but fast food will sell. People buy anything when in " +
                "hurry, even if does taste like sawdust.",
        )
    }

    private enum class Topic {
        Method,
        Help,
        Leave,
    }

    private companion object {
        private const val STAGE_SENT_BY_ARIS = 5
        private const val STAGE_ASKED_FOR_CHARCOAL = 10

        private const val ASK_METHOD = "What is this new way of cooking?"
        private const val ASK_HELP = "I need your help..."
        private const val LEAVE = "Well, I guess I'll leave you to it."
        private const val GOOD_LUCK = "Well, good luck with that."
        private const val ASK_INGREDIENT = "What do you need? Maybe I can get it for you."
        private const val COME_BACK_LATER = "I guess I'll come back later then."
    }
}
