package org.rsmod.content.skills.mining.scripts

import jakarta.inject.Inject
import org.rsmod.api.player.events.skilling.SkillingProductPrepareEvent
import org.rsmod.api.player.events.skilling.SkillingProductSource
import org.rsmod.api.player.stat.miningLvl
import org.rsmod.api.random.GameRandom
import org.rsmod.api.script.onEvent
import org.rsmod.api.table.InfernalToolsRow
import org.rsmod.api.table.mining.MiningRocksRow
import org.rsmod.content.skills.infernal.InfernalProducts
import org.rsmod.content.skills.infernal.InfernalToolCharges.Companion.INFERNAL_PICKAXE
import org.rsmod.content.skills.mining.configs.miningXp
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class MiningProductPrepareScript
@Inject
constructor(private val random: GameRandom, private val infernal: InfernalProducts) : PluginScript() {
    override fun ScriptContext.startup() {
        onEvent<SkillingProductPrepareEvent> {
            val source = product.source as? SkillingProductSource.Mining ?: return@onEvent
            applyEssenceUpgrade()
            applyBraceletOfClay(source.rockData)
            applySandstoneOrGranite(source.rockData)
            infernal.consume(product, InfernalToolsRow.getRow(INFERNAL_PICKAXE))
        }
    }

    private fun SkillingProductPrepareEvent.applyEssenceUpgrade() {
        if (product.item == "obj.blankrune" && product.player.miningLvl >= 30) {
            product.item = "obj.blankrune_high"
        }
    }

    private fun SkillingProductPrepareEvent.applyBraceletOfClay(data: MiningRocksRow) {
        if ("obj.jewl_bracelet_of_clay" !in product.player.worn) {
            return
        }
        if (product.item != "obj.clay" && product.item != "obj.softclay") {
            return
        }
        product.item = "obj.softclay"
        if (isSoftClayRock(data)) {
            product.count = 2
        }
    }

    private fun SkillingProductPrepareEvent.applySandstoneOrGranite(data: MiningRocksRow) {
        val ore = data.oreItem ?: return
        val xpMod = if (data.miningXp > 0) product.experience / data.miningXp else 1.0
        when (ore.gameval) {
            "obj.enakh_sandstone_tiny" -> {
                val (item, xp) = random.pick(SANDSTONE_SIZES)
                product.item = item
                product.experience = xp * xpMod
            }
            "obj.enakh_granite_tiny" -> {
                val (item, xp) = random.pick(GRANITE_SIZES)
                product.item = item
                product.experience = xp * xpMod
            }
            "obj.rubium_geode" -> {
                product.experience = random.of(10, 100).toDouble() * xpMod
            }
            "obj.blessed_bone_shard" -> {
                if (random.of(CALCIFIED_DEPOSIT_ODDS) == 0) {
                    product.item = "obj.calcified_deposit"
                    product.count = 1
                    product.experience = (data.miningXp + CALCIFIED_DEPOSIT_BONUS_XP) * xpMod
                } else {
                    product.count = random.of(1, 3)
                }
            }
        }
    }

    private fun isSoftClayRock(data: MiningRocksRow): Boolean {
        val ore = data.oreItem ?: return false
        return ore.gameval == "obj.softclay"
    }

    private companion object {
        private const val CALCIFIED_DEPOSIT_ODDS = 75
        private const val CALCIFIED_DEPOSIT_BONUS_XP = 3
        private val SANDSTONE_SIZES =
            listOf(
                "obj.enakh_sandstone_tiny" to 30.0,
                "obj.enakh_sandstone_small" to 40.0,
                "obj.enakh_sandstone_medium" to 50.0,
                "obj.enakh_sandstone_large" to 60.0,
            )

        private val GRANITE_SIZES =
            listOf(
                "obj.enakh_granite_tiny" to 50.0,
                "obj.enakh_granite_small" to 60.0,
                "obj.enakh_granite_medium" to 75.0,
            )
    }
}
