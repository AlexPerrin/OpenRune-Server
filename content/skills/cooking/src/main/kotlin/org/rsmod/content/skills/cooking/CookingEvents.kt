package org.rsmod.content.skills.cooking

import jakarta.inject.Inject
import org.rsmod.api.area.checker.AreaChecker
import org.rsmod.api.player.events.skilling.SkillingByproduct
import org.rsmod.api.player.events.skilling.SkillingInput
import org.rsmod.api.player.events.skilling.SkillingProduct
import org.rsmod.api.player.events.skilling.SkillingProductSource
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.skilling.SkillingAwardResult
import org.rsmod.api.player.skilling.awardSkillingProduct
import org.rsmod.api.player.stat.cookingLvl
import org.rsmod.api.player.stat.firemakingLvl
import org.rsmod.api.player.stat.skillCycles
import org.rsmod.api.script.onOpContentLoc1
import org.rsmod.api.script.onOpContentLocU
import org.rsmod.api.script.onOpContentMixedLocU
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLocCategoryU
import org.rsmod.api.script.onPlayerQueueWithArgs
import org.rsmod.api.stats.xpmod.XpModifiers
import org.rsmod.api.table.cooking.CookingFoodsRow
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.content.skills.Material
import org.rsmod.content.skills.SkillMultiConfig
import org.rsmod.content.skills.SkillMultiEntry
import org.rsmod.content.skills.SkillingActionType
import org.rsmod.content.skills.openSkillMulti
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext
import skillSuccess

