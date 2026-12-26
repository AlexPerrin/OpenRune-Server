package org.rsmod.content.areas.city.prifddinas.npcs

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.api.invtx.add
import org.rsmod.api.invtx.delete
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpNpc1
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class Anwen : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.prif_silk") { startDialogue(it.npc) { anwen() } }
    }

    private suspend fun Dialogue.anwen() {
        if (access.invTotal(access.inv, SILK) > 0) {
            haggle()
            return
        }
        chatNpc(neutral, "I buy silk. If you ever want to sell any silk, bring it here.")
        val noted = access.invTotal(access.inv, NOTED_SILK)
        if (noted > 0) {
            refuseNoted(noted)
        }
    }

    private suspend fun Dialogue.refuseNoted(noted: Int) {
        chatPlayer(quiz, "I've got some silk here. Will you buy it?")
        chatNpc(quiz, "Silk? You're not carrying any silk.")
        chatPlayer(neutral, "Yes I am.")
        chatNpc(
            neutral,
            "No, you're carrying $noted bits of paper that say they can be exchanged for silk at " +
                "a bank or general store. I'm not buying those. Fetch me some real silk, then " +
                "we'll trade.",
        )
        chatPlayer(sad, "Oh, alright.")
    }

    private suspend fun Dialogue.haggle() {
        chatPlayer(happy, "Hello. I have some fine silk from far away to sell to you.")
        chatNpc(
            quiz,
            "Ah I may be interested in that. What sort of price were you looking at per piece of " +
                "silk?",
        )
        val asked = choice4("20 coins.", 20, "80 coins.", 80, "120 coins.", 120, "200 coins.", 200)
        chatPlayer(neutral, "$asked coins.")
        when (asked) {
            20 -> {
                chatNpc(happy, "Ok suits me.")
                sell(20)
            }
            80 -> askedEighty()
            120 -> askedOneHundredAndTwenty()
            else ->
                chatNpc(
                    angry,
                    "Don't be ridiculous! That is far too much. You insult me with that price.",
                )
        }
    }

    private suspend fun Dialogue.askedEighty() {
        chatNpc(quiz, "80 coins? That's a bit steep! How about 40 coins?")
        val price =
            choice3(
                "Ok, 40 sounds good.",
                40,
                "50, and that's my final price.",
                50,
                "No, that is not enough.",
                null,
            )
        when (price) {
            40 -> chatPlayer(happy, "Ok, 40 sounds good.")
            50 -> {
                chatPlayer(neutral, "50, and that's my final price.")
                chatNpc(happy, "Done.")
            }
            else -> chatPlayer(neutral, "No, that is not enough.")
        }
        price?.let { sell(it) }
    }

    private suspend fun Dialogue.askedOneHundredAndTwenty() {
        chatNpc(
            neutral,
            "You'll never get that much for it. I'll be generous and give you 50 for it.",
        )
        val price =
            choice3(
                "Ok, I guess 50 will do.",
                50,
                "I'll give it to you for 60.",
                60,
                "No, that is not enough.",
                null,
            )
        when (price) {
            50 -> chatPlayer(neutral, "Ok, I guess 50 will do.")
            60 -> {
                chatPlayer(neutral, "I'll give it to you for 60.")
                chatNpc(neutral, "You drive a hard bargain, but I guess that will have to do.")
            }
            else -> chatPlayer(neutral, "No, that is not enough.")
        }
        price?.let { sell(it) }
    }

    private fun Dialogue.sell(price: Int) {
        val count = access.invTotal(access.inv, SILK)
        if (count > 0 && !access.sellSilk(count, price)) {
            access.mes("You don't have enough inventory space.")
        }
    }

    private fun ProtectedAccess.sellSilk(count: Int, price: Int): Boolean =
        player
            .invTransaction(inv) {
                val target = select(inv)
                delete(target, SILK.asRSCM(RSCMType.OBJ), count)
                add(target, COINS.asRSCM(RSCMType.OBJ), count * price)
            }
            .success

    private companion object {
        private const val SILK = "obj.silk"
        private const val NOTED_SILK = "obj.cert_silk"
        private const val COINS = "obj.coins"
    }
}
