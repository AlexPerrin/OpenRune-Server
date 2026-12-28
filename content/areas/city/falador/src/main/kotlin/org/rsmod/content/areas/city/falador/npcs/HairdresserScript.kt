package org.rsmod.content.areas.city.falador.npcs

import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc4
import org.rsmod.api.script.onOpNpc5
import org.rsmod.content.interfaces.makeover.Makeover
import org.rsmod.content.interfaces.makeover.MakeoverPage
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

private enum class Service(val page: MakeoverPage, val request: String, val brochure: String) {
    Haircut(
        page = MakeoverPage.Hair,
        request = "I'd like a haircut please.",
        brochure = "Please select the hairstyle you would like from this brochure. " +
            "I'll even throw in a free recolour.",
    ),
    Shave(
        page = MakeoverPage.FacialHair,
        request = "I'd like a shave please.",
        brochure = "Please select the facial hair you would like from this brochure. " +
            "I'll even throw in a free recolour.",
    ),
}

class HairdresserScript : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1(HAIRDRESSER) { startDialogue(it.npc) { hairdresser() } }
        onOpNpc4(HAIRDRESSER) { Makeover.open(this, MakeoverPage.Hair) }
        onOpNpc5(HAIRDRESSER) { Makeover.open(this, MakeoverPage.FacialHair) }
    }

    private suspend fun Dialogue.hairdresser() {
        chatNpc(
            happy,
            "Good afternoon. In need of a haircut are we? Currently we're offering this service " +
                "for free!",
        )
        val service =
            choice3(
                Service.Haircut.request,
                Service.Haircut,
                Service.Shave.request,
                Service.Shave,
                "No thank you.",
                null,
                title = "Select an option",
            )
        if (service == null) {
            chatPlayer(neutral, "No thank you.")
            chatNpc(neutral, "Very well. Come back if you change your mind.")
            return
        }
        chatPlayer(happy, service.request)
        chatNpc(happy, service.brochure)
        Makeover.open(access, service.page)
    }

    private companion object {
        const val HAIRDRESSER = "npc.hairdresser"
    }
}
