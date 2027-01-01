package org.rsmod.content.skills.woodcutting.scripts

import jakarta.inject.Inject
import org.rsmod.api.player.events.skilling.SkillingProductPrepareEvent
import org.rsmod.api.player.events.skilling.SkillingProductSource
import org.rsmod.api.script.onEvent
import org.rsmod.api.table.InfernalToolsRow
import org.rsmod.content.skills.infernal.InfernalProducts
import org.rsmod.content.skills.infernal.InfernalToolCharges.Companion.INFERNAL_AXE
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class WoodcuttingProductPrepareScript @Inject constructor(private val infernal: InfernalProducts) :
    PluginScript() {
    override fun ScriptContext.startup() {
        onEvent<SkillingProductPrepareEvent> {
            if (product.source is SkillingProductSource.Woodcutting) {
                infernal.consume(product, InfernalToolsRow.getRow(INFERNAL_AXE))
            }
        }
    }
}
