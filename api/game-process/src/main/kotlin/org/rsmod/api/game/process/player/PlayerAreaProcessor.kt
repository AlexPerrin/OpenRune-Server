package org.rsmod.api.game.process.player

import dev.openrune.map.MapSingletons
import jakarta.inject.Inject
import org.rsmod.api.registry.region.RegionRegistry
import org.rsmod.events.EventBus
import org.rsmod.game.entity.Player
import org.rsmod.game.queue.EngineQueueCache
import org.rsmod.game.queue.EngineQueueList
import org.rsmod.game.queue.EngineQueueType
import org.rsmod.map.CoordGrid

public class PlayerAreaProcessor
@Inject
constructor(
    private val regions: RegionRegistry,
    private val eventBus: EventBus,
    private val queueCache: EngineQueueCache,
) {
    public fun process(player: Player) {
        player.processAreaChange()
    }

    private fun Player.processAreaChange() {
        // Area exit queues must be sent on the same cycle the player is queued to log out -
        // either via manual logout or forced disconnect.
        val forceExitAreas = pendingLogout || forceDisconnect

        val processAreas = forceExitAreas || coords != lastProcessedAreaCoord
        if (!processAreas) {
            return
        }
        lastProcessedAreaCoord = coords

        val normalizedCoords = normalizedCoords()
        pendingAreas.clear()
        if (!forceExitAreas) {
            MapSingletons.areaIndex.putAreasIncludingParents(normalizedCoords, pendingAreas)
        }

        val exited = activeAreas.filter { it !in pendingAreas }
        val entered = pendingAreas.filter { it !in activeAreas }

        activeAreas.clear()
        activeAreas.addAll(pendingAreas)

        for (area in exited) {
            if (queueCache.hasScript(EngineQueueType.AreaExit, area.toInt())) {
                engineQueueAreaExit(area)
            } else {
                observe(EngineQueueType.AreaExit, area)
            }
        }

        for (area in entered) {
            if (queueCache.hasScript(EngineQueueType.Area, area.toInt())) {
                engineQueueArea(area)
            } else {
                observe(EngineQueueType.Area, area)
            }
        }
    }

    private fun Player.observe(type: EngineQueueType, area: Short) {
        val queue = EngineQueueList.Queue(type.id, args = null, label = area.toInt())
        eventBus.observeEngineQueue(this, queue)
    }

    private fun Player.normalizedCoords(): CoordGrid =
        if (RegionRegistry.inWorkingArea(coords)) {
            regions.normalizeCoords(coords)
        } else {
            coords
        }
}
