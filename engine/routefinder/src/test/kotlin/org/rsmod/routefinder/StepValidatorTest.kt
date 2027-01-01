package org.rsmod.routefinder

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.rsmod.routefinder.collision.CollisionFlagMap
import org.rsmod.routefinder.flag.CollisionFlag

class StepValidatorTest {
    @ParameterizedTest
    @CsvSource(
        "2, -1, -1, 0, -1, E, true",
        "2, -1, -1, -1, 0, N, true",
        "2, -1, 1, 0, 2, E, true",
        "2, -1, 1, -1, 1, S, true",
        "2, 1, -1, 1, -1, W, true",
        "2, 1, -1, 2, 0, N, true",
        "2, 1, 1, 1, 2, W, true",
        "2, 1, 1, 2, 1, S, true",
        "3, -1, -1, 1, -1, E, true",
        "3, 1, 1, 3, 1, S, true",
        "1, -1, -1, -1, -1, E, false",
        "2, -1, -1, 0, -1, W, false",
        "2, -1, -1, -1, 0, S, false",
        "2, 1, 1, 1, 2, E, false",
        "2, 1, 1, 2, 1, N, false",
        "3, -1, -1, 0, -1, E, false",
        "3, 1, 1, 3, 2, S, false",
    )
    fun `a diagonal step is blocked by walls within the tiles stepped onto, not beside them`(
        size: Int,
        offsetX: Int,
        offsetZ: Int,
        wallX: Int,
        wallZ: Int,
        side: Char,
        travels: Boolean,
    ) {
        val x = 3204
        val z = 3204
        val collision = CollisionFlagMap()
        collision.allocateIfAbsent(x, z, 0)
        collision.add(x + wallX, z + wallZ, 0, WALLS.getValue(side))

        assertEquals(travels, StepValidator(collision).canTravel(0, x, z, offsetX, offsetZ, size))
    }

    private companion object {
        val WALLS =
            mapOf(
                'N' to CollisionFlag.WALL_NORTH,
                'E' to CollisionFlag.WALL_EAST,
                'S' to CollisionFlag.WALL_SOUTH,
                'W' to CollisionFlag.WALL_WEST,
            )
    }
}
