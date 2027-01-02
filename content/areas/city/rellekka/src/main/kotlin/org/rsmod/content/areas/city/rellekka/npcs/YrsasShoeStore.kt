package org.rsmod.content.areas.city.rellekka.npcs

import jakarta.inject.Inject
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc4
import org.rsmod.api.shops.Shops
import org.rsmod.api.table.QuestRow
import org.rsmod.content.interfaces.makeover.Makeover
import org.rsmod.content.interfaces.makeover.MakeoverPage
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class YrsasShoeStore @Inject constructor(private val shops: Shops) : PluginScript() {
    private val trialsEnd by lazy { QuestRow.getRow("dbrow.$FREMENNIK_TRIALS").endstate }

    override fun ScriptContext.startup() {
        onOpNpc1(YRSA) { startDialogue(it.npc) { yrsa(it.npc) } }
        onOpNpc4(YRSA) { makeover(it.npc) }
    }

    private suspend fun ProtectedAccess.makeover(npc: Npc) {
        if (!player.isFremennik()) {
            mes("Only Fremenniks may change their shoes here.")
            return
        }
        openShoes(npc)
    }

    private suspend fun ProtectedAccess.openShoes(npc: Npc) {
        Makeover.open(this, MakeoverPage.Shoes) { selected, _ ->
            if (selected == MakeoverPage.Shoes) {
                startDialogue(npc) { praise() }
            }
        }
    }

    private suspend fun Dialogue.yrsa(npc: Npc) {
        if (!player.isFremennik()) {
            chatPlayer(neutral, "Hello!")
            chatNpc(
                neutral,
                "I'm sorry outerlander, I cannot sell you any clothes. Our customs forbid it.",
            )
            return
        }
        chatNpc(
            happy,
            "Hi. You wanted to buy some clothes? Or did you want to makeover your shoes?",
        )
        val choice =
            choice3(
                "I'd like to buy some clothes",
                Choice.Clothes,
                "I'd like to change my shoes",
                Choice.Shoes,
                "Neither thanks",
                Choice.Neither,
            )
        when (choice) {
            Choice.Clothes ->
                shops.open(player, npc, "Yrsa's Accoutrements", "inv.viking_clothes_shop")
            Choice.Shoes -> {
                chatNpc(
                    happy,
                    "It's free to change your shoes here. You can choose a colour as well as a " +
                        "style, since I'm also stocking boots imported from the elven lands.",
                )
                chatNpc(happy, "Just select the model you would like from this catalogue.")
                access.openShoes(npc)
            }
            Choice.Neither -> {
                chatPlayer(neutral, "Neither thanks.")
                chatNpc(neutral, "As you wish.")
            }
        }
    }

    private suspend fun Dialogue.praise() {
        when (access.random.of(0, 3)) {
            0 -> chatNpc(happy, "Hey! They look great!")
            1 -> chatNpc(happy, "Nice choice!")
            2 -> chatNpc(happy, "Good call!")
            else -> chatNpc(happy, "I think they suit you!")
        }
        chatPlayer(happy, "Thanks!")
    }

    private fun Player.isFremennik(): Boolean =
        QuestRequirements.hasReached(this, FREMENNIK_TRIALS, "varp.viking", trialsEnd)

    private enum class Choice {
        Clothes,
        Shoes,
        Neither,
    }

    private companion object {
        const val YRSA = "npc.viking_clothing_shopkeeper"
        const val FREMENNIK_TRIALS = "quest_fremenniktrials"
    }
}
