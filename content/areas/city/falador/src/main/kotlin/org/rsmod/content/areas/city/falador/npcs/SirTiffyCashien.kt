package org.rsmod.content.areas.city.falador.npcs

import jakarta.inject.Inject
import org.rsmod.api.config.Constants
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.shops.Shops
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class SirTiffyCashien @Inject constructor(private val shops: Shops) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.rd_teleporter_guy") { startDialogue(it.npc) { sirTiffy() } }
    }

    private suspend fun Dialogue.sirTiffy() {
        when {
            hasCompletedSlugMenace(player) -> {
                chatNpc(happy, "Good day Proselyte. Is there anything I can do for you?")
                templeKnightMenu(isProselyte = true)
            }
            hasCompletedRecruitmentDrive(player) -> {
                chatNpc(
                    happy,
                    "${greeting()} Jolly good show on the old training grounds thingy, what?",
                )
                templeKnightMenu(isProselyte = false)
            }
            else -> stroller()
        }
    }

    private suspend fun Dialogue.stroller() {
        chatPlayer(happy, "Hello.")
        chatNpc(happy, "${greeting()} Spiffing day for a walk in the park, what?")
        chatPlayer(confused, "...spiffing?")
        chatNpc(
            laugh,
            "Absolutely, top-hole! Well, can't stay and chat all day, dontchaknow! Ta-ta for now!",
        )
        chatPlayer(confused, "Erm... goodbye.")
    }

    private suspend fun Dialogue.templeKnightMenu(isProselyte: Boolean) {
        when (
            choice5(
                "Do you have any jobs for me yet?",
                JOBS,
                "Can you explain the Gaze of Saradomin to me?",
                GAZE,
                "Can I buy some armour?",
                ARMOUR,
                "Can I switch respawns please?",
                RESPAWNS,
                "Goodbye.",
                GOODBYE,
            )
        ) {
            JOBS ->
                if (isProselyte) {
                    noJobsYet()
                    templeKnightMenu(isProselyte = true)
                }
            GAZE -> {
                gazeOfSaradomin()
                templeKnightMenu(isProselyte)
            }
            ARMOUR -> buyArmour(isProselyte)
            GOODBYE -> {
                chatPlayer(happy, "Well, see you around Tiffy.")
                chatNpc(happy, "Ta-ta for now, old bean!")
            }
        }
    }

    private suspend fun Dialogue.noJobsYet() {
        chatNpc(sad, "Sorry old bean but we are still in the process of organising.")
        chatNpc(
            happy,
            "I'm sure that we will have something for you soon, so please feel free to check back " +
                "later. Anything else I can do for you in the meantime?",
        )
    }

    private suspend fun Dialogue.buyArmour(isProselyte: Boolean) {
        val rank = if (isProselyte) "Proselyte" else "Initiate"
        chatPlayer(quiz, "Can I buy some armour?")
        chatNpc(
            happy,
            "Of course old bean. I can sell you up to $rank level items only I'm afraid.",
        )
        shops.open(
            player = player,
            title = "$rank Temple Knight Armoury",
            shopInv =
                if (isProselyte) "inv.templeknight_armoury2" else "inv.templeknight_armoury1",
            buyPercentage = 50.0,
            sellPercentage = 100.0,
            changePercentage = 0.0,
        )
    }

    private suspend fun Dialogue.gazeOfSaradomin() {
        val address = if (isMale()) "sirrah" else "milady"
        chatPlayer(
            confused,
            "I don't really understand this 'Gaze of Saradomin' thing... Do you think you could " +
                "explain what it does for me?",
        )
        chatNpc(
            happy,
            "Certainly $address! As you know, we Temple Knights are personally favoured by " +
                "Saradomin himself.",
        )
        chatNpc(
            laugh,
            "And when I say personally favoured, I don't mean that sometime off in the future " +
                "he's going to buy us all a drink!",
        )
        chatNpc(
            neutral,
            "He watches over each of us, and when we die he catches us as we fall, and ensures we " +
                "arrive back at Falador castle safe and sound.",
        )
        chatNpc(
            neutral,
            "We usually lose some equipment when he does so, but it's a small price to pay to be " +
                "hale and hearty again, what?",
        )
        chatNpc(
            neutral,
            "Some lucky fellows have a similar system going already, but when they die they spawn " +
                "in that squalid little swamp village Lumbridge.",
        )
        chatPlayer(
            confused,
            "Yeah, what kind of person would want to spawn there... Certainly not me, and I never " +
                "have! Honest!",
        )
        chatNpc(
            happy,
            "Well, you should be glad that we offer you a step up then! Falador is clearly a far " +
                "superior town to spend your time in!",
        )
        chatNpc(quiz, "Was there something else you wanted to ask good old Tiffy, $address?")
    }

    private fun Dialogue.greeting(): String =
        if (isMale()) "What ho, sir." else "What ho, milady."

    private fun Dialogue.isMale(): Boolean = player.appearance.bodyType == Constants.bodytype_a

    private fun hasCompletedRecruitmentDrive(player: Player): Boolean =
        QuestRequirements.hasReached(
            player,
            "quest_recruitmentdrive",
            "varbit.rd_main",
            RECRUITMENT_DRIVE_COMPLETE,
        )

    private fun hasCompletedSlugMenace(player: Player): Boolean =
        QuestRequirements.hasReached(
            player,
            "quest_slugmenace",
            "varbit.slug2_main",
            SLUG_MENACE_COMPLETE,
        )

    private companion object {
        const val RECRUITMENT_DRIVE_COMPLETE = 2
        const val SLUG_MENACE_COMPLETE = 14
        const val JOBS = 1
        const val GAZE = 2
        const val ARMOUR = 3
        const val RESPAWNS = 4
        const val GOODBYE = 5
    }
}
