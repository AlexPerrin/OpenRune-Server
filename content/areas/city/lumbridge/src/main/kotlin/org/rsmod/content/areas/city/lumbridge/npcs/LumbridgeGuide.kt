package org.rsmod.content.areas.city.lumbridge.npcs

import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.api.script.onOpHeld1
import org.rsmod.api.script.onOpNpc1
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.content.quest.manager.menu
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

private var Player.metGuide by boolVarBit("varbit.lumbridge_guide_met")
private var Player.locketOpened by boolVarBit("varbit.gotr_locket_opened")
private var Player.locketTalkHeard by boolVarBit("varbit.gotr_lumbridge_guide_chat")
private var Player.amuletObtained by boolVarBit("varbit.gotr_amulet_of_the_eye_obtained")
private val Player.amuletColour by intVarBit("varbit.gotr_amulet_colour")

/** Phileas, the Lumbridge Guide, outside the castle's east door. */
class LumbridgeGuide : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.lumbridge_guide") { startDialogue(it.npc) { guide() } }
        onOpHeld1(LOCKET) { inspectLocket() }
    }

    private suspend fun Dialogue.guide() {
        if (player.locketOpened && access.inv.count(LOCKET) > 0) {
            if (player.locketTalkHeard) locketReminder() else locketStory()
            return
        }
        if (player.metGuide) {
            chatNpc(happy, "Hello there, adventurer! Is there anything I can help you with?")
        } else {
            player.metGuide = true
            chatNpc(
                happy,
                "Greetings, adventurer! I see that you're new here. My name is Phileas, but " +
                    "people often call me the Lumbridge Guide. I'm always happy to give out " +
                    "tips to budding adventurers. Is there anything I can help you with?",
            )
        }
        mainMenu()
    }

    private suspend fun Dialogue.mainMenu() {
        var last: Topic? = null
        while (true) {
            val topic = menu(Topic.entries.filter { it != last }.map { it.option to it })
            when (topic) {
                Topic.Goals -> goals()
                Topic.Quest -> if (!questAdvice()) return
                Topic.Combat -> combat()
                Topic.Skills -> skills()
                Topic.More -> if (!moreOptions()) return
            }
            last = topic.takeIf { it != Topic.More }
        }
    }

    private suspend fun Dialogue.goals() {
        chatPlayer(quiz, "What kind of goals should I be aiming for?")
        chatNpc(
            neutral,
            "Well, in truth, I'm not really sure. I think you've managed to reach a point " +
                "where my advice isn't really going to be useful any more. I'd say it's all on " +
                "you now.",
        )
    }

    /** Returns false when the player ends the conversation. */
    private suspend fun Dialogue.questAdvice(): Boolean {
        chatPlayer(neutral, "I'm looking for a quest to go on.")
        val next = QUESTS.firstOrNull { !QuestRequirements.hasCompleted(player, it.key) }
        if (next == null || !QuestRequirements.isOnQuest(player, next.key)) {
            suggest(next)
            return true
        }
        chatNpc(quiz, "I heard you were already ${next.started}. Are you sure you need another quest?")
        when (
            menu(
                "I want another quest." to 1,
                "I'm not too sure what to do." to 2,
                "Actually, I'm fine." to 3,
            )
        ) {
            1 -> {
                chatPlayer(neutral, "I want another quest.")
                suggest(
                    QUESTS.firstOrNull {
                        !QuestRequirements.hasCompleted(player, it.key) &&
                            !QuestRequirements.isOnQuest(player, it.key)
                    }
                )
                return true
            }
            2 -> {
                chatNpc(
                    neutral,
                    "Well if you need a reminder, try having a look at your quest journal.",
                )
                return true
            }
            else -> {
                chatPlayer(neutral, "Actually, I'm fine.")
                return false
            }
        }
    }

    private suspend fun Dialogue.suggest(quest: GuideQuest?) {
        if (quest == null) {
            chatNpc(
                confused,
                "I'm afraid I can't think of any more quests for you. Don't worry though, " +
                    "there'll be plenty more out there. You'll just need to find them.",
            )
        } else {
            chatNpc(neutral, quest.suggestion)
        }
        objbox(
            QUEST_ICON,
            "The minimap in the top right corner of the screen has various icons to show " +
                "different points of interest. Look for the icon to the left to find quest " +
                "start points.",
        )
    }

    private suspend fun Dialogue.combat() {
        chatNpc(
            neutral,
            "For that, I'd suggest you talk to Captain Harlan. He's the local expert on " +
                "combat. You'll find him just north of the castle, outside the General Store.",
        )
    }

    private suspend fun Dialogue.skills() {
        chatPlayer(quiz, "How should I go about improving my skills?")
        chatNpc(
            neutral,
            "Well, in general you'll find that practice makes perfect. The best way to " +
                "improve a skill is to quite simply keep working at it.",
        )
        chatNpc(
            neutral,
            "As for specifics, I can't cover every skill, but I can give you a few tips for " +
                "some of the more common ones.",
        )
        chatNpc(
            neutral,
            "For mining, you'll want to head to a mine like the one south of Lumbridge and " +
                "mine some ores with a pickaxe. You can either sell the ores for money, or " +
                "smelt them into bars.",
        )
        objbox(
            MINING_ICON,
            "Ores can be mined at mining sites, provided you have a pickaxe. To find a " +
                "mining site, just look for the relevant icon on your map.",
        )
        chatNpc(
            neutral,
            "On that topic, you can improve your smithing by smelting ores into bars and " +
                "then by smithing those bars into weapons and armour. Might be you'll want " +
                "those weapons and armour yourself, or you could sell them.",
        )
        objbox(
            FURNACE_ICON,
            "Ores can be smelted into bars at a furnace. To find a furnace, just look for " +
                "the relevant icon on your map.",
        )
        objbox(
            ANVIL_ICON,
            "Metal bars can be smithed into weapons and armour at an anvil, provided you " +
                "have a hammer. To find an anvil, just look for the relevant icon on your map.",
        )
        chatNpc(
            neutral,
            "For fishing, you can catch all kinds of fish at various fishing spots. You " +
                "could just sell what you catch, but I'd suggest cooking them into food, which " +
                "will also improve your cooking abilities.",
        )
        objbox(
            FISHING_ICON,
            "Fish can be caught at various fishing spots, provided you have the suitable " +
                "equipment. To find a fishing spot, just look for the relevant icon on your " +
                "map.",
        )
        objbox(
            RANGE_ICON,
            "Food can be cooked on either a fire or a range, but you'll be less likely to " +
                "burn things on a range. To find a range, just look for the relevant icon on " +
                "your map.",
        )
        chatNpc(
            neutral,
            "Woodcutting is much like mining. Just grab an axe, head to some trees, and " +
                "chop away. You can then sell the logs, or burn them.",
        )
        objbox(
            TREE_ICON,
            "You can chop trees all over the world, provided you have an axe. You'll rarely " +
                "have trouble finding a common tree, but to find rarer trees, look for the " +
                "relevant icon on your map.",
        )
        chatNpc(
            neutral,
            "I could keep going, but I think you get the idea. In general, most skills are " +
                "trained in specific locations, or using specific items. Gather what you need, " +
                "head to where you need to go, then get to work.",
        )
        chatNpc(
            neutral,
            "A lot of the time, you'll find yourself gathering or producing something. You " +
                "can then sell those things, or keep them and use them yourself.",
        )
        chatNpc(
            neutral,
            "If you need any more tips, you'll find plenty of people around here willing to " +
                "lend you a hand. No doubt you'll end up finding a few other useful resources " +
                "out there as well.",
        )
        graphicbox(
            SKILLS_ICON,
            SKILLS_ICON_WIDTH,
            SKILLS_ICON_HEIGHT,
            "To learn more about a specific skill, see the relevant guide in the Skills panel.",
        )
    }

    /** Returns true when the player goes back to the first menu. */
    private suspend fun Dialogue.moreOptions(): Boolean {
        var last: MoreTopic? = null
        while (true) {
            val topics =
                MoreTopic.entries.filter {
                    it != last && (it != MoreTopic.LostAmulet || lostAmulet())
                }
            val topic = menu(topics.map { it.option to it })
            when (topic) {
                MoreTopic.Money -> money()
                MoreTopic.Bank -> bank()
                MoreTopic.LostAmulet -> if (!returnAmulet()) return false
                MoreTopic.Leave -> {
                    chatPlayer(neutral, "I'd better be off.")
                    chatNpc(neutral, "Until next time, adventurer,")
                    return false
                }
                MoreTopic.Previous -> return true
            }
            last = topic
        }
    }

    private suspend fun Dialogue.money() {
        chatPlayer(quiz, "What's a good way to make money?")
        chatNpc(
            neutral,
            "Normally the most reliable way is to sell things. As for where you get said " +
                "things, you could collect items from dead foes. Goblins for example sometimes " +
                "have a few things of note on them.",
        )
        chatNpc(
            neutral,
            "Alternatively, you could make or gather items to then sell on. For example, " +
                "logs from woodcutting, ores from mining, weapons and armour from smithing... " +
                "the list goes on.",
        )
        chatNpc(
            neutral,
            "As for where to sell things, that depends. The quick and easy way is to sell " +
                "to a General Store. They're easy to find and will accept almost anything, but " +
                "they're unlikely to give you the best prices.",
        )
        chatNpc(
            neutral,
            "A better but slower option is to sell to specialist stores. For example, a " +
                "blacksmith will most likely offer you a better price for weapons and armour, " +
                "but won't accept any of your other goods.",
        )
        chatNpc(
            neutral,
            "All that said, the best option is often the Grand Exchange. You can buy or " +
                "sell pretty much anything there, and in many cases it's where you'll get the " +
                "best prices.",
        )
        chatNpc(
            neutral,
            "However, it does require a trek up to Varrock, and the road isn't always the " +
                "safest, so I'd only recommend making the journey once you're feeling " +
                "comfortable.",
        )
        chatNpc(
            neutral,
            "Whatever you decide, don't forget that you don't need to go carrying " +
                "everything on you. You can store all of your items, including any goods you've " +
                "gathered or made, in your bank.",
        )
    }

    private suspend fun Dialogue.bank() {
        chatPlayer(quiz, "Where can I find a bank?")
        chatNpc(
            neutral,
            "Most towns have one. The one here in Lumbridge is on the roof of the castle.",
        )
        objbox(
            BANK_ICON,
            "You can store your items in a bank. To find one, look for the relevant icon on " +
                "your map.",
        )
    }

    private fun Dialogue.lostAmulet(): Boolean =
        player.amuletObtained && !access.playerContainsAnyObj(*AMULETS)

    /** Returns false when the conversation ends without the amulet. */
    private suspend fun Dialogue.returnAmulet(): Boolean {
        chatPlayer(neutral, "I lost that amulet you gave me.")
        chatNpc(neutral, "Not to worry. I found it again.")
        if (access.inv.isFull()) {
            chatNpc(
                neutral,
                "However, you'll need to make space for it before I can give it to you.",
            )
            return false
        }
        val amulet = AMULETS.getOrElse(player.amuletColour) { AMULET }
        if (!lostAmulet() || access.invAdd(access.inv, amulet).failure) return false
        objbox(amulet, "Phileas hands you the Amulet of the Eye.")
        chatPlayer(happy, "Thanks. I'll try not to lose it this time.")
        chatNpc(happy, "Any time.")
        return true
    }

    private suspend fun ProtectedAccess.inspectLocket() {
        player.locketOpened = true
        objbox(LOCKET, "The locket opens, revealing a note inside.")
        val read =
            choice2("Read it.", true, "Leave it alone.", false, title = "Would you like to read it?")
        if (!read) return
        for (line in 1..NOTE_SCROLL_LINES) {
            ifSetText(
                "component.messagescroll_handwriting:messagescroll${line}_hw",
                NOTE.getOrElse(line - NOTE_FIRST_LINE) { "" },
            )
        }
        ifOpenMainModal("interface.messagescroll_handwriting")
    }

    private suspend fun Dialogue.locketStory() {
        chatPlayer(quiz, "Does the name 'Philly' mean anything to you by chance?")
        objbox(LOCKET, "You present the locket to the Lumbridge Guide.")
        chatNpc(shocked, "That locket! Where did you get it?")
        chatPlayer(quiz, "I found it in a magical rift. Does it belong to you?")
        chatNpc(sad, "Not exactly... It's a long and sad story.")
        val listen =
            menu(
                "It's okay, I have time to listen." to true,
                "Never mind then. I have to go." to false,
            )
        if (!listen) {
            chatPlayer(neutral, "Never mind then. I have to go.")
            return
        }
        chatPlayer(neutral, "It's okay, I have time to listen.")
        chatNpc(neutral, "Well, if you're sure then.")
        chatNpc(
            neutral,
            "It all started in my youth when I was part of the Order of Wizards. I " +
                "frequently spent time travelling across Gielinor, which kept me away from my " +
                "beloved who worked here in Lumbridge.",
        )
        chatNpc(
            neutral,
            "Due to being apart, I would often send her gifts. This locket was one of them.",
        )
        chatPlayer(
            quiz,
            "I see... I'm not sure I like where this story is going. How come I found the " +
                "locket in a magic rift then?",
        )
        chatNpc(
            sad,
            "As I said, my research often kept me away from home. During one of my trips " +
                "away, our house was robbed. My dear Thenia tried to stop them, but they took " +
                "her life in return. The locket was taken in the robbery.",
        )
        chatPlayer(sad, "Oh my... I'm so sorry for your loss.")
        chatNpc(
            sad,
            "I appreciate your kind words, but this was a long time ago. The pain of losing " +
                "a loved one never fades, but in time you come to live with it.",
        )
        chatNpc(
            neutral,
            "Anyway, after that I stepped down from the Order of Wizards. I now spend my " +
                "days offering guidance to those who come through Lumbridge.",
        )
        chatPlayer(
            quiz,
            "I'm still curious to know how it ended up in some rift. Do you have any theories?",
        )
        chatNpc(quiz, "Well... where was this rift?")
        chatPlayer(neutral, "In an ancient temple. Most things in the rift came from the Abyss.")
        chatNpc(shocked, "The Abyss? I wasn't aware anyone had ever been to the Abyss.")
        chatPlayer(neutral, "They hadn't until recently, but the Z.M.I. found a way there.")
        chatNpc(worried, "The Z.M.I.? But could that mean...")
        chatPlayer(quiz, "What?")
        chatNpc(
            neutral,
            "Oh, nothing to worry about. Just me being a silly old man. Tell me more about " +
                "this temple.",
        )
        chatPlayer(
            neutral,
            "It's called the Temple of the Eye. It was built by Saradominist wizards long " +
                "ago to house a powerful artefact.",
        )
        chatNpc(shocked, "The Eye?")
        chatPlayer(quiz, "You've heard of it?")
        chatNpc(
            quiz,
            "Only stories, of which there are very few. Still, I always believed them to be " +
                "real. After all, why else would an eye be the symbol of the Order of Wizards?",
        )
        chatNpc(
            neutral,
            "Ah, but that reminds me, I was not the first in my family to join the order. " +
                "This amulet was passed down from generation to generation.",
        )
        objbox(AMULET, "Phileas shows you an amulet.")
        chatPlayer(shocked, "That looks just like the amulet that led us to the temple!")
        chatNpc(neutral, "As soon as you mentioned it, I wondered if there might be a connection.")
        chatNpc(
            neutral,
            "The origin of this amulet was something I spent much time puzzling over when I " +
                "was younger. I'm glad you have answered the question I couldn't.",
        )
        chatNpc(
            neutral,
            "I'd be happy to give you this amulet in return for that locket. I have no use " +
                "for it, but that locket is something which holds a lot of sentimental value to " +
                "me.",
        )
        offerAmulet()
    }

    private suspend fun Dialogue.locketReminder() {
        chatNpc(
            neutral,
            "You're back. Would you consider giving me that locket? It holds a lot of " +
                "sentimental value to me. I'll give you that amulet in return.",
        )
        offerAmulet()
    }

    private suspend fun Dialogue.offerAmulet() {
        val give =
            menu(
                "Of course you can have the locket." to true,
                "I'd rather keep the locket for myself." to false,
            )
        if (!give) {
            player.locketTalkHeard = true
            chatNpc(
                sad,
                "Oh, I see. I guess I can't really force you to hand it over. The offer " +
                    "still stands if you ever change your mind.",
            )
            return
        }
        chatPlayer(neutral, "Of course you can have the locket.")
        if (access.invReplace(access.inv, LOCKET, 1, AMULET).failure) return
        player.amuletObtained = true
        doubleobjbox(LOCKET, AMULET, "You exchange the locket for the amulet.")
        chatNpc(
            happy,
            "Thank you for returning this to me. I wish you the best of luck on the rest of " +
                "your adventures.",
        )
        chatPlayer(happy, "Thanks, Phileas. I wish you luck also.")
    }

    private enum class Topic(val option: String) {
        Goals("What kind of goals should I be aiming for?"),
        Quest("I'm looking for a quest to go on."),
        Combat("What's the best way to get better at combat?"),
        Skills("How should I go about improving my skills?"),
        More("More options..."),
    }

    private enum class MoreTopic(val option: String) {
        Money("What's a good way to make money?"),
        Bank("Where can I find a bank?"),
        LostAmulet("I lost that amulet you gave me."),
        Leave("I'd better be off."),
        Previous("Previous options..."),
    }

    private class GuideQuest(val key: String, val started: String, val suggestion: String)

    private companion object {
        const val QUEST_ICON = "obj.quest_start_icon_dummy"
        const val MINING_ICON = "obj.mining_site_icon_dummy"
        const val FURNACE_ICON = "obj.furnace_icon_dummy"
        const val ANVIL_ICON = "obj.anvil_icon_dummy"
        const val FISHING_ICON = "obj.fishing_spot_icon_dummy"
        const val RANGE_ICON = "obj.range_icon_dummy"
        const val TREE_ICON = "obj.tree_icon_dummy"
        const val SKILLS_ICON = "sprites.side_icons:1"
        const val SKILLS_ICON_WIDTH = 33
        const val SKILLS_ICON_HEIGHT = 36
        const val BANK_ICON = "obj.bank_icon_dummy"
        const val LOCKET = "obj.gotr_tarnished_locket"
        const val AMULET = "obj.gotr_amulet_of_the_eye"

        /** By `varbit.gotr_amulet_colour`. */
        val AMULETS =
            arrayOf(
                AMULET,
                "obj.gotr_amulet_of_the_eye_red",
                "obj.gotr_amulet_of_the_eye_green",
                "obj.gotr_amulet_of_the_eye_blue",
            )

        const val NOTE_SCROLL_LINES = 11
        const val NOTE_FIRST_LINE = 2
        val NOTE =
            listOf(
                "To my beloved,",
                "",
                "While I can't be with you in person right now, I",
                "hope that this locket will remind you of me in the",
                "years to come. I think of you daily, and look",
                "forward to our inevitable reunion.",
                "",
                "Your dearest Philly.",
            )

        val QUESTS =
            listOf(
                GuideQuest(
                    "quest_cooksassistant",
                    "helping the cook",
                    "Well, I've heard my friend the cook is in need of a spot of help. " +
                        "He'll be in the kitchen of this here castle. Just talk to him and " +
                        "he'll set you off.",
                ),
                GuideQuest(
                    "quest_restlessghost",
                    "helping Father Aereck",
                    "Well, I heard that Father Aereck could use a hand. You'll find him in " +
                        "the church just here. Talk to him and he'll give you the details.",
                ),
                GuideQuest(
                    "quest_xmarksthespot",
                    "helping Veos",
                    "Well, I heard that a chap called Veos needs help finding some " +
                        "treasure. Last I heard, he was looking for assistance in the pub just " +
                        "north of here. Talk to him and see if you can help.",
                ),
                GuideQuest(
                    "quest_sheepshearer",
                    "helping Farmer Fred",
                    "Well, I heard that Farmer Fred could use some help. You'll find him on " +
                        "the farm just north of here. Talk to him and see if he needs a hand.",
                ),
                GuideQuest(
                    "quest_misthalinmystery",
                    "investigating the issue in the swamp",
                    "Well, I heard there was some commotion in the swamp to the south. " +
                        "Might be worth looking into.",
                ),
                GuideQuest(
                    "quest_runemysteries",
                    "helping the Duke",
                    "Well, I believe the Duke of Lumbridge requires an errand running for " +
                        "him. You can find him upstairs in the castle. Just talk to him to get " +
                        "the details.",
                ),
                GuideQuest(
                    "quest_mudfootsbigadventure",
                    "helping Captain Harlan",
                    "Well, I heard that Captain Harlan needs a hand with some thieves. " +
                        "You'll find him outside the General Store, just north of the castle. " +
                        "Talk to him and he'll give you the details.",
                ),
            )
    }
}
