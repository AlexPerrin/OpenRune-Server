package org.rsmod.content.quest.area.varrock.gertrudescat

import jakarta.inject.Inject
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.random.GameRandom
import org.rsmod.api.repo.world.WorldRepository
import org.rsmod.api.script.onAiTimer
import org.rsmod.api.script.onOpNpc1
import org.rsmod.content.quest.area.varrock.gertrudescat.GertrudesCatQuest.Companion.FLUFFS_KITTEN
import org.rsmod.content.quest.area.varrock.gertrudescat.GertrudesCatQuest.Companion.STAGE_GAVE_SARDINE
import org.rsmod.game.entity.Npc
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class LumberYardCrates
@Inject
constructor(
    private val gertrudesCat: GertrudesCatQuest,
    private val random: GameRandom,
    private val worldRepo: WorldRepository,
) : PluginScript() {

    override fun ScriptContext.startup() {
        onAiTimer(MEW_CRATE) { npc.mewTimer() }
        onOpNpc1(MEW_CRATE) { searchCrate(it.npc) }
    }

    private fun Npc.mewTimer() {
        aiTimer(random.of(MEW_MIN_TICKS..MEW_MAX_TICKS))
        say("Mew!")
        worldRepo.soundArea(this, MEW_SOUND, radius = MEW_RADIUS)
    }

    private suspend fun ProtectedAccess.searchCrate(npc: Npc) {
        mes("You search the crate.")
        delay(1)
        faceEntitySquare(npc)
        vars[BUSY] = 1
        try {
            delay(3)
            takeKitten(npc)
        } finally {
            vars[BUSY] = 0
        }
    }

    private suspend fun ProtectedAccess.takeKitten(npc: Npc) {
        if (!holdsKitten(npc)) {
            mes("You find nothing.")
            return
        }
        if (inv.isFull()) {
            // UNVERIFIED: the line for a full inventory (no recording has one)
            mes("You find a kitten, but you have no room in your pack to carry it.")
            return
        }
        mesbox("You find a kitten! You carefully place it in your backpack.")
        invAdd(inv, FLUFFS_KITTEN)
    }

    private fun ProtectedAccess.holdsKitten(npc: Npc): Boolean =
        gertrudesCat.stage(player) == STAGE_GAVE_SARDINE &&
            inv.count(FLUFFS_KITTEN) == 0 &&
            crateIndex(npc) == player.fluffsKittenCrate

    private fun crateIndex(npc: Npc): Int =
        CRATES.indices.minByOrNull { npc.coords.chebyshevDistance(CRATES[it]) } ?: -1

    companion object {
        const val MEW_CRATE = "npc.kittens_mew"
        const val MEW_SOUND = "synth.kittens_mew"

        private const val BUSY = "varbit.busy"
        private const val MEW_MIN_TICKS = 20
        private const val MEW_MAX_TICKS = 45
        private const val MEW_RADIUS = 10

        val CRATES =
            listOf(
                CoordGrid(3298, 3514, 0),
                CoordGrid(3303, 3506, 0),
                CoordGrid(3305, 3500, 0),
                CoordGrid(3307, 3507, 0),
                CoordGrid(3310, 3499, 0),
                CoordGrid(3315, 3515, 0),
            )
    }
}
