package org.rsmod.content.other.greegrees.pack

import dev.openrune.definition.dbtables.DBTable
import dev.openrune.pack.PluginPack

class GreegreesPluginPack : PluginPack() {
    override fun dbTables(): List<DBTable> = listOf(GreegreesTable.greegrees())
}
