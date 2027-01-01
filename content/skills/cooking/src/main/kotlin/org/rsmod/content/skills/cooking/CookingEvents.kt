package org.rsmod.content.skills.cooking

import dev.openrune.ServerCacheManager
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
import org.rsmod.api.script.onOpLocU
import org.rsmod.api.script.onPlayerQueueWithArgs
import org.rsmod.api.stats.xpmod.XpModifiers
import org.rsmod.api.table.cooking.CookingFoodsRow
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.content.skills.Material
import org.rsmod.content.skills.SkillMultiConfig
import org.rsmod.content.skills.SkillMultiEntry
import org.rsmod.content.skills.SkillingActionType
import org.rsmod.content.skills.openSkillMulti
import org.rsmod.game.inv.isType
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.game.type.getInvObj
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext
import skillSuccess

class CookingEvents @Inject constructor(
    private val xpMods: XpModifiers,
    private val areas: AreaChecker,
) : PluginScript() {

    // Live lists sinew ahead of the meat it is dried from.
    private val foods = CookingFoodsRow.all().sortedBy { it.outputGameval != SINEW }
    private val foodsByRaw = foods.groupBy { it.raw.internalName }

    override fun ScriptContext.startup() {
        for ((raw, options) in foodsByRaw) {
            onOpLocCategoryU("category.cooking_fire", raw) {
                cookOnFire(options, CookingSurface.Fire(it.loc.coords))
            }
            onOpLocU(TEMPOROSS_FIRE, raw) { cookOnFire(options, CookingSurface.Fire(it.loc.coords)) }
        }
        for ((cooked, burnt) in BURNABLE_MEAT) {
            onOpLocCategoryU("category.cooking_fire", cooked) {
                burnCookedMeat(it.invSlot, cooked, burnt, "seq.human_firecooking")
            }
        }
        onOpLoc1("loc.fire_cook") { openCookingMenu(CookingSurface.Fire(it.loc.coords)) }
        onOpLoc1(TEMPOROSS_FIRE) { openCookingMenu(CookingSurface.Fire(it.loc.coords)) }

        for ((content, rangeType) in rangeTypeByContent) {
            for ((raw, options) in foodsByRaw) {
                if (options.none { it.range.isNotEmpty() }) continue
                onOpContentMixedLocU(content, raw) {
                    val range = areas.rangeTypeAt(it.loc, rangeType)
                    if (canUseRange(range)) cookUsedFood(options, CookingSurface.Range(range))
                }
            }
            for ((cooked, burnt) in BURNABLE_MEAT) {
                onOpContentMixedLocU(content, cooked) {
                    if (canUseRange(areas.rangeTypeAt(it.loc, rangeType))) {
                        burnCookedMeat(it.invSlot, cooked, burnt, "seq.human_cooking")
                    }
                }
            }
            onOpContentLoc1(content) {
                val range = areas.rangeTypeAt(it.loc, rangeType)
                if (canUseRange(range)) openCookingMenu(CookingSurface.Range(range))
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

    private fun ProtectedAccess.isBurned(food: CookingFoodsRow, surface: CookingSurface): Boolean {
        if (hasCookingCape()) return false

        val (low, high) =
            food.cookingChance(
                surface,
                gauntlets = "obj.gauntlets_of_cooking" in player.worn,
                kourendElite = hasKourendElite(),
            )
        return !player.skillSuccess(
            "stat.cooking",
            low,
            high,
            player.cookingLvl,
            food.raw.internalName,
        )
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

    private fun ProtectedAccess.hasRoomToCook(food: CookingFoodsRow): Boolean {
        if (food.spitMeat == null || inv.hasFreeSpace()) return true
        // UNVERIFIED: refused rather than dropped (no source shows a full inventory)
        mes("You don't have enough inventory space to do that.")
        return false
    }

    private suspend fun ProtectedAccess.cookOnFire(options: List<CookingFoodsRow>, fire: CookingSurface.Fire) {
        val food = options.first()
        if (food.spitMeat == null || hasRoastLevels(food)) cookUsedFood(options, fire)
    }

    private suspend fun ProtectedAccess.cookUsedFood(options: List<CookingFoodsRow>, surface: CookingSurface) {
        val cookable = options.filter { it.canCookOn(surface) }
        val food = cookable.firstOrNull()
        if (food == null) {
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
        openCookingMenu(surface, cookable)
    }

    private fun ProtectedAccess.burnCookedMeat(slot: Int, cooked: String, burnt: String, seq: String) {
        val meat = inv[slot]?.takeIf { it.isType(cooked) } ?: return
        val replacement = checkNotNull(ServerCacheManager.getItem(burnt))
        if (!invReplaceSlot(inv, slot, 1, replacement).success) return
        anim(seq)
        soundSynth("synth.fry")
        spam("You deliberately burn the nicely ${getInvObj(meat).name.lowercase()}.")
    }

    private suspend fun ProtectedAccess.openCookingMenu(
        surface: CookingSurface,
        cookable: List<CookingFoodsRow> = foods.filter {
            it.canCookOn(surface) &&
                inv.contains(it.raw.internalName) &&
                player.cookingLvl >= it.level &&
                player.firemakingLvl >= it.firemakingLevel &&
                hasRumours(it)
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

        val options = cookable.associateBy { food ->
            SkillMultiEntry(food.cooked.internalName, listOf(Material(food.raw.internalName)))
        }
        openSkillMulti(SkillMultiConfig(
            actionType = SkillingActionType.COOK,
            verb = "cook",
            entries = options.keys.take(MAX_MENU_FOODS),
            padLabels = true,
            eventsEndAtMaxCount = true,
            quantityVarp = COOK_QUANTITY_VARP,
        )) { selection ->
            cookFood(options.getValue(selection.entry), surface, selection.amount)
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
                count = if (burned) 1 else food.outputAmount,
                experience = if (burned) 0.0 else food.experience * xpMods.get(player, "stat.cooking"),
                grantsExperience = !burned && food.xp > 0,
                source = SkillingProductSource.Cooking(food, burned),
                inputs = listOf(SkillingInput(food.raw.internalName)),
                byproducts =
                    if (food.spitMeat == null) emptyList() else listOf(SkillingByproduct("obj.spit_iron")),
            )
        if (awardSkillingProduct(product) != SkillingAwardResult.Success) {
            return
        }
        val roasted = food.roastedName
        if (roasted != null) {
            soundSynth("synth.spit_roasting")
            // UNVERIFIED: the meat's name but the chompy's ("You spit-roast the chompy bird.")
            spam(if (burned) "You accidentally burn the $roasted." else "You spit-roast the $roasted.")
            return
        }
        soundSynth("synth.fry")
        when {
            burned -> spam(food.burnMessage ?: "You accidentally burn the ${food.shortName()}.")
            // UNVERIFIED: live's line for drying sinew, so none is shown.
            food.outputGameval == SINEW -> Unit
            else -> spam(food.successMessage ?: "You successfully cook ${food.called()}.")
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
        const val MAX_MENU_FOODS = 18
        const val SINEW = "obj.xbows_sinew"
        const val TEMPOROSS_FIRE = "loc.tempoross_lobby_fire"

        val BURNABLE_MEAT =
            mapOf(
                "obj.cooked_meat" to "obj.burnt_meat",
                "obj.cooked_chicken" to "obj.burnt_chicken",
            )

        const val CANNOT_COOK = "You can't cook that."

        // A queue added mid-processing is decremented on the same tick, so delay 1 re-fires instantly.
        const val MIN_REQUEUE_TICKS = 2

        const val COOK_QUANTITY_VARP = "varp.cooking_skillmulti_quantity"
    }
}

internal val rangeTypeByContent =
    mapOf(
        "content.cooking_range_standard" to RangeType.STANDARD,
        "content.cooking_range_lumbridge" to RangeType.LUMBRIDGE,
    )

internal fun AreaChecker.rangeTypeAt(loc: BoundLocInfo, elsewhere: RangeType): RangeType =
    if (inArea("area.hosidius_kitchen", loc.coords)) RangeType.HOSIDIUS else elsewhere

internal suspend fun ProtectedAccess.canUseRange(range: RangeType): Boolean {
    if (range == RangeType.HOSIDIUS) {
        if (vars["varbit.kourend_diary_easy_complete"] != 0) return true
        // UNVERIFIED: the line's words (the wiki has the requirement alone)
        mes("You need to complete the easy Kourend & Kebos Diary to use this range.")
        return false
    }
    if (range != RangeType.LUMBRIDGE) return true
    if (QuestRequirements.hasCompleted(player, "quest_cooksassistant")) return true
    startDialogue { chatNpcSpecific("Cook", "npc.cook", angry, "Hey, who said you could use that?") }
    return false
}

internal fun ProtectedAccess.hasKourendElite(): Boolean = vars["varbit.kourend_diary_elite_complete"] != 0

internal fun ProtectedAccess.hasCookingCape(): Boolean {
    return "obj.skillcape_cooking" in player.worn ||
        "obj.skillcape_cooking_trimmed" in player.worn
}
