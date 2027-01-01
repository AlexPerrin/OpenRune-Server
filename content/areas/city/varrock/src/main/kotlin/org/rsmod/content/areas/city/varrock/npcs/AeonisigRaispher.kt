package org.rsmod.content.areas.city.varrock.npcs

import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.content.quest.manager.menu
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class AeonisigRaispher : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.myq3_aeonisig_roalds_advisor") { startDialogue(it.npc) { aeonisig() } }
    }

    private suspend fun Dialogue.aeonisig() {
        chatNpc(
            neutral,
            "Please only talk to the King if it's important. He has a heavy burden to bear with " +
                "the running of his kingdom.",
        )
        var selected: Topic? = null
        while (true) {
            val topics = Topic.entries.filter { it != selected }.map { it.text to it }
            val farewell = if (selected == null) "Fair enough." else "I'd best be off."
            val topic = menu(topics + (farewell to null))
            chatPlayer(if (topic == null) neutral else quiz, topic?.text ?: farewell)
            when (topic) {
                Topic.Identity -> identity()
                Topic.Duties -> duties()
                Topic.Origin -> origin()
                Topic.Appointment -> appointment()
                null -> return
            }
            selected = topic
        }
    }

    private suspend fun Dialogue.identity() {
        chatNpc(
            neutral,
            "Apologies! Allow me to introduce myself. My name is Aeonisig Raispher, special " +
                "advisor to King Roald on spiritual matters.",
        )
        chatPlayer(quiz, "Special advisor on spiritual matters? What does that mean?")
        chatNpc(
            neutral,
            "It means that some decisions the King has to make might have unforeseen " +
                "repercussions on Misthalin's spiritual sensibilities. My duty is to ensure that " +
                "Saradominist ideals are not stomped underfoot.",
        )
        chatPlayer(neutral, "I see...")
    }

    private suspend fun Dialogue.duties() {
        chatNpc(
            neutral,
            "My main function is to ensure that King Roald is apprised of all options, " +
                "especially when it comes to any potential impacts on the righteous followers " +
                "of Saradomin.",
        )
        chatPlayer(
            quiz,
            "But surely the King should be able to make his own decisions on what's best for " +
                "Misthalin?",
        )
        chatNpc(
            neutral,
            "What an interesting perspective you have! Totally unworkable of course, but " +
                "interesting nonetheless.",
        )
    }

    private suspend fun Dialogue.origin() {
        chatNpc(
            neutral,
            "I took my religious and combat training in several parts of the known world. I've " +
                "also fought despicable beasts in the Wilderness in Saradomin's name.",
        )
        chatNpc(
            neutral,
            "Needless to say, I have great experience in the ways of the world and am an " +
                "invaluable aid to the King's decision-making process.",
        )
    }

    private suspend fun Dialogue.appointment() {
        chatNpc(
            neutral,
            "The King of Misthalin, like any great leader, always requires the best advice and " +
                "the best advisors.",
        )
        chatNpc(
            neutral,
            "He very often summons occasional advisors to help him in certain situations, but " +
                "it was felt by the Church of Saradomin that a full time advisor on religious " +
                "matters was needed.",
        )
        chatPlayer(
            quiz,
            "How come he doesn't have an advisor for any other religious denominations?",
        )
        chatNpc(
            angry,
            "Other religious denominations? The ruling of a kingdom is no place for pagan cults " +
                "and their intolerable beliefs! We do things properly here, thank you very much.",
        )
    }

    private enum class Topic(val text: String) {
        Identity("Who are you?"),
        Duties("What do you do here?"),
        Origin("Where did you come from?"),
        Appointment("How did you come to be an advisor to King Roald?"),
    }
}
