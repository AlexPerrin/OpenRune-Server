package org.rsmod.content.skills.cooking

import org.rsmod.api.table.cooking.CookingAlesRow
import org.rsmod.api.table.cooking.CookingFoodsRow

val CookingFoodsRow.raw get() = input
val CookingFoodsRow.cooked get() = output
val CookingFoodsRow.level get() = statReq.first().t1
val CookingFoodsRow.firemakingLevel get() = statReq.getOrNull(1)?.t1 ?: 1
val CookingFoodsRow.experience: Double get() = xp / 10.0
val CookingFoodsRow.skeweredName get() = spitName?.let { "$it meat" } ?: spitMeatName
val CookingFoodsRow.roastedName get() = spitName ?: spitMeatName
private val CookingFoodsRow.spitMeatName get() = spitMeat?.name?.lowercase()?.removePrefix("raw ")

val CookingAlesRow.ingredient get() = input
val CookingAlesRow.ingredientCount get() = inputAmount
val CookingAlesRow.result get() = output.first()
val CookingAlesRow.matureResult get() = output[1]
val CookingAlesRow.level get() = statReq.first().t1
