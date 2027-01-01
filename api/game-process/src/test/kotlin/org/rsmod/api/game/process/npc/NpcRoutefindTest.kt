package org.rsmod.api.game.process.npc

import dev.openrune.types.NpcMode
import dev.openrune.types.NpcServerType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.parallel.ResourceLock
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.rsmod.api.route.StepFactory
import org.rsmod.events.EventBus
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.NpcAvatar
import org.rsmod.game.movement.RouteRequestPathingEntity
import org.rsmod.map.CoordGrid
import org.rsmod.routefinder.collision.CollisionFlagMap
import org.rsmod.routefinder.flag.CollisionFlag

@ResourceLock("ServerCacheManager")
class NpcRoutefindTest {
    private val start = CoordGrid(3204, 3204)
    private val collision =
        CollisionFlagMap().apply {
            allocateIfAbsent(start.x, start.z, start.level)
            add(start.x - 1, start.z, start.level, CollisionFlag.LOC)
        }
    private val movement = NpcMovementProcessor(collision, StepFactory(collision), EventBus())

    @ParameterizedTest
    @CsvSource("true, 0, -1", "false, 0, 0")
    fun `a blocked step to a diagonal target is only walked round by routefinding`(
        routefinds: Boolean,
        stepX: Int,
        stepZ: Int,
    ) {
        val npc = Npc(NpcServerType(id = 1, name = "test_npc", defaultMode = NpcMode.None), start)
        npc.currentMapClock = 1
        npc.routefindsToTarget = routefinds
        val target = NpcAvatar(1).apply { coords = start.translate(-1, -1) }
        npc.routeRequest = RouteRequestPathingEntity(target)

        movement.process(npc)

        assertEquals(start.translate(stepX, stepZ), npc.coords)
    }

    companion object {
        @BeforeAll
        @JvmStatic
        fun loadCache() = NpcScriptedWalkTest.loadCache()
    }
}
