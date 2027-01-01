package org.rsmod.content.areas.city.canifis.npcs

import dev.openrune.ParamReferences.param
import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import org.rsmod.api.invtx.add
import org.rsmod.api.invtx.delete
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpHeld4
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpcU
import org.rsmod.api.utils.format.formatAmount
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class Taxidermist : PluginScript() {
    private val stuffedForm = param<ItemServerType>("poh_trophy_stuffed")

    override fun ScriptContext.startup() {
        onOpNpc1(TAXIDERMIST) { startDialogue(it.npc) { greet() } }
        onOpNpcU(TAXIDERMIST) { startDialogue(it.npc) { inspect(it.objType, it.invSlot) } }
        val trophies = ServerCacheManager.getItems().values.filter { it.isCategoryType(TROPHY) }
        for (trophy in trophies) {
            // UNVERIFIED: no message and no coins back (the wiki says only that Unstuff reverses it)
            onOpHeld4(trophy.param(stuffedForm)) { invReplaceSlot(inv, it.slot, 1, trophy) }
        }
    }

    // UNVERIFIED: every expression of hers and the player's (the wiki transcript has the words alone)
    private suspend fun Dialogue.greet() {
        chatNpc(quiz, "Oh, hello. Have you got something you want preserving?")
        when (choice3("Yes please", 1, "Not right now", 2, "What?", 3)) {
            1 -> {
                chatPlayer(happy, "Yes please.")
                chatNpc(happy, "Give it to me to look at then.")
            }
            2 -> {
                chatPlayer(neutral, "Not right now.")
                chatNpc(neutral, "Well, you go kill things so I can stuff them, eh?")
            }
            else -> {
                chatPlayer(quiz, "What?")
                chatNpc(
                    neutral,
                    "If you bring me a monster head or a very big fish, I can preserve it for you so you " +
                        "can mount it in your house.",
                )
                chatNpc(
                    happy,
                    "I hear there are all sorts of exotic creatures in the Slayer Tower -- I'd like a " +
                        "chance to stuff one of them!",
                )
            }
        }
    }

    private suspend fun Dialogue.inspect(item: ItemServerType, slot: Int) {
        when {
            item.isCategoryType(TROPHY) -> {
                remark(item)
                offer(item, slot)
            }
            item.isCategoryType(RAW_FISH) -> {
                chatNpc(neutral, "That's a pretty ordinary fish, isn't it? Not really worth preserving.")
                chatPlayer(sad, "You should have seen the one that got away!")
            }
            item.gameval == "obj.raw_chicken" ->
                chatNpc(laugh, "Killing a chicken is hardly worth boasting about!")
            else -> chatNpc(neutral, "Don't be silly, I can't preserve that!")
        }
    }

    private suspend fun Dialogue.remark(trophy: ItemServerType) {
        when (trophy.gameval) {
            "obj.poh_trophydrop_bass" -> chatNpc(happy, "That's a mighty fine sea bass you've caught there.")
            "obj.poh_trophydrop_swordfish" -> chatNpc(worried, "Don't point that thing at me!")
            "obj.poh_trophydrop_harpoonfish" ->
                chatNpc(shocked, "Goodness me! That thing's more of a weapon than a fish!")
            "obj.poh_trophydrop_shark" ->
                chatNpc(
                    happy,
                    "That's quite a fearsome shark! You've done everyone a service by removing it from the sea!",
                )
            "obj.poh_trophydrop_crawlinghand" -> chatNpc(happy, "That's a very fine crawling hand.")
            "obj.poh_trophydrop_cockatrice" ->
                chatNpc(happy, "A cockatrice! Beautiful, isn't it? Look at the plumage!")
            "obj.poh_trophydrop_basilisk" ->
                chatNpc(
                    happy,
                    "My, he's a scary-looking fellow, isn't he? He'll look good on your wall!",
                )
            "obj.poh_trophydrop_kurask" -> chatNpc(happy, "A kurask? Splendid! Look at those horns!")
            "obj.poh_trophydrop_abyssaldemon" -> {
                chatNpc(shocked, "Goodness, an abyssal demon!")
                chatNpc(
                    neutral,
                    "See how it's still glowing? I'll have to use some magic to preserve that.",
                )
            }
            "obj.poh_trophydrop_kbd" -> {
                chatNpc(shocked, "Three?! This must be a King Black Dragon!")
                chatNpc(
                    neutral,
                    "I'll have to get out my heavy duty tools -- this skin's as tough as iron!",
                )
            }
            "obj.poh_trophydrop_kalphitequeen" -> {
                chatNpc(shocked, "That must be the biggest kalphite I've ever seen!")
                insectsAreTricky()
            }
            "obj.poh_pitydrop_kalphitequeen" -> {
                chatNpc(
                    neutral,
                    "That's not the most impressive head I've seen but I think I can just about manage this one.",
                )
                insectsAreTricky()
            }
            "obj.vorkath_head" ->
                chatNpc(
                    neutral,
                    "This blue dragon smells like it's been dead for a remarkably long time. Even by my " +
                        "standards, it smells awful.",
                )
            "obj.poh_alchemical_hydra_head" ->
                chatNpc(
                    neutral,
                    "This hydra looks like it might fall to pieces soon. I'll have to be careful to " +
                        "preserve it properly.",
                )
        }
    }

    private suspend fun Dialogue.insectsAreTricky() {
        chatNpc(neutral, "Preserving insects is always tricky. I'll have to be careful...")
    }

    private suspend fun Dialogue.offer(trophy: ItemServerType, slot: Int) {
        chatNpc(neutral, "I can preserve that for you for ${trophy.cost.formatAmount} coins.")
        if (invTotal(player.inv, COINS) < trophy.cost) {
            chatPlayer(neutral, "Maybe another time.")
            return
        }
        if (!choice2("Yes please", true, "No thanks", false)) {
            chatPlayer(neutral, "No thanks.")
            chatNpc(neutral, "All right, come back if you change your mind, eh?")
            return
        }
        chatPlayer(happy, "Yes please.")
        if (stuff(player, trophy, slot)) {
            chatNpc(happy, "There you go!")
        }
    }

    fun stuff(player: Player, trophy: ItemServerType, slot: Int): Boolean =
        player
            .invTransaction(player.inv) {
                val inv = select(player.inv)
                delete(inv, COINS.asRSCM(RSCMType.OBJ), count = trophy.cost)
                delete(inv, trophy.id, count = 1, slot = slot)
                add(inv, trophy.param(stuffedForm).id, count = 1, slot = slot)
            }
            .success

    private companion object {
        const val TAXIDERMIST = "npc.poh_taxidermist"
        const val TROPHY = "category.poh_trophy"
        const val RAW_FISH = "category.raw_fish"
        const val COINS = "obj.coins"
    }
}
