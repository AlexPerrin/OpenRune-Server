package org.rsmod.content.areas.city.falador.npcs

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.vars.intVarp
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.shops.Shops
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.game.entity.Player
import org.rsmod.objtx.TransactionResult
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

private val Player.killScore by intVarp("varp.white_knight_kill_score")

internal fun Player.buyWhiteArmour(obj: String, price: Int): TransactionResult.Err? =
    invTransaction(inv) {
        val inventory = select(inv)
        delete {
            from = inventory
            this.obj = "obj.coins".asRSCM(RSCMType.OBJ)
            strictCount = price
        }
        insert {
            into = inventory
            this.obj = obj.asRSCM(RSCMType.OBJ)
            strictCount = 1
        }
    }.err

class SirVyvin @Inject constructor(private val shops: Shops) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.sir_vyvin") { startDialogue(it.npc) { sirVyvin() } }
    }

    private suspend fun Dialogue.sirVyvin() {
        chatPlayer(happy, "Hello.")
        chatNpc(neutral, "Greetings traveller.")
        when (
            choice3(
                "Do you have anything to trade?",
                1,
                "Why are there so many knights in this city?",
                2,
                "Can I just distract you for a minute?",
                3,
            )
        ) {
            1 -> trade()
            2 -> {
                chatPlayer(quiz, "Why are there so many knights in this city?")
                chatNpc(
                    neutral,
                    "We are the White Knights of Falador. We are the most powerful order of " +
                        "knights in the land. We are helping the king Vallance rule the kingdom " +
                        "as he is getting old and tired.",
                )
            }
            else -> distract()
        }
    }

    private suspend fun Dialogue.trade() {
        chatPlayer(quiz, "Do you have anything to trade?")
        if (!QuestRequirements.hasReached(player, WANTED, "varbit.wanted_main", WANTED_COMPLETE)) {
            chatNpc(neutral, "No, I'm sorry.")
            return
        }
        val score = player.killScore
        when {
            score >= MASTER -> {
                chatNpc(happy, "Well of course! I AM the White Knights armourer after all!")
                chatNpc(
                    happy,
                    "And for a dedicated White Knight to have reached Master level like " +
                        "yourself, you get only the very best of all equipment available!",
                )
                player.openArmoury("White Knight Master Armoury", "inv.whiteknight_armoury6")
            }
            score >= ADEPT -> {
                chatNpc(
                    happy,
                    "And it is so very rare that I see any White Knight who has reached Adept " +
                        "level!",
                )
                player.openArmoury("White Knight Adept Armoury", "inv.whiteknight_armoury5")
            }
            score >= NOBLE -> {
                chatNpc(
                    happy,
                    "And may I say what a pleasure it is to serve any Knight who has achieved " +
                        "Noble level!",
                )
                player.openArmoury("White Knight Noble Armoury", "inv.whiteknight_armoury4")
            }
            score >= PAGE -> {
                chatNpc(
                    happy,
                    "You've reached Page level, that shows a bit of dedication you know! Your " +
                        "available equipment will reflect that!",
                )
                player.openArmoury("White Knight Page Armoury", "inv.whiteknight_armoury3")
            }
            score >= PEON -> {
                chatNpc(
                    neutral,
                    "You are at Peon level within the White Knights, not much to choose from I'm " +
                        "afraid.",
                )
                player.openArmoury("White Knight Peon Armoury", "inv.whiteknight_armoury2")
            }
            score >= NOVICE -> noviceSale()
            else -> unranked()
        }
    }

    private suspend fun Dialogue.unranked() {
        chatNpc(
            neutral,
            "Well, maybe I do, but you need to prove yourself worthy as a White Knight before I " +
                "will sell you anything.",
        )
        chatPlayer(quiz, "And how can I do that?")
        chatNpc(neutral, "Kill Black Knights and make sure you don't kill any White Knights!")
        chatPlayer(neutral, "Well, okay then.")
    }

    private suspend fun Dialogue.noviceSale() {
        chatNpc(
            neutral,
            "You are currently at Novice level within the White Knights, so your access to " +
                "equipment is limited.",
        )
        chatNpc(
            neutral,
            "I can sell you a White Knight Chainmail body for 1440 coins, and White Platemail " +
                "legs for 1920 coins.",
        )
        when (
            choice3(
                "White Chainmail Body",
                1,
                "White Chainmail Legs",
                2,
                "Nothing",
                3,
                title = "What would you like to buy?",
            )
        ) {
            1 -> sell("obj.white_chainbody", CHAINBODY_PRICE)
            2 -> sell("obj.white_platelegs", PLATELEGS_PRICE)
            else -> chatPlayer(neutral, "No thanks.")
        }
    }

    private fun Dialogue.sell(obj: String, price: Int) {
        when (player.buyWhiteArmour(obj, price)) {
            null -> Unit
            TransactionResult.NotEnoughSpace ->
                access.mes("You don't have enough inventory space.")
            else -> access.mes("You don't have enough coins.")
        }
    }

    private suspend fun Dialogue.distract() {
        chatPlayer(
            happy,
            "Can I just talk to you very slowly for a few minutes, while I distract you, so " +
                "that my friend over there can do something while you're busy being distracted " +
                "by me?",
        )
        chatNpc(confused, "... ...what?")
        chatNpc(
            confused,
            "I'm... not sure what you're asking me... you want to join the White Knights?",
        )
        chatPlayer(happy, "Nope. I'm just trying to distract you.")
        chatNpc(confused, "... ...you are very odd.")
        chatPlayer(happy, "So can I distract you some more?")
        chatNpc(confused, "... ...I don't think I want to talk to you anymore.")
        chatPlayer(happy, "Ok. My work here is done. 'Bye!")
    }

    private fun Player.openArmoury(title: String, inv: String) {
        shops.open(
            player = this,
            title = title,
            shopInv = inv,
            buyPercentage = 100.0,
            sellPercentage = 100.0,
            changePercentage = 0.0,
        )
    }

    private companion object {
        const val WANTED = "quest_wanted"
        const val WANTED_COMPLETE = 11
        const val NOVICE = 100
        const val PEON = 200
        const val PAGE = 300
        const val NOBLE = 500
        const val ADEPT = 800
        const val MASTER = 1300
        const val CHAINBODY_PRICE = 1440
        const val PLATELEGS_PRICE = 1920
    }
}
