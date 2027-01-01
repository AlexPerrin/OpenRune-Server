package org.rsmod.content.areas.city.rimmington.npcs

import dev.openrune.types.hunt.HuntVis
import jakarta.inject.Inject
import org.rsmod.api.hunt.NpcSearch
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.game.entity.Npc
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class RimmingtonTownsfolkScript @Inject constructor(private val search: NpcSearch) :
    PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.hw18_girl") { startDialogue(it.npc) { chatNpc(shifty, "We don't talk to strangers.") } }
        onOpNpc1("npc.hw18_boy") { startDialogue(it.npc) { chatNpc(shifty, "Sorry, we don't talk to strangers.") } }
        onOpNpc1("npc.chemist") { startDialogue(it.npc) { chemist() } }
        onOpNpc1(ANJA) { startDialogue(it.npc) { anja(it.npc) } }
        onOpNpc1(HENGEL) { startDialogue(it.npc) { hengel(it.npc) } }
    }

    private suspend fun Dialogue.chemist() {
        if (choice2("Yes.", true, "No.", false, title = "Do you want to talk about lamps?")) {
            chatPlayer(quiz, "Hi, I need fuel for a lamp.")
            chatNpc(
                happy,
                "Hello there, the fuel you need is lamp oil, do you need help making it?",
            )
            if (!choice2("Yes please.", true, "No thanks.", false, title = "Select an Option")) {
                chatPlayer(neutral, "No thanks.")
                return
            }
            chatPlayer(happy, "Yes please.")
            chatNpc(
                neutral,
                "It's really quite simple.  You use the small still in here.  It's all set up, " +
                    "so there's no fiddling around with dials...",
            )
            chatNpc(
                neutral,
                "Just put ordinary swamp tar in, and then use a lantern or lamp to get the oil out.",
            )
            chatPlayer(happy, "Thanks.")
            return
        }
        chatPlayer(happy, "Hello.")
        chatNpc(happy, "Oh.. hello, how's it going?")
        chatPlayer(happy, "Good thanks.")
        chatNpc(neutral, "Good to hear, sorry but I have a few things to do right now.")
        chatPlayer(neutral, "Well I'd better let you get on then.")
    }

    private suspend fun Dialogue.anja(npc: Npc) {
        chatPlayer(happy, "Hello.")
        val title = if (access.isBodyTypeA()) "sir" else "madam"
        chatNpc(quiz, "Hello $title. What are you doing in my house?")
        when (visitReason()) {
            1 -> wandering()
            2 -> beg()
            else -> scream(npc, "Eeeek!", HENGEL, "Aaaarrgh!")
        }
    }

    private suspend fun Dialogue.hengel(npc: Npc) {
        chatPlayer(happy, "Hello.")
        chatNpc(quiz, "What are you doing here?")
        when (visitReason()) {
            1 -> {
                chatPlayer(neutral, "I'm just wandering around.")
                chatNpc(angry, "You do realise you're wandering around in my house?")
                chatPlayer(neutral, "Yep.")
                chatNpc(angry, "Well please get out!")
                chatPlayer(angry, "Sheesh, keep your wig on!")
            }
            2 -> {
                chatPlayer(happy, "I was hoping you'd give me some free stuff.")
                chatNpc(angry, "No, I jolly well wouldn't! Get out of my house!")
                chatPlayer(angry, "Meanie!")
            }
            else -> scream(npc, "Aaaarrgh!", ANJA, "Eeeek!")
        }
    }

    private suspend fun Dialogue.visitReason(): Int =
        choice3(
            "I'm just wandering around.",
            1,
            "I was hoping you'd give me some free stuff.",
            2,
            "I've come to kill you.",
            3,
        )

    private fun Dialogue.scream(npc: Npc, line: String, spouse: String, spouseLine: String) {
        npc.say(line)
        access.npcFind(npc.coords, spouse, HOUSE_RANGE, HuntVis.Off, search)?.say(spouseLine)
    }

    private suspend fun Dialogue.wandering() {
        chatPlayer(neutral, "I'm just wandering around.")
        chatNpc(quiz, "Oh dear, are you lost?")
        if (choice2("Yes, I'm lost.", true, "No, I know where I am.", false)) {
            chatPlayer(sad, "Yes, I'm lost.")
            chatNpc(
                neutral,
                "Okay, just walk north-east when you leave this house, and soon you'll reach " +
                    "the big city of Falador.",
            )
            chatPlayer(happy, "Thanks a lot.")
            return
        }
        chatPlayer(neutral, "No, I know where I am.")
        chatNpc(
            angry,
            "Oh? Well, would you mind wandering somewhere else? This is my house.",
        )
        chatPlayer(angry, "Meh!")
    }

    private suspend fun Dialogue.beg() {
        chatPlayer(happy, "I was hoping you'd give me some free stuff.")
        val reluctance =
            listOf("Do you REALLY need it?", "Er...", "I don't have much on me...", "I don't know...")
        chatNpc(confused, reluctance[access.random.of(reluctance.size)])
        val pleading =
            listOf(
                "<col=800000>(beg beg beg beg beg beg)</col>",
                "I promise I'll stop bothering you!",
                "Pleeease!",
                "Pwetty pleathe wiv thugar on top!",
            )
        chatPlayer(sad, pleading[access.random.of(pleading.size)])
        chatNpc(neutral, "Oh, alright. Here you go.")
        access.invAdd(access.inv, "obj.coins", access.random.of(1, 3))
    }

    private companion object {
        private const val ANJA = "npc.rimmington_anja"
        private const val HENGEL = "npc.rimmington_hengel"
        private const val HOUSE_RANGE = 10
    }
}
