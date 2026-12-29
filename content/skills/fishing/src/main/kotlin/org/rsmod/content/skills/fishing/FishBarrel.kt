package org.rsmod.content.skills.fishing

import dev.openrune.ServerCacheManager
import dev.openrune.types.ItemServerType
import dev.openrune.types.enums.enum
import org.rsmod.api.attr.AttributeKey
import org.rsmod.game.entity.Player

internal object FishBarrel {
    const val BARREL_CLOSED: String = "obj.fish_barrel_closed"
    const val BARREL_OPEN: String = "obj.fish_barrel_open"
    const val SACK_CLOSED: String = "obj.fish_sack_barrel_closed"
    const val SACK_OPEN: String = "obj.fish_sack_barrel_open"
    const val CAPACITY: Int = 28

    val CONTENTS: AttributeKey<MutableMap<String, Int>> = AttributeKey(persistenceKey = "fish_barrel")

    private val EXCEPTIONS = enum<ItemServerType, Boolean>("fish_barrel_exceptions")

    fun stores(type: ItemServerType): Boolean =
        EXCEPTIONS[type] ?: (type.isCategoryType("category.raw_fish") && !type.isStackable)

    fun contents(player: Player): MutableMap<String, Int> =
        player.attr.getOrPut(CONTENTS) { mutableMapOf() }

    fun freeSpace(player: Player): Int =
        (CAPACITY - (player.attr[CONTENTS]?.values?.sum() ?: 0)).coerceAtLeast(0)

    fun deposit(player: Player, obj: String, amount: Int) {
        val contents = contents(player)
        contents[obj] = (contents[obj] ?: 0) + amount
    }

    fun takesIncoming(player: Player, obj: String): Boolean =
        isOpen(player) && freeSpace(player) > 0 && ServerCacheManager.getItem(obj)?.let(::stores) == true

    private fun isOpen(player: Player): Boolean =
        player.worn.physicalCount(SACK_OPEN) > 0 ||
            player.inv.physicalCount(SACK_OPEN) > 0 ||
            player.inv.physicalCount(BARREL_OPEN) > 0
}
