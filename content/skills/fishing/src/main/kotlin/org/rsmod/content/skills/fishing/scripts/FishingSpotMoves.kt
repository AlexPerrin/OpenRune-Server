package org.rsmod.content.skills.fishing.scripts

import jakarta.inject.Inject
import org.rsmod.api.player.clearInteractionRoute
import org.rsmod.api.random.GameRandom
import org.rsmod.api.repo.world.WorldRepository
import org.rsmod.api.script.onAiContentTimer
import org.rsmod.api.script.onEvent
import org.rsmod.api.table.fishing.FishingAreaRow
import org.rsmod.api.table.fishing.FishingSpotDefRow
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.NpcList
import org.rsmod.game.entity.PlayerList
import org.rsmod.game.entity.npc.NpcStateEvents
import org.rsmod.game.interact.InteractionNpc
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext
import org.rsmod.routefinder.collision.CollisionFlagMap

class FishingSpotMoves
@Inject
constructor(
    private val random: GameRandom,
    private val collision: CollisionFlagMap,
    private val npcList: NpcList,
    private val playerList: PlayerList,
    private val worldRepo: WorldRepository,
) : PluginScript() {

    private var areas: List<FishingAreaRow> = emptyList()

    override fun ScriptContext.startup() {
        areas = FishingAreaRow.all()
        onEvent<NpcStateEvents.Create> { areaOf(npc)?.let { stay(npc, it) } }
        for (spot in FishingSpotDefRow.all()) {
            onAiContentTimer(spot.content) { areaOf(npc)?.let { move(npc, it) } }
        }
    }

    private fun areaOf(npc: Npc): FishingAreaRow? = areas.firstOrNull { npc.isSpotOf(it) }

    private fun Npc.isSpotOf(area: FishingAreaRow): Boolean =
        area.npcs.any { it.id == type.id } && coords in area.tiles

    private fun stay(npc: Npc, area: FishingAreaRow) {
        npc.aiTimer(random.of(area.minStay, area.maxStay))
    }

    private fun move(due: Npc, area: FishingAreaRow) {
        stay(due, area)
        val spots = npcList.filter { it.isSpotOf(area) }
        val spot = if (area.anySpot) random.pick(spots) else due
        val taken = spots.filter { area.anySpot || it.aiTimer != 1 }.map { it.coords }
        val free = area.tiles - taken.toSet()
        val dest = pickTile(area, spot.coords, free) ?: return

        for (player in playerList) {
            if ((player.interaction as? InteractionNpc)?.target === spot) {
                player.clearInteractionRoute()
            }
        }
        repeat(area.sounds) { worldRepo.soundArea(spot.coords, "synth.fish_swim") }
        spot.spawnCoords = dest
        if (area.leaps) spot.telejump(collision, dest) else spot.teleport(collision, dest)
        if (area.flyingFishRate > 0) {
            spot.hasFlyingFish = random.of(area.flyingFishRate) == 0
        }
    }

    private fun pickTile(area: FishingAreaRow, from: CoordGrid, free: List<CoordGrid>): CoordGrid? {
        val next = area.tiles[(area.tiles.indexOf(from) + 1) % area.tiles.size]
        val goesOn = next in free && random.of(100) < area.nextChance
        return if (goesOn) next else random.pickOrNull(free)
    }
}
