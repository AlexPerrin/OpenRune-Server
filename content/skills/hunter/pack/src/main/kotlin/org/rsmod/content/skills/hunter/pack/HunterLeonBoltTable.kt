package org.rsmod.content.skills.hunter.pack

import dev.openrune.definition.dbtables.dbTable
import dev.openrune.definition.util.VarType

object HunterLeonBoltTable {
    const val RECIPE = 0
    const val FEE = 1
    const val LABEL = 2

    fun leonBolts() =
        dbTable("dbtable.hunter_leon_bolts", serverOnly = true) {
            column("recipe", RECIPE, VarType.DBROW)
            column("fee", FEE, VarType.INT)
            column("label", LABEL, VarType.STRING)

            fun bolt(row: String, recipe: String, fee: Int, label: String) =
                row(row) {
                    columnRSCM(RECIPE, recipe)
                    column(FEE, fee)
                    column(LABEL, label)
                }

            bolt(
                "dbrow.hunter_leon_bolts_kebbit",
                "dbrow.fletching_huntingbow_bolts_from_huntingbeast_spike",
                20,
                "6 kebbit bolts",
            )
            bolt(
                "dbrow.hunter_leon_bolts_long",
                "dbrow.fletching_huntingbow_bigbolts_from_huntingbeast_bigspike",
                40,
                "6 long kebbit bolts",
            )
        }

    const val MATERIAL = 0
    const val PRODUCT = 1
    const val LEVEL = 2
    const val XP_TENTHS = 3
    const val TICKS = 4
    const val MADE = 5

    fun boltFletching() =
        dbTable("dbtable.hunter_bolt_fletching", serverOnly = true) {
            column("material", MATERIAL, VarType.OBJ)
            column("bolts", PRODUCT, VarType.OBJ)
            column("level", LEVEL, VarType.INT)
            column("xp_tenths", XP_TENTHS, VarType.INT)
            column("ticks", TICKS, VarType.INT)
            column("made", MADE, VarType.INT)

            fun recipe(row: String, material: String, bolts: String, level: Int, xpTenths: Int, ticks: Int) =
                row(row) {
                    columnRSCM(MATERIAL, material)
                    columnRSCM(PRODUCT, bolts)
                    column(LEVEL, level)
                    column(XP_TENTHS, xpTenths)
                    column(TICKS, ticks)
                    column(MADE, 12)
                }

            recipe("dbrow.hunter_bolt_fletching_sunlight", "obj.sunlight_antler", "obj.sunlight_antelope_bolt", 62, 100, 3)
            recipe("dbrow.hunter_bolt_fletching_moonlight", "obj.moonlight_antler", "obj.moonlight_antelope_bolt", 72, 121, 3)
        }
}
