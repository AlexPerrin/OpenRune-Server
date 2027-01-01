package org.rsmod.content.areas.city.varrock.npcs.shops

import jakarta.inject.Inject
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc3
import org.rsmod.api.script.onOpNpc4
import org.rsmod.api.shops.Shops
import org.rsmod.content.interfaces.makeover.Makeover
import org.rsmod.content.interfaces.makeover.MakeoverPage
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class FineClothesShop @Inject constructor(private val shops: Shops) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.thessalia") { startDialogue(it.npc) { thessalia(it.npc) } }
        onOpNpc3("npc.thessalia") { player.openFineClothesShop(it.npc) }
        onOpNpc4("npc.thessalia") { startDialogue(it.npc) { makeoverMenu() } }
    }

    private fun Player.openFineClothesShop(npc: Npc) {
        shops.open(this, npc, "Thessalia's Fine Clothes.", "inv.clotheshop")
    }

    private suspend fun Dialogue.thessalia(npc: Npc) {
        chatNpc(happy, "Do you want to buy any fine clothes?")
        if (choice2("What have you got?", true, "No, thank you.", false)) {
            offer(npc)
        } else {
            decline()
        }
    }

    private suspend fun Dialogue.offer(npc: Npc) {
        chatPlayer(quiz, "What have you got?")
        chatNpc(
            happy,
            "Well, I have a number of fine pieces of clothing on sale or, if you prefer, I can " +
                "offer you an exclusive, total- clothing makeover?",
        )
        val choice =
            choice3(
                "Tell me more about this makeover.",
                Choice.TellMore,
                "I'd just like to buy some clothes.",
                Choice.Shop,
                "No, thank you.",
                Choice.Decline,
            )
        when (choice) {
            Choice.TellMore -> tellMore(npc)
            Choice.Shop -> player.openFineClothesShop(npc)
            else -> decline()
        }
    }

    private suspend fun Dialogue.tellMore(npc: Npc) {
        chatPlayer(quiz, "Tell me more about this makeover.")
        chatNpc(happy, "Certainly!")
        chatNpc(
            happy,
            "Here at Thessalia's fine clothing boutique, we offer a unique service where we will " +
                "totally revamp your outfit to your choosing.",
        )
        chatNpc(
            neutral,
            "It's on the house, completely free! Tired of always wearing the same old outfit, " +
                "day in, day out? This is the service for you!",
        )
        chatNpc(
            quiz,
            "So what do you say? Interested? We can change either your top, your bottoms or your " +
                "wristwear!",
        )
        val choice =
            choice5(
                "I'd like to change my top please.",
                Choice.Top,
                "I'd like to change my bottoms please.",
                Choice.Bottoms,
                "I'd just like to buy some clothes.",
                Choice.Shop,
                "I'd like to change my wristwear.",
                Choice.Wristwear,
                "No, thank you.",
                Choice.Decline,
            )
        when (choice) {
            Choice.Top -> catalogue(npc, MakeoverPage.Torsos)
            Choice.Bottoms -> catalogue(npc, MakeoverPage.Bottoms)
            Choice.Wristwear -> catalogue(npc, MakeoverPage.Wristwear)
            Choice.Shop -> player.openFineClothesShop(npc)
            else -> decline()
        }
    }

    private suspend fun Dialogue.catalogue(npc: Npc, page: MakeoverPage) {
        chatNpc(happy, "Just select what style and colour you would like from this catalogue.")
        Makeover.open(access, page) { selected, _ ->
            if (selected in PRAISED_PAGES) {
                startDialogue(npc) { praise() }
            }
        }
    }

    private suspend fun Dialogue.praise() {
        when (access.random.of(0, 5)) {
            0 -> chatNpc(happy, "Wow! Good choice! You're looking great!")
            1 -> chatNpc(happy, "Totally cool! That outfit looks great!")
            2 -> chatNpc(happy, "Woah! Fabulous! You look absolutely great!")
            3 -> chatNpc(happy, "Very stylish! It really suits you!")
            4 -> chatNpc(happy, "WoooOOOooo! Hot stuff!")
            else -> chatNpc(happy, "Fantastic! You should be a model!")
        }
    }

    private suspend fun Dialogue.decline() {
        chatPlayer(neutral, "No, thank you.")
        chatNpc(happy, "Well, please return if you change your mind.")
    }

    private suspend fun Dialogue.makeoverMenu() {
        val page =
            choice4(
                "Change your top.",
                MakeoverPage.Torsos,
                "Change your bottoms.",
                MakeoverPage.Bottoms,
                "Change your wristwear.",
                MakeoverPage.Wristwear,
                "Cancel.",
                null,
                title = "A makeover is free!",
            )
        if (page != null) {
            Makeover.open(access, page)
        }
    }

    private enum class Choice {
        TellMore,
        Top,
        Bottoms,
        Wristwear,
        Shop,
        Decline,
    }

    private companion object {
        val PRAISED_PAGES = setOf(MakeoverPage.Torsos, MakeoverPage.Sleeves, MakeoverPage.Bottoms)
    }
}
