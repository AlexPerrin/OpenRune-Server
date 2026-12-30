package org.rsmod.content.interfaces.xpdrops.pack

import dev.openrune.definition.dbtables.DBTable
import dev.openrune.pack.PluginPack

class XpDropsPluginPack : PluginPack() {
    override fun dbTables(): List<DBTable> = listOf(XpDropsGoalTable.goals())
}
