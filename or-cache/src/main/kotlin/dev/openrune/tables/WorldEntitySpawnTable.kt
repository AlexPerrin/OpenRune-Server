package dev.openrune.tables

import dev.openrune.definition.dbtables.dbTable
import dev.openrune.definition.util.VarType
import dev.openrune.pack.columnCoord
import org.rsmod.map.CoordGrid

object WorldEntitySpawnTable {

    const val WORLD_ENTITY = 0
    const val COORD = 1
    const val ANGLE = 2
    const val TEMPLATE = 3
    const val ZONE_WIDTH = 4
    const val ZONE_LENGTH = 5
    const val DECK_LEVEL = 6

    fun spawns() = dbTable("dbtable.world_entity_spawn", serverOnly = true) {
        column("world_entity", WORLD_ENTITY, VarType.INT)
        column("coord", COORD, VarType.COORDGRID)
        column("angle", ANGLE, VarType.INT)
        column("template", TEMPLATE, VarType.COORDGRID)
        column("zone_width", ZONE_WIDTH, VarType.INT)
        column("zone_length", ZONE_LENGTH, VarType.INT)
        column("deck_level", DECK_LEVEL, VarType.INT)

        row("dbrow.world_entity_spawn_port_sarim_raft") {
            columnRSCM(WORLD_ENTITY, "worldentity.sailing_raft")
            columnCoord(COORD, CoordGrid(3053, 3193))
            column(ANGLE, 0)
            columnCoord(TEMPLATE, CoordGrid(3840, 6456))
            column(ZONE_WIDTH, 1)
            column(ZONE_LENGTH, 1)
            column(DECK_LEVEL, 1)
        }
    }
}
