package org.rsmod.content.skills.fishing

import jakarta.inject.Singleton
import org.rsmod.api.player.output.ClientScripts
import org.rsmod.game.entity.Player

@Singleton
class FishingLootTracker {
    private var eventId = 0

    internal fun track(player: Player, source: Int, obj: Int, count: Int) {
        eventId = if (eventId == Int.MAX_VALUE) 1 else eventId + 1
        val event = eventId
        player.afterInventoryUpdates {
            ClientScripts.lootTrackerAddCustomSource(player, source, event, FISHING_LOOT)
            ClientScripts.lootTrackerAddCustomLoot(player, source, event, obj, count)
        }
    }

    private companion object {
        const val FISHING_LOOT = 9
    }
}
