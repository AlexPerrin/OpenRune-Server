package org.rsmod.content.other.consumables.potion

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.mechanics.toxins.impl.PlayerDisease
import org.rsmod.api.mechanics.toxins.impl.PlayerPoison
import org.rsmod.api.mechanics.toxins.impl.PlayerVenom
import org.rsmod.api.player.interact.HeldInteractions
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onIfOverlayButton
import org.rsmod.api.script.onPlayerQueueWithArgs
import org.rsmod.api.table.PotionEffectRow
import org.rsmod.api.table.PotionRow
import org.rsmod.game.entity.Player
import org.rsmod.game.interact.HeldOp
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class HealthOrbScript @Inject constructor(private val interactions: HeldInteractions) :
    PluginScript() {
    private val poisonRemedies by lazy { poisonRemedies() }
    private val diseaseRemedies by lazy { diseaseRemedies() }

    override fun ScriptContext.startup() {
        for (orb in HEALTH_ORBS) {
            onIfOverlayButton(orb) { cureToxins() }
        }
        onPlayerQueueWithArgs<String>(NO_REMEDY_QUEUE) { mes(it.args) }
    }

    private suspend fun ProtectedAccess.cureToxins() {
        ifClose()
        if (player.isAccessProtected) {
            return
        }
        val poisoned = PlayerPoison.isPoisoned(player) || PlayerVenom.isEnvenomed(player)
        val diseased = PlayerDisease.isDiseased(player)
        if (!poisoned && !diseased) {
            return
        }
        val slot =
            (if (poisoned) player.remedySlot(poisonRemedies) else null)
                ?: if (diseased) player.remedySlot(diseaseRemedies) else null
        if (slot == null) {
            val toxin = if (poisoned) "poison" else "disease"
            player.queue(
                NO_REMEDY_QUEUE,
                1,
                "You haven't got anything capable of curing your $toxin.",
            )
            return
        }
        interactions.interact(this, player.inv, slot, player.consumeOp(slot) ?: return)
    }

    private fun Player.remedySlot(remedies: Map<Int, Remedy>): Int? =
        inv.indices
            .mapNotNull { slot -> remedies[inv[slot]?.id]?.let { slot to it } }
            .sortedWith(compareBy({ -it.second.strength }, { it.second.doses }))
            .firstOrNull()
            ?.first

    private fun Player.consumeOp(slot: Int): HeldOp? {
        val options = ServerCacheManager.getItem(inv[slot]?.id ?: return null)?.interfaceOptions
        return HeldOp[(options ?: return null).indexOfFirst { it == "Drink" || it == "Eat" } + 1]
    }

    private fun poisonRemedies(): Map<Int, Remedy> {
        val cures = PotionRow.all().filter { it.effect.poisonCure() != null }
        val ranked =
            cures
                .map { checkNotNull(it.effect.poisonCure()).rank() }
                .distinct()
                .sortedWith(compareBy({ it.first }, { it.second }))
        val potions = cures.map {
            it to ranked.indexOf(checkNotNull(it.effect.poisonCure()).rank()) + 1
        }
        return potions.toRemedies() + (VENOM_SACK.asRSCM(RSCMType.OBJ) to Remedy(0, 1))
    }

    private fun diseaseRemedies(): Map<Int, Remedy> =
        PotionRow.all()
            .filter { it.effect.handler == RelicymEffect.HANDLER || it.effect.curesDisease }
            .map { it to if (it.effect.curesDisease) 0 else 1 }
            .toRemedies()

    private fun List<Pair<PotionRow, Int>>.toRemedies(): Map<Int, Remedy> = buildMap {
        for ((potion, strength) in this@toRemedies) {
            potion.items.forEachIndexed { index, item ->
                put(item.id, Remedy(strength, potion.items.size - index))
            }
        }
    }

    private fun PotionEffectRow.poisonCure(): PotionEffectRow? =
        (listOf(this) + effects).firstOrNull {
            it.kind == PotionEffectService.KIND_POISON_CURE ||
                it.kind == PotionEffectService.KIND_VENOM_CURE
        }

    private fun PotionEffectRow.rank(): Pair<Int, Boolean> =
        poisonImmunity to (kind == PotionEffectService.KIND_VENOM_CURE)

    private data class Remedy(val strength: Int, val doses: Int)

    private companion object {
        const val NO_REMEDY_QUEUE = "queue.health_orb_no_remedy"
        const val VENOM_SACK = "obj.araxyte_venom_sack"

        val HEALTH_ORBS =
            listOf(
                "component.orbs:healthbutton",
                "component.orbs_nomap:healthbutton",
                "component.orbs_osm:healthbutton",
                "component.orbs_osm_nomap:healthbutton",
            )
    }
}
