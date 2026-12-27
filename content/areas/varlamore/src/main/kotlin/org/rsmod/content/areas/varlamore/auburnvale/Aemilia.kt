package org.rsmod.content.areas.varlamore.auburnvale

import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpNpc1
import org.rsmod.game.entity.Npc
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class Aemilia : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.soc_parent") { talk(it.npc) }
    }

    private suspend fun ProtectedAccess.talk(npc: Npc) =
        startDialogue(npc) { chatNpc(angry, "Please leave. We're not in the mood for visitors.") }
}
