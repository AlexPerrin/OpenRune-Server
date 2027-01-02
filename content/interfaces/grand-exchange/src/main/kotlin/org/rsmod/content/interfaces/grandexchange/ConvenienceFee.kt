package org.rsmod.content.interfaces.grandexchange

import dev.openrune.ServerCacheManager
import dev.openrune.types.ItemServerType

object ConvenienceFee {
    const val PER_MILLE = 20
    private const val MAX_PER_ITEM = 5_000_000L

    fun isExempt(type: ItemServerType): Boolean {
        val exempt = checkNotNull(ServerCacheManager.getEnum("enum.ge_tax_exempt"))
        return type.id in exempt.values
    }

    fun of(type: ItemServerType, price: Long): Long =
        if (isExempt(type)) 0 else minOf(price * PER_MILLE / 1000, MAX_PER_ITEM)
}
