package org.rsmod.content.other.greegrees

import dev.openrune.ServerCacheManager
import dev.openrune.types.MesAnimType
import jakarta.inject.Inject
import org.rsmod.api.player.dialogue.mesanims
import org.rsmod.api.player.interact.NpcInteractions
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.subjectPronoun
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.api.script.onPlayerQueueWithArgs
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal const val PRISONERS_SPEAK = "queue.marim_prisoners_speak"

class MarimPrisoners
@Inject
constructor(private val interactions: NpcInteractions, private val objRepo: ObjRepository) :
    PluginScript() {
    override fun ScriptContext.startup() {
        onPlayerQueueWithArgs<Int>(PRISONERS_SPEAK) {
            if (player.seesPrisoners()) speakOf(it.args)
        }
    }

    private fun Player.seesPrisoners(): Boolean {
        val lumo = ServerCacheManager.getNpc("npc.mm_lumo") ?: return false
        return interactions.multiNpc(lumo, vars) != null
    }

    // UNVERIFIED: the face of a line no recording shows (two of those recorded are not neutral)
    private suspend fun ProtectedAccess.speakOf(captures: Int) {
        when (captures) {
            1 ->
                lumo(
                    "Look - a newcomer. I'd say let me be the first to welcome you to Ape Atoll, " +
                        "but I see you've already met the welcoming party..."
                )
            5 -> lumo("Wow. I swear we've seen ${player.him()} five times already.")
            10 -> {
                lumo("Oh my god - ${player.hesBeen()} been through here ten times now.")
                bunkdo("And which god would that be, eh?")
                bunkdo("You know what I mean...")
            }
            15 -> {
                bunkdo("Fifteen times ... wait: is it fifteen?")
                carado("Yup, it sure is.")
                lumo("I'm beginning to lose count now.")
            }
            20 -> {
                lumo("Twenty times! Give this kid an applause!")
                bunkdo("Lumo, you're beginning to irritate me. Imagine what it's like for them.")
            }
            50 -> {
                lumo("Fifty times a loser! I don't believe it!")
                bunkdo("Wahey - party hats all round!")
                bunkdo("I was only kidding...")
            }
            100 -> {
                lumo("One hundred times... It's just not real anymore.")
                bunkdo("I think we should give ${player.him()} a prize.")
                lumo("You're right. I know just the thing.")
                bunkdo("No... not the..")
                carado("Monkey corpse stuffed with seaweed!?")
                throwPrize()
            }
            else -> chatter()
        }
    }

    internal suspend fun ProtectedAccess.throwPrize() {
        // UNVERIFIED: a full pack lets it fall to the ground (no source says)
        invAddOrDrop(objRepo, PRIZE)
        objbox(PRIZE, "Lumo throws you a seaweed stuffed monkey corpse.")
    }

    private suspend fun ProtectedAccess.chatter() {
        // UNVERIFIED: the odds of silence (19 of the 58 such wakings recorded pass without a word)
        when (random.of(CHATTER_ROLL)) {
            0 -> {
                lumo("And another one ... eats the dirt.")
                carado("The phrase is 'bites the dust' Lumo...")
            }
            1 -> {
                lumo("You know, we could try and break out ourselves.")
                bunkdo("No... don't be silly. We're here to be rescued, after all.")
            }
            2 -> {
                lumo("Carado - are you thinking what I'm thinking?", mesanims.quiz)
                carado(
                    "Only if it involves 3 tonnes of ice-cream, a helium balloon and an " +
                        "inflatable pink gorilla..."
                )
                lumo("... a 'no' would have sufficed.")
            }
            3 -> lumo("Ouch. That must have hurt.")
            4 ->
                lumo(
                    "... and that completes our tour of the Jail of the Future. Please remember " +
                        "to use your conveniently located and totally pickable cell-door to exit."
                )
            5 -> lumo("and B - I - N - G - O. I win!")
            6 -> {
                lumo("Bunkdo?")
                bunkdo("Yeah?")
                lumo(
                    "Do you ever look up at the stars at night and think about just how " +
                        "insignificant all of this is?"
                )
                bunkdo("Stars? You can look UP??")
                carado("And I thought 'night' was just a rumour...")
            }
            7 -> {
                lumo("Bunkdo?")
                bunkdo("Yeah?")
                lumo("Don't you ever get tired of, you know, wandering around?")
                bunkdo("No. I for one happen to like standing bolt upright all of the time.")
                lumo("*sigh*")
            }
            8 ->
                if ("obj.dragon_sq_shield" in player.worn) {
                    lumo("Wow. Somebody with a Dragon Square Shield. I win this game too!")
                    bunkdo("Bah. I hate bingo.")
                } else {
                    lumo("Aww, I lose. Let's play something else.")
                }
            9 -> {
                lumo("Those cheerleaders down the Gnomeball pitch...")
                bunkdo("Yeah I know the ones you mean...")
                lumo("Mmmmm hmmmm.")
                carado("They're a bit short, ain't they?")
                lumo("Carado, they're gnomes!")
            }
            10 -> {
                lumo("Darn you, Carado - you always get the large jail cells.")
                carado("That is so not true. What about the time in Draynor?", mesanims.quiz)
                lumo("The Prince Ali thing? We all shared a cell that time.")
                bunkdo("And that time in Varrock?")
                lumo("Yeah yeah, OK.")
            }
            11 -> lumo("Hey guys, look who's here.")
            12 -> {
                lumo("... and please remain prone until the room has come to a complete stop.")
                bunkdo("Hey look, ${player.hesBeen()} come round!")
            }
            13 -> {
                lumo("Have you noticed how they all look the same?")
                carado("And they all seem to have the same clothes...")
                bunkdo("Spooky.")
            }
            14 -> {
                lumo("Bunkdo?")
                bunkdo("Yeah?")
                lumo("You know - I've noticed something.")
                bunkdo("What's that?")
                lumo(
                    "No matter how many monkeys these people seem to kill, there are never any " +
                        "fewer of them..."
                )
                bunkdo("That's just the Way of the World, Lumo.")
            }
            15 -> {
                lumo("We are indefatigable Gnomes...")
                carado("And we really likes our homes...")
                bunkdo("If you pick with us a fight...")
                bunkdo("You may well just might...")
                lumo("Find yourself without no bones!")
            }
            16 -> {
                lumo("... and then the chicken said to the farmer: 'It was an aspirin!'")
                bunkdo("That has to be the worst joke I've ever heard...")
            }
            17 -> {
                lumo("Have we seen this one before?")
                carado("I'm not sure - I'm beginning to lose track.")
            }
            18 -> {
                lumo("You know, you should really try to avoid being captured.")
                bunkdo("I think ${player.he()} ${if (player.he() == THEY) "know" else "knows"} that Lumo...")
            }
            19 -> {
                lumo(
                    "... and that's how I saved Narnode from the fire-breathing gnome-eating " +
                        "lizard-dragon-king of Jool."
                )
                bunkdo(
                    "You know - everytime I hear that story it seems less and less convincing..."
                )
            }
            20 ->
                lumo(
                    "Look at that Bunkdo, ${player.he()} almost looks like ${player.hesPraying()} praying."
                )
        }
    }

    private suspend fun ProtectedAccess.lumo(text: String, face: MesAnimType = mesanims.neutral) =
        chatNpcSpecific("Lumo", "npc.mm_lumo_aa", face, text)

    private suspend fun ProtectedAccess.bunkdo(text: String) =
        chatNpcSpecific("Bunkdo", "npc.mm_bunkdo_aa", mesanims.neutral, text)

    private suspend fun ProtectedAccess.carado(text: String, face: MesAnimType = mesanims.neutral) =
        chatNpcSpecific("Carado", "npc.mm_carado_aa", face, text)

    private fun Player.he(): String = subjectPronoun().lowercase()

    private fun Player.him(): String =
        when (he()) {
            "he" -> "him"
            "she" -> "her"
            else -> "them"
        }

    private fun Player.hesBeen(): String = if (he() == THEY) "they've" else "${he()}'s"

    private fun Player.hesPraying(): String = if (he() == THEY) "they're" else "${he()}'s"

    private companion object {
        const val PRIZE = "obj.tbwt_seaweed_in_monkey_corpse"
        const val CHATTER_ROLL = 32
        const val THEY = "they"
    }
}
