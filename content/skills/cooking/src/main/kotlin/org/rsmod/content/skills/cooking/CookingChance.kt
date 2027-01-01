package org.rsmod.content.skills.cooking

import org.rsmod.api.table.cooking.CookingFoodsRow
import org.rsmod.map.CoordGrid

internal enum class RangeType {
    STANDARD,
    LUMBRIDGE,
    HOSIDIUS,
}

internal sealed interface CookingSurface {
    data class Fire(val coords: CoordGrid) : CookingSurface

    data class Range(val type: RangeType) : CookingSurface
}

private const val HOSIDIUS_BONUS = 12
private const val HOSIDIUS_ELITE_BONUS = 25

internal fun RangeType.bonus(kourendElite: Boolean): Int =
    when {
        this != RangeType.HOSIDIUS -> 0
        kourendElite -> HOSIDIUS_ELITE_BONUS
        else -> HOSIDIUS_BONUS
    }

internal fun CookingFoodsRow.canCookOn(surface: CookingSurface): Boolean =
    if (surface is CookingSurface.Range) range.isNotEmpty() else fire.isNotEmpty()

/** The low and high values of the success roll; the food must be cookable on [surface]. */
internal fun CookingFoodsRow.cookingChance(
    surface: CookingSurface,
    gauntlets: Boolean,
    kourendElite: Boolean,
): Pair<Int, Int> {
    val type = (surface as? CookingSurface.Range)?.type
    val (low, high) =
        when {
            gauntlets && this.gauntlets.isNotEmpty() -> this.gauntlets
            type == null -> fire
            type == RangeType.LUMBRIDGE && lumbridge.isNotEmpty() -> lumbridge
            else -> range
        }
    val bonus = type?.bonus(kourendElite) ?: 0
    return low + bonus to high + bonus
}
