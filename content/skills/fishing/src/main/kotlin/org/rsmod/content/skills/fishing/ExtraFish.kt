package org.rsmod.content.skills.fishing

import dev.openrune.ServerCacheManager
import org.rsmod.api.player.events.skilling.SkillingProduct
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.skilling.SkillingAwardResult
import org.rsmod.api.player.skilling.awardSkillingProduct

private const val SPIRIT_FLAKES = "obj.spirit_flakes"
private const val SPIRIT_FLAKES_CHANCE = 50
private const val RADAS_BLESSING_1 = "obj.zeah_blessing_easy"
private const val RADAS_BLESSING_2 = "obj.zeah_blessing_medium"
private const val RADAS_BLESSING_3 = "obj.zeah_blessing_hard"
private const val RADAS_BLESSING_4 = "obj.zeah_blessing_elite"

internal fun ProtectedAccess.hasRoomFor(item: String): Boolean =
    !inv.isFull() || (item in inv && ServerCacheManager.getItem(item)?.stackable == true)

internal fun ProtectedAccess.rollExtraFish(
    caught: SkillingProduct,
    award: (SkillingProduct) -> SkillingAwardResult = { awardSkillingProduct(it) },
) {
    val hasFlakes = invDel(inv, SPIRIT_FLAKES, 1).success
    val blessing = radasBlessingChance()
    val chance = (if (hasFlakes) SPIRIT_FLAKES_CHANCE else 0) + blessing
    if (chance <= 0 || !hasRoomFor(caught.item) || random.of(100) >= chance) {
        return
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
    if (award(extra) != SkillingAwardResult.Success) {
        return
    }
    if (!hasFlakes) {
        spam("Rada's blessing enabled you to catch an extra fish.")
    }
}

private fun ProtectedAccess.radasBlessingChance(): Int =
    when {
        RADAS_BLESSING_4 in player.worn -> 8
        RADAS_BLESSING_3 in player.worn -> 6
        RADAS_BLESSING_2 in player.worn -> 4
        RADAS_BLESSING_1 in player.worn -> 2
        else -> 0
    }