class CookingEvents @Inject constructor(
    private val xpMods: XpModifiers,
    private val areas: AreaChecker,
) : PluginScript() {

    private val foods = CookingFoodsRow.all()

    enum class RangeType {
        STANDARD,
        LUMBRIDGE,
        HOSIDIUS,
    }

    private data class BurnChart(val low: Int, val high: Int)

    private val rangeTypeByContent = mapOf(
        "content.cooking_range_standard" to RangeType.STANDARD,
        "content.cooking_range_lumbridge" to RangeType.LUMBRIDGE,
    )

    private sealed class CookingSurface {
        data class Fire(val locInternal: String, val coords: CoordGrid) : CookingSurface()

        data class Range(val rangeType: RangeType) : CookingSurface()
    }

    override fun ScriptContext.startup() {
        foods.forEach { food ->
            onOpLocCategoryU("category.cooking_fire", food.raw.internalName) {
                if (food.spitMeat == null || hasRoastLevels(food)) {
                    cookUsedFood(food, CookingSurface.Fire(it.type.internalName, it.loc.coords))
                }
            }
        }
        rangeTypeByContent.forEach { (content, rangeType) ->
            foods.filter { it.spitMeat == null }.forEach { food ->
                onOpContentMixedLocU(content, food.raw.internalName) {
                    val surface = rangeSurface(rangeType, it.loc)
                    if (canUseRange(surface)) cookUsedFood(food, surface)
                }
            }
        }

        onOpLoc1("loc.fire_cook") {
            openCookingMenu(CookingSurface.Fire(it.type.internalName, it.loc.coords))
        }
        rangeTypeByContent.forEach { (content, rangeType) ->
            onOpContentLoc1(content) {
                val surface = rangeSurface(rangeType, it.loc)
                if (canUseRange(surface)) openCookingMenu(surface)
            }
        }

        // UNVERIFIED: a trophy fish gets every other item's refusal (the wiki has its warning, not the words)
        onOpLocCategoryU("category.cooking_fire") { mesbox(CANNOT_COOK) }
        // UNVERIFIED: the Lumbridge range refuses before it asks for Cook's Assistant (no recording without it)
        rangeTypeByContent.keys.forEach { content ->
            onOpContentLocU(content) { mesbox(CANNOT_COOK) }
        }

        onPlayerQueueWithArgs<CookTask>("queue.cooking_cook") { processCookTick(it.args) }
    }

    private fun rangeSurface(rangeType: RangeType, loc: BoundLocInfo): CookingSurface.Range {
        val inKitchen = areas.inArea("area.hosidius_kitchen", loc.coords)
        return CookingSurface.Range(if (inKitchen) RangeType.HOSIDIUS else rangeType)
    }

    private suspend fun ProtectedAccess.canUseRange(surface: CookingSurface.Range): Boolean {
        if (surface.rangeType == RangeType.HOSIDIUS) {
            if (vars["varbit.kourend_diary_easy_complete"] != 0) return true
            // UNVERIFIED: the line's words (the wiki has the requirement alone)
            mes("You need to complete the easy Kourend & Kebos Diary to use this range.")
            return false
        }
        if (surface.rangeType != RangeType.LUMBRIDGE) return true
        if (QuestRequirements.hasCompleted(player, "quest_cooksassistant")) return true
        startDialogue { chatNpcSpecific("Cook", "npc.cook", angry, "Hey, who said you could use that?") }
        return false
    }

    private fun ProtectedAccess.isBurned(food: CookingFoodsRow, surface: CookingSurface): Boolean {
        if (hasCookingCape()) return false

        val chart = burnChart(food, surface) ?: return false
        val bonus = hosidiusBonus(surface)
        return !player.skillSuccess(
            "stat.cooking",
            chart.low + bonus,
            chart.high + bonus,
            player.cookingLvl,
            food.input.internalName,
        )
    }

    private fun ProtectedAccess.burnChart(
        food: CookingFoodsRow,
        surface: CookingSurface,
    ): BurnChart? {
        val gauntlets =
            if ("obj.gauntlets_of_cooking" in player.worn) {
                chartOf(food.gauntletsLow, food.gauntletsHigh)
            } else {
                null
            }
        return gauntlets ?: food.rangeChart(surface) ?: food.fireChart()
    }

    private fun CookingFoodsRow.rangeChart(surface: CookingSurface): BurnChart? {
        if (surface !is CookingSurface.Range) return null
        val lumbridge =
            if (surface.rangeType == RangeType.LUMBRIDGE) {
                chartOf(lumbridgeLow, lumbridgeHigh)
            } else {
                null
            }
        return lumbridge ?: chartOf(rangeLow, rangeHigh)
    }

    private fun CookingFoodsRow.fireChart(): BurnChart? = chartOf(low, high)

    private fun chartOf(low: Int?, high: Int?): BurnChart? =
        if (low != null && high != null) BurnChart(low, high) else null

    private fun ProtectedAccess.hosidiusBonus(surface: CookingSurface): Int =
        when {
            surface !is CookingSurface.Range || surface.rangeType != RangeType.HOSIDIUS -> 0
            vars["varbit.kourend_diary_elite_complete"] != 0 -> 25
            else -> 12
        }

    private fun ProtectedAccess.hasCookingCape(): Boolean {
        return "obj.skillcape_cooking" in player.worn ||
            "obj.skillcape_cooking_trimmed" in player.worn
    }

    private fun ProtectedAccess.hasRumours(food: CookingFoodsRow): Boolean {
        val required = food.rumours ?: return true
        return vars["varp.hunter_rumours_completed"] >= required
    }

    private fun CookingFoodsRow.shortName(): String = cooked.name.lowercase().removePrefix("cooked ")

    // UNVERIFIED: "a" where no recording cooks the food (seen: "a" of the fish, "some" of shrimps)
    private fun CookingFoodsRow.called(): String = "${successArticle ?: "a"} ${shortName()}"

    private fun CookingFoodsRow.levelRefusal(): String =
        "You need a Cooking level of $level to cook ${called()}."

    private fun CookingFoodsRow.cooksOn(surface: CookingSurface): Boolean =
        surface is CookingSurface.Range || fireChart() != null

    private fun ProtectedAccess.cookAnim(food: CookingFoodsRow, surface: CookingSurface) =
        when (surface) {
            is CookingSurface.Range -> "seq.human_cooking"
            is CookingSurface.Fire ->
                when {
                    food.spitMeat == null -> "seq.human_firecooking"
                    // UNVERIFIED: by the fire's side (seen: west has this one, east and north the other)
                    surface.coords.x < player.coords.x -> "seq.spit_anim_player"
                    else -> "seq.spit_end_anim_player"
                }
        }

    private fun ProtectedAccess.canCookOn(food: CookingFoodsRow, surface: CookingSurface) =
        food.spitMeat == null ||
            (surface is CookingSurface.Fire && player.firemakingLvl >= food.firemakingLevel)

    private fun ProtectedAccess.hasRoomToCook(food: CookingFoodsRow): Boolean {
        if (food.spitMeat == null || inv.hasFreeSpace()) return true
        // UNVERIFIED: refused rather than dropped (no source shows a full inventory)
        mes("You don't have enough inventory space to do that.")
        return false
    }

    private suspend fun ProtectedAccess.cookUsedFood(food: CookingFoodsRow, surface: CookingSurface) {
        if (!food.cooksOn(surface)) {
            mesbox("You need a proper oven to cook that.")
            return
        }
        if (player.cookingLvl < food.level) {
            mesbox(food.levelRefusal())
            return
        }
        if (!hasRumours(food)) {
            // UNVERIFIED: the line's words (the wiki has the number of rumours alone)
            mes("You need to complete ${food.rumours} Hunters' Rumours to cook ${food.called()}.")
            return
        }
        openCookingMenu(surface, listOf(food))
    }

    private suspend fun ProtectedAccess.openCookingMenu(
        surface: CookingSurface,
        cookable: List<CookingFoodsRow> = foods.filter {
            inv.contains(it.raw.internalName) &&
                player.cookingLvl >= it.level &&
                hasRumours(it) &&
                it.cooksOn(surface) &&
                canCookOn(it, surface)
        },
    ) {
        if (cookable.isEmpty()) {
            if (surface is CookingSurface.Range) {
                mesbox("You haven't got anything to cook.")
            } else {
                mes("You have nothing to cook on this fire.")
            }
            return
        }

        if (cookable.size == 1 && inv.count(cookable.first().raw.internalName) == 1) {
            cookInstant(cookable.first(), surface)
            return
        }

        if (cookable.size == 1) {
            val food = cookable.first()
            openSkillMulti(SkillMultiConfig(
                actionType = SkillingActionType.COOK,
                verb = "cook",
                entries = listOf(SkillMultiEntry(food.raw.internalName)),
                padLabels = true,
                eventsEndAtMaxCount = true,
                quantityVarp = COOK_QUANTITY_VARP,
            )) { selection ->
                cookFood(food, surface, selection.amount)
            }
            return
        }

        openSkillMulti(SkillMultiConfig(
            actionType = SkillingActionType.COOK,
            verb = "cook",
            entries = cookable.map { food ->
                SkillMultiEntry(food.cooked.internalName, listOf(
                    Material(food.raw.internalName),
                ))
            },
            padLabels = true,
            eventsEndAtMaxCount = true,
            quantityVarp = COOK_QUANTITY_VARP,
        )) { selection ->
            val food = cookable.firstOrNull {
                it.cooked.internalName == selection.entry.internal
            } ?: return@openSkillMulti
            cookFood(food, surface, selection.amount)
        }
    }

    private fun ProtectedAccess.cookInstant(food: CookingFoodsRow, surface: CookingSurface) {
        if (!hasRoomToCook(food)) return
        anim(cookAnim(food, surface))
        applyCook(food, surface)
    }

    private fun ProtectedAccess.cookFood(food: CookingFoodsRow, surface: CookingSurface, amount: Int) {
        if (player.cookingLvl < food.level) {
            mes(food.levelRefusal())
            return
        }
        if (!hasRoomToCook(food)) return
        anim(cookAnim(food, surface))
        weakQueue("queue.cooking_cook", 1, CookTask(food, surface, amount, 0))
    }

    private fun ProtectedAccess.processCookTick(task: CookTask) {
        val food = task.food

        if (!inv.contains(food.raw.internalName)) return

        if (player.cookingLvl < food.level) {
            mes(food.levelRefusal())
            return
        }

        if (!hasRoomToCook(food)) return

        applyCook(food, task.surface)

        val cooked = task.cooked + 1
        if (cooked < task.amount && inv.contains(food.raw.internalName) && hasRoomToCook(food)) {
            anim(cookAnim(food, task.surface))
            val cycle = player.skillCycles("stat.cooking", food.cookTicks ?: DEFAULT_COOK_TICKS)
            // Keep the first short interval; later queues compensate for the same-pass decrement.
            val delay = maxOf(cycle + if (cooked == 1) 0 else 1, MIN_REQUEUE_TICKS)
            weakQueue("queue.cooking_cook", delay, CookTask(food, task.surface, task.amount, cooked))
        }
    }

    private fun ProtectedAccess.applyCook(food: CookingFoodsRow, surface: CookingSurface) {
        val burned = isBurned(food, surface)

        val product =
            SkillingProduct(
                player = player,
                skill = "stat.cooking",
                item = if (burned) food.burnt.internalName else food.cooked.internalName,
                experience = if (burned) 0.0 else food.experience * xpMods.get(player, "stat.cooking"),
                grantsExperience = !burned,
                source = SkillingProductSource.Cooking(food, burned),
                inputs = listOf(SkillingInput(food.raw.internalName)),
                byproducts =
                    if (food.spitMeat == null) emptyList() else listOf(SkillingByproduct("obj.spit_iron")),
            )
        if (awardSkillingProduct(product) != SkillingAwardResult.Success) {
            return
        }
        val spitMeat = food.spitMeatName
        if (spitMeat != null) {
            soundSynth("synth.spit_roasting")
            // UNVERIFIED: the meat's name (seen: "You spit-roast the chompy bird.")
            spam(if (burned) "You accidentally burn the $spitMeat." else "You spit-roast the $spitMeat.")
            return
        }
        if (burned) {
            spam(food.burnMessage ?: "You accidentally burn the ${food.shortName()}.")
        } else {
            spam(food.successMessage ?: "You successfully cook ${food.called()}.")
        }
    }

    private data class CookTask(
        val food: CookingFoodsRow,
        val surface: CookingSurface,
        val amount: Int,
        val cooked: Int,
    )

    private companion object {
        const val DEFAULT_COOK_TICKS = 4

        const val CANNOT_COOK = "You can't cook that."

        // A queue added mid-processing is decremented on the same tick, so delay 1 re-fires instantly.
        const val MIN_REQUEUE_TICKS = 2

        const val COOK_QUANTITY_VARP = "varp.cooking_skillmulti_quantity"
    }
}
