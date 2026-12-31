package org.rsmod.content.skills.infernal

import jakarta.inject.Inject
import org.rsmod.api.enums.NamedEnums.infernal_tool_products
import org.rsmod.api.player.events.skilling.SkillingProduct
import org.rsmod.api.player.stat.statAdvance
import org.rsmod.api.random.GameRandom
import org.rsmod.api.stats.xpmod.XpModifiers
import org.rsmod.api.table.InfernalToolsRow

class InfernalProducts
@Inject
constructor(
    private val charges: InfernalToolCharges,
    private val random: GameRandom,
    private val xpMods: XpModifiers,
) {
    private val xpTenths: Map<String, Int> =
        infernal_tool_products.filterValuesNotNull().associate { it.key.internalName to it.value }

    fun consume(product: SkillingProduct, tool: InfernalToolsRow) {
        val xp = xpTenths[product.item] ?: return
        val player = product.player
        if (!charges.works(player, tool) || random.of(CONSUME_ODDS) != 0) {
            return
        }
        charges.spend(player, tool)
        val stat = tool.processStat.internalName
        player.statAdvance(stat, xp / 10.0 * product.count * xpMods.get(player, stat))
        // UNVERIFIED: the line of what was gathered is said all the same (guess)
        product.count = 0
    }

    private companion object {
        private const val CONSUME_ODDS = 3
    }
}
