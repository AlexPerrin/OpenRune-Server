package org.rsmod.content.skills.hunter.pack

import dev.openrune.definition.constants.ConstantProvider
import dev.openrune.definition.dbtables.dbTable
import dev.openrune.definition.util.VarType
import org.rsmod.map.CoordGrid

object CropCircleTable {
    private const val FIELDS = 0
    private const val LOCS = 1

    private val ROTATION =
        listOf(
            field(2953, 3444, entered = 1),
            field(2582, 3104, entered = 2),
            field(3115, 3273, entered = 19),
            field(2978, 3216, entered = 4),
            field(3141, 3461, entered = 5),
            field(1302, 3711, entered = 6),
            field(1738, 3533, entered = 7),
            field(3810, 2852, entered = 8),
            field(2195, 3402, entered = 9),
            field(2819, 3470, entered = 10),
            field(2435, 3472, entered = 11),
            field(2808, 3200, entered = 12),
            field(3703, 2975, entered = 13),
            field(2896, 3406, entered = 14),
            field(1660, 3636, entered = 15),
            field(3160, 3299, entered = 16),
            field(1396, 2902, entered = 17),
            field(2647, 3348, entered = 18),
            field(3212, 3345, entered = 3),
            field(2538, 3845, entered = 20),
            field(1674, 3049, entered = 21),
        )

    private val CIRCLE =
        listOf(
            loc("loc.ii_magic_wheat_bl", dx = -1, dz = -1, angle = 2),
            loc("loc.ii_magic_wheat_mr", dx = -1, dz = 0, angle = 2),
            loc("loc.ii_magic_wheat_bm", dx = -1, dz = 1, angle = 0),
            loc("loc.ii_magic_wheat_bm", dx = 0, dz = -1, angle = 0),
            loc("loc.ii_magic_wheat_m", dx = 0, dz = 0, angle = 0),
            loc("loc.ii_magic_wheat_bm", dx = 0, dz = 1, angle = 2),
            loc("loc.ii_magic_wheat_br", dx = 1, dz = -1, angle = 0),
            loc("loc.ii_magic_wheat_mr", dx = 1, dz = 0, angle = 0),
            loc("loc.ii_magic_wheat_bl", dx = 1, dz = 1, angle = 2),
        )

    fun cropCircles() =
        dbTable("dbtable.hunter_crop_circles", serverOnly = true) {
            column("fields", FIELDS, VarType.COORDGRID, VarType.INT)
            column("locs", LOCS, VarType.LOC, VarType.INT, VarType.INT, VarType.INT)

            row("dbrow.hunter_crop_circles") {
                column(FIELDS, ROTATION.flatten())
                column(LOCS, CIRCLE.flatten())
            }
        }

    private fun field(x: Int, z: Int, entered: Int) = listOf(CoordGrid(x, z, 0).packed, entered)

    private fun loc(type: String, dx: Int, dz: Int, angle: Int) =
        listOf(ConstantProvider.getMapping(type), dx, dz, angle)
}
