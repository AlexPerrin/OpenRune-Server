package org.rsmod.content.interfaces.grandexchange

import dev.openrune.ServerCacheManager
import dev.openrune.types.ItemServerType

object BuyLimits {
    const val PERIOD_MILLIS = 4 * 60 * 60 * 1000L

    fun of(type: ItemServerType): Int? {
        val limits = checkNotNull(ServerCacheManager.getEnum("enum.ge_buy_limits"))
        return limits.values[type.id] as Int?
    }

    // UNVERIFIED: that only the doses of a drink share a limit (the wiki's one example of "some items").
    fun sharedObj(type: ItemServerType): String =
        sharedObj("enum.prepot_families_4dose", type)
            ?: sharedObj("enum.prepot_families_2dose", type)
            ?: type.gameval

    private fun sharedObj(families: String, type: ItemServerType): String? {
        val doses =
            checkNotNull(ServerCacheManager.getEnum(families))
                .values
                .values
                .mapNotNull { ServerCacheManager.getEnum(it as Int)?.values }
                .firstOrNull { family -> family.any { (dose, obj) -> dose as Int > 0 && obj == type.id } }
        return doses?.let { checkNotNull(ServerCacheManager.getItem(it.getValue(1) as Int)).gameval }
    }
}
