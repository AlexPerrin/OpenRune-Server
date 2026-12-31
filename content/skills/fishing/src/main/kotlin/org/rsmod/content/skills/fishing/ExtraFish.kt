package org.rsmod.content.skills.fishing

import dev.openrune.ServerCacheManager
import org.rsmod.api.enums.NamedEnums.fishing_extra_fish_chances
import org.rsmod.api.player.events.skilling.SkillingProduct
import org.rsmod.api.player.protect.ProtectedAccess

private const val SPIRIT_FLAKES = "obj.spirit_flakes"

private val extraFishChances: Map<String, Int> =
    fishing_extra_fish_chances.filterValuesNotNull().associate { it.key.internalName to it.value }

internal fun ProtectedAccess.hasRoomFor(item: String): Boolean =
    !inv.isFull() ||
        FishBarrel.takesIncoming(player, item) ||
        (inv.physicalCount(item) > 0 && ServerCacheManager.getItem(item)?.isStackable == true)

internal fun ProtectedAccess.rollExtraFish(
    caught: SkillingProduct,
    award: (SkillingProduct) -> Int?,
): Int {
    val hasFlakes = invDel(inv, SPIRIT_FLAKES, 1).success
    val blessing = extraFishChances.entries.firstOrNull { it.key in player.worn }?.value ?: 0
    val flakes = if (hasFlakes) extraFishChances.getValue(SPIRIT_FLAKES) else 0
    if (flakes + blessing <= 0 || !hasRoomFor(caught.item)) {
        return 0
    }
    val roll = random.of(100)
    if (roll >= flakes + blessing) {
        return 0
    }
    val extra =
        SkillingProduct(
            player = player,
            skill = caught.skill,
            item = caught.item,
            count = caught.count,
            grantsExperience = false,
            source = caught.source,
            isBonus = true,
        )
    val kept = award(extra) ?: return 0
    // UNVERIFIED: with a blessing and flakes, the line is of the one that won the roll (guess).
    val source = if (roll < flakes) "The spirit flakes" else "Rada's blessing"
    spam("$source enabled you to catch an extra fish.")
    return kept
}
