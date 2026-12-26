package org.rsmod.content.areas.misc.zanaris.npcs

import dev.openrune.ServerCacheManager
import dev.openrune.types.hunt.HuntVis
import jakarta.inject.Inject
import org.rsmod.api.hunt.NpcSearch
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onObjTaken
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpcU
import org.rsmod.game.obj.Obj
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class FairyChef @Inject constructor(private val npcSearch: NpcSearch) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1(CHEF) { startDialogue(it.npc) { cakeInTheOven() } }
        val chef = checkNotNull(ServerCacheManager.getNpc(CHEF)) { CHEF }
        val certificate = checkNotNull(ServerCacheManager.getItem(CERTIFICATE)) { CERTIFICATE }
        onOpNpcU(chef, certificate) { startDialogue(it.npc) { showCertificate() } }
        onObjTaken(CHOCOLATE_BAR) { chocolateTaken(it.obj) }
    }

    private suspend fun ProtectedAccess.chocolateTaken(bar: Obj) {
        if (bar.coords != CHOCOLATE_TILE || bar.nullableOwnerId != null) {
            return
        }
        val chef = npcFind(bar.coords, CHEF, CHEF_RADIUS, HuntVis.Off, npcSearch) ?: return
        startDialogue(chef) { thatsMyChocolate() }
    }

    private suspend fun Dialogue.cakeInTheOven() {
        chatNpc(
            happy,
            "'Ello, sugar. I'm afraid I can't gossip right now, I've got a cake in the oven.",
        )
    }

    private suspend fun Dialogue.thatsMyChocolate() {
        chatNpc(angry, "Oi you! Did you think I didn't see that? That's my chocolate bar, that is!")
        chatPlayer(worried, "Oh, sorry. I didn't realise it belonged to anybody.")
        chatNpc(happy, "That's alright, honey. You look a bit thin anyway. Take it if you need it.")
    }

    private suspend fun Dialogue.showCertificate() {
        objbox(CERTIFICATE, "You show the certificate to the Fairy chef.")
        chatPlayer(quiz, "Do you know what these strange marks mean?")
        chatNpc(
            neutral,
            "Sorry dearie, no, but I have seen a sign with similar marks near the mysterious " +
                "ruins. You know, the ones that lead you to the Cosmic Rune Altar.",
        )
    }

    private companion object {
        const val CHEF = "npc.fairy_chef"
        const val CHOCOLATE_BAR = "obj.chocolate_bar"
        const val CERTIFICATE = "obj.fairytale2_nuffs_certificate"
        const val CHEF_RADIUS = 10
        val CHOCOLATE_TILE = CoordGrid(2384, 4440)
    }
}
