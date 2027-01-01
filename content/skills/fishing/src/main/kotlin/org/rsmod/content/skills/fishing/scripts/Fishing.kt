package org.rsmod.content.skills.fishing.scripts

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import jakarta.inject.Inject
import org.rsmod.api.player.events.skilling.SkillingActionCompleteEvent
import org.rsmod.api.player.events.skilling.SkillingActionContext
import org.rsmod.api.player.events.skilling.SkillingProduct
import org.rsmod.api.player.events.skilling.SkillingProductAwardedEvent
import org.rsmod.api.player.events.skilling.SkillingProductPrepareEvent
import org.rsmod.api.player.events.skilling.SkillingProductSource
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.skilling.SkillingAwardResult
import org.rsmod.api.player.skilling.awardSkillingProduct
import org.rsmod.api.player.skilling.recordSkillingProduct
import org.rsmod.api.player.stat.agilityLvl
import org.rsmod.api.player.stat.fishingLvl
import org.rsmod.api.player.stat.resolveSkillRoll
import org.rsmod.api.player.stat.skillCycles
import org.rsmod.api.player.stat.skillNeedsBait
import org.rsmod.api.player.stat.skillNeedsSpace
import org.rsmod.api.player.stat.skillTool
import org.rsmod.api.player.stat.statRate
import org.rsmod.api.player.stat.strengthLvl
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.api.repo.world.WorldRepository
import org.rsmod.api.script.onOpContentNpc1
import org.rsmod.api.script.onOpContentNpc3
import org.rsmod.api.script.onOpHeldU
import org.rsmod.api.script.onPlayerQueueWithArgs
import org.rsmod.api.stats.levelmod.InvisibleLevels
import org.rsmod.api.stats.xpmod.XpModifiers
import org.rsmod.api.table.InfernalToolsRow
import org.rsmod.api.table.TeleportJewelleryPiecesRow
import org.rsmod.api.table.cooking.CookingFoodsRow
import org.rsmod.api.table.fishing.FishingMethodRow
import org.rsmod.api.table.fishing.FishingSpotDefRow
import org.rsmod.api.table.fishing.FishingSpotRow
import org.rsmod.content.interfaces.collectionlog.CollectionLog
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.content.skills.fishing.FishRow
import org.rsmod.content.skills.fishing.FishingCatchLogic
import org.rsmod.content.skills.fishing.FishingLootTracker
import org.rsmod.content.skills.fishing.Gate
import org.rsmod.content.skills.fishing.hasRoomFor
import org.rsmod.content.skills.fishing.rollExtraFish
import org.rsmod.content.skills.infernal.InfernalToolCharges
import org.rsmod.content.skills.infernal.InfernalToolCharges.Companion.INFERNAL_HARPOON
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.npc.NpcUid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class Fishing
@Inject
constructor(
    private val xpMods: XpModifiers,
    private val invisibleLvls: InvisibleLevels,
    private val worldRepo: WorldRepository,
    private val lootTracker: FishingLootTracker,
    private val infernalTools: InfernalToolCharges,
    private val objRepo: ObjRepository,
) : PluginScript() {

    private val rainbowFishId = "obj.hunting_raw_fish_special"
    private val rawSharkId = "obj.raw_shark"
    private val rawAnglerfishId = "obj.raw_anglerfish"
    private var cachedRows: List<FishRow>? = null
    private var typeById: Map<Int, ItemServerType>? = null
    private var cachedCookingXp: Map<String, Double>? = null
    private var methodsById: Map<Int, FishingMethodRow>? = null
    val ProtectedAccess.sharkLureUseQuantity: Int by intVarBit("varbit.shark_lure_use_quantity")

    private fun rows(): List<FishRow> =
        cachedRows
            ?: FishingSpotRow.all()
                .map { r ->
                    FishRow(
                        fishId = r.fish.id,
                        spot = r.spot,
                        method = r.method,
                        level = r.level,
                        xpTenths = r.xp,
                        low = r.low,
                        high = r.high,
                        message = r.message,
                        strXpTenths = r.strXp,
                        agiXpTenths = r.agiXp,
                        strReq = r.strReq,
                        agiReq = r.agiReq,
                        baitOverride = if (r.fish.internalName == rainbowFishId) "obj.hunting_stripy_bird_feather" else null,
                        lootSource = r.lootSource,
                        bigFish = r.bigFish?.internalName,
                        bigFishRate = r.bigFishRate,
                        countLevels = r.countLevels,
                        countByLevel = r.countByLevel?.backing?.countsByLevel().orEmpty(),
                        rolls = r.rolls,
                        netOrder = r.netOrder,
                        catchAnims = listOfNotNull(r.catchAnim, r.catchAnimAlt),
                    )
                }
                .also { cachedRows = it }

    private fun Map<Int, Int?>.countsByLevel(): Map<Int, Int> =
        entries.mapNotNull { (level, count) -> count?.let { level to it } }.toMap()

    private fun types(): Map<Int, ItemServerType> =
        typeById
            ?: FishingSpotRow.all().associate { it.fish.id to it.fish }.also { typeById = it }

    private fun method(id: Int): FishingMethodRow {
        val methods =
            methodsById ?: FishingMethodRow.all().associateBy { it.methodId }.also { methodsById = it }
        return methods[id] ?: error("No fishing method row for id=$id")
    }

    override fun ScriptContext.startup() {
        for (spot in FishingSpotDefRow.all()) {
            spot.op1.takeIf { it >= 0 }?.let { m ->
                onOpContentNpc1(spot.content) { fish(it.npc, spot, method(m)) }
            }
            spot.op3.takeIf { it >= 0 }?.let { m ->
                onOpContentNpc3(spot.content) { fish(it.npc, spot, method(m)) }
            }
        }
        onOpHeldU("obj.hammer", "obj.infernal_eel") { crushInfernalEel() }
        onPlayerQueueWithArgs<FishTask>(CATCH_QUEUE) { attemptCatch(it.args) }
    }

    private fun ProtectedAccess.crushInfernalEel() {
        if (player.fishingLvl < 80) {
            mes("You need a Fishing level of 80 to crush infernal eels.")
            return
        }
        invDel(inv, "obj.infernal_eel", 1)
        when (random.of(1, 35)) {
            in 1..29 -> invAdd(inv, "obj.tzhaar_token", random.of(14, 20))
            in 30..31 -> invAdd(inv, "obj.xbows_bolt_tips_onyx", 1)
            else -> invAdd(inv, "obj.lava_shard", random.of(1, 5))
        }
        spam("You smash the infernal eel apart.")
    }

    /**
     * Op entry point. Validates the attempt, plays the animation, and hands the catch cycle over to
     * a weak queue so that anything which interrupts the player also stops the fishing.
     */
    private suspend fun ProtectedAccess.fish(
        npc: Npc,
        spot: FishingSpotDefRow,
        method: FishingMethodRow,
    ) {
        if (method.tool == HARPOON && !hasMethodTool(method) && carrying(DRAGON_HARPOON)) {
            mes("You need a Fishing level of $DRAGON_HARPOON_LEVEL to use the dragon harpoon.")
        }

        val attempt = prepare(spot, method, verbose = true) ?: return

        val active = attempt.active
        if (active.startDelay > 0) {
            delay(active.startDelay)
        }
        anim(active.animStart ?: active.anim)
        active.startMessage?.let { spam(it) }

        clearWeakQueue(CATCH_QUEUE)
        val sameTick = if (active.startDelay > 0) SAME_TICK else 0
        val firstRoll = player.skillCycles("stat.fishing", active.firstRoll)
        val task = FishTask(npc, npc.uid, spot, method)
        if (attempt.bareHanded) {
            weakQueue(CATCH_QUEUE, 1 + sameTick, task.copy(readyTicks = firstRoll - 1))
        } else {
            weakQueue(CATCH_QUEUE, firstRoll + sameTick, task)
        }
    }

    private suspend fun ProtectedAccess.attemptCatch(task: FishTask) {
        // The spot can despawn or hop to another tile while the cycle is running.
        if (task.npc.uid != task.uid || !isWithinDistance(task.npc, 1)) {
            return
        }
        val attempt = prepare(task.spot, task.method, verbose = false) ?: return
        if (attempt.bareHanded) {
            fishBareHanded(task, attempt)
            return
        }
        anim(attempt.active.anim)
        rollAndAward(attempt, task.npc.visType.internalName)
        weakQueue(CATCH_QUEUE, rollDelay(attempt) + SAME_TICK, task.copy(readyTicks = 0))
    }

    private suspend fun ProtectedAccess.fishBareHanded(task: FishTask, attempt: FishAttempt) {
        if (task.readyTicks > 0) {
            anim(attempt.active.anim)
            weakQueue(CATCH_QUEUE, 1 + SAME_TICK, task.copy(readyTicks = task.readyTicks - 1))
            return
        }
        val caught = rollAndAward(attempt, task.npc.visType.internalName).firstOrNull()
        if (caught != null) {
            anim(random.pick(caught.catchAnims))
            soundArea(worldRepo, player.coords, PULL_OUT_SOUND, radius = 1)
        } else {
            attempt.active.animMiss?.let { anim(it) }
        }
        weakQueue(CATCH_QUEUE, 1 + SAME_TICK, task.copy(readyTicks = rollDelay(attempt) - 1))
    }

    /**
     * Resolves the method actually in use along with the bait and the rows the player can catch.
     * Returns `null` when the attempt cannot go ahead; [verbose] controls whether the reason is
     * reported, since the queue re-checks every cycle and should stay silent.
     */
    private suspend fun ProtectedAccess.prepare(
        spot: FishingSpotDefRow,
        method: FishingMethodRow,
        verbose: Boolean,
    ): FishAttempt? {
        val rows = rows()
        val bareHandFallback = method.fallback.takeIf { it >= 0 }
        val active =
            if (!hasMethodTool(method) && bareHandFallback != null) {
                method(bareHandFallback)
            } else {
                method
            }

        val unlocked = FishingCatchLogic.unlocked(spot.spotId, active.methodId, player.fishingLvl, rows)
        val bait = resolveBait(active)
        val hasBait =
            bait == null || invTotal(inv, bait) > 0 || !player.skillNeedsBait("stat.fishing")

        when (FishingCatchLogic.attemptGate(active.bait, hasMethodTool(active), hasBait, unlocked)) {
            Gate.NoTool -> {
                if (verbose) mesbox(active.msg)
                return null
            }
            Gate.NoBait -> {
                if (verbose) mes("You don't have any bait left.")
                return null
            }
            Gate.LevelTooLow -> {
                if (verbose) {
                    val min = FishingCatchLogic.minLevel(spot.spotId, active.methodId, rows)
                    mes("You need a Fishing level of $min to fish here.")
                }
                return null
            }
            Gate.Ok -> {}
        }

        val eligible =
            unlocked.filter {
                player.strengthLvl >= it.strReq &&
                    player.agilityLvl >= it.agiReq &&
                    (it.baitOverride == null || invTotal(inv, it.baitOverride) > 0)
            }
        if (eligible.isEmpty()) {
            if (verbose) {
                val top = unlocked.first()
                if (top.strReq > 0) {
                    mes("You need a Strength and Agility level of ${top.strReq} to catch these fish.")
                } else {
                    mes("You don't have the correct bait to catch these fish.")
                }
            }
            return null
        }

        val fitting =
            if (player.skillNeedsSpace("stat.fishing")) {
                eligible.filter { hasRoomFor(types().getValue(it.fishId).internalName) }
            } else {
                eligible
            }
        if (fitting.isEmpty()) {
            if (verbose) {
                mes("Your inventory is too full to hold any more fish.")
                soundSynth("synth.pillory_wrong")
            }
            return null
        }

        return FishAttempt(active, bait, fitting)
    }

    private fun ProtectedAccess.rollAndAward(attempt: FishAttempt, subject: String): List<FishRow> {
        val lures = sharkLureQuantity()
        val rates = catchRates(attempt, lures)
        val rolled =
            if (attempt.active.rollsEach) {
                FishingCatchLogic.rollEach(attempt.eligible) { rates.getValue(it) > random.randomDouble() }
            } else {
                listOfNotNull(
                    FishingCatchLogic.rollCatch(attempt.eligible) { rates.getValue(it) > random.randomDouble() }
                )
            }
        val chances =
            attempt.eligible.flatMap { row ->
                List(if (attempt.active.rollsEach) row.rolls else 1) { rates.getValue(row) }
            }
        val success =
            player.resolveSkillRoll(
                "stat.fishing",
                FishingCatchLogic.attemptChance(chances),
                rolled.isNotEmpty(),
                subject,
            )
        val caught = FishingCatchLogic.settleCatch(attempt.eligible, rolled, success)
        return caught.filterIndexed { index, row ->
            awardRow(attempt, row, lures, repeated = row in caught.take(index))
        }
    }

    private fun ProtectedAccess.catchRates(attempt: FishAttempt, lures: Int): Map<FishRow, Double> {
        val harpoonBonus = if (attempt.active.tool == HARPOON) harpoonCatchBonus() else 0
        val invisibleBoost = invisibleLvls.get(player, "stat.fishing")
        return attempt.eligible.associateWith { row ->
            var l = row.low
            var h = row.high
            if (harpoonBonus > 0) {
                l = l * (100 + harpoonBonus) / 100
                h = h * (100 + harpoonBonus) / 100
            }
            if (lures > 0 && row.fishId == rawSharkId.asRSCM()) {
                val rate = sharkLureRate(lures)
                l = (l * rate).toInt()
                h = (h * rate).toInt()
            }
            if (row.fishId == CASKET.asRSCM() && wearsChargedSkillsNecklace()) {
                l += SKILLS_NECKLACE_CASKET_BONUS
                h += SKILLS_NECKLACE_CASKET_BONUS
            }
            player.statRate("stat.fishing", l, h, invisibleBoost)
        }
    }

    private fun ProtectedAccess.wearsChargedSkillsNecklace(): Boolean =
        TeleportJewelleryPiecesRow.all()
            .first { it.spent?.internalName == SPENT_SKILLS_NECKLACE }
            .charged
            .any { it.internalName in player.worn }

    private fun ProtectedAccess.awardRow(
        attempt: FishAttempt,
        caught: FishRow,
        lures: Int,
        repeated: Boolean,
    ): Boolean {
        val type = types().getValue(caught.fishId)
        var xp = caught.xpTenths / 10.0 * xpMods.get(player, "stat.fishing")
        if (lures > 0 && caught.fishId == rawSharkId.asRSCM()) {
            xp *= sharkLureXpMultiplier(lures)
        }
        if (attempt.bait == DIABOLIC_WORMS && caught.fishId == rawAnglerfishId.asRSCM()) {
            xp *= DIABOLIC_WORMS_XP_MULTIPLIER
        }
        val bigFish = caught.bigFish?.takeIf { caught.bigFishRate != null && random.of(caught.bigFishRate) == 0 }
        val product =
            SkillingProduct(
                player = player,
                skill = "stat.fishing",
                item = bigFish ?: type.internalName,
                count = caught.countAt(player.fishingLvl),
                experience = xp,
                grantsExperience = true,
                source = SkillingProductSource.Fishing(type),
                isBonus = repeated,
            )
        val harpooned = attempt.active.tool == HARPOON
        val landed =
            awardCatch(product, harpooned, bigFish != null) {
                if (bigFish != null) {
                    CollectionLog.grant(player, bigFish)
                    // UNVERIFIED: a spam message like the ordinary catch's (the wiki gives the text alone)
                    spam("You catch an enormous ${type.name.lowercase().removePrefix("raw ")}!")
                } else {
                    spam(caught.message.format(product.count))
                }
            }
        if (landed == null) {
            return false
        }
        if (caught.strXpTenths > 0) {
            statAdvance("stat.strength", caught.strXpTenths / 10.0 * xpMods.get(player, "stat.strength"))
        }
        if (caught.agiXpTenths > 0) {
            statAdvance("stat.agility", caught.agiXpTenths / 10.0 * xpMods.get(player, "stat.agility"))
        }
        val consumedBait = caught.baitOverride ?: attempt.bait
        if (consumedBait != null && player.skillNeedsBait("stat.fishing")) {
            invDel(inv, consumedBait, 1)
        }
        if (lures > 0 && caught.fishId == rawSharkId.asRSCM()) {
            invDel(inv, SHARK_LURE, lures)
        }
        val kept = landed + rollExtraFish(product) { awardCatch(it, harpooned, isBigFish = false) }
        // UNVERIFIED: a fish the infernal harpoon cooks is not sent (guess).
        if (caught.lootSource != null && kept > 0) {
            lootTracker.track(player, caught.lootSource, product.item.asRSCM(RSCMType.OBJ), kept)
        }
        return true
    }

    // Diabolic worms give a 50% chance for the catch roll to come a tick sooner.
    private fun ProtectedAccess.rollDelay(attempt: FishAttempt): Int {
        val sooner = attempt.bait == DIABOLIC_WORMS && random.of(2) == 0
        val cycle = attempt.active.cycle - if (sooner) 1 else 0
        return player.skillCycles("stat.fishing", cycle)
    }

    private data class FishTask(
        val npc: Npc,
        val uid: NpcUid,
        val spot: FishingSpotDefRow,
        val method: FishingMethodRow,
        val readyTicks: Int = 0,
    )

    private class FishAttempt(
        val active: FishingMethodRow,
        val bait: String?,
        val eligible: List<FishRow>,
    ) {
        val bareHanded: Boolean = active.animMiss != null
    }

    // Pearl rods are equipable, so alternate tools count from the worn slot too.
    private fun ProtectedAccess.hasMethodTool(method: FishingMethodRow): Boolean {
        val tool = method.tool ?: return true
        val altTool = method.altTool
        return invTotal(inv, tool) > 0 ||
            (altTool != null && carrying(altTool)) ||
            (tool == HARPOON && hasWieldableHarpoon()) ||
            player.skillTool("stat.fishing", null) != null
    }

    // Wieldable harpoons count from the worn slot as well as the inventory.
    private fun ProtectedAccess.hasWieldableHarpoon(): Boolean =
        carrying(BARB_TAIL_HARPOON) ||
            usableDragonHarpoon() ||
            usableInfernalHarpoon() ||
            usableCrystalHarpoon(CRYSTAL_HARPOON) ||
            usableCrystalHarpoon(CRYSTAL_HARPOON_INACTIVE)

    /** Percentage catch-rate bonus the best carried harpoon gives over the regular harpoon. */
    private fun ProtectedAccess.harpoonCatchBonus(): Int =
        when {
            usableCrystalHarpoon(CRYSTAL_HARPOON) -> CRYSTAL_HARPOON_BONUS
            usableInfernalHarpoon() || usableDragonHarpoon() -> DRAGON_HARPOON_BONUS
            else -> 0
        }

    private fun ProtectedAccess.usableDragonHarpoon(): Boolean =
        player.fishingLvl >= DRAGON_HARPOON_LEVEL && carrying(DRAGON_HARPOON)

    private fun ProtectedAccess.usableInfernalHarpoon(): Boolean =
        player.fishingLvl >= INFERNAL_HARPOON_LEVEL &&
            (carrying("obj.infernal_harpoon") || carrying("obj.infernal_harpoon_empty"))

    private fun ProtectedAccess.usableCrystalHarpoon(harpoon: String): Boolean =
        player.fishingLvl >= CRYSTAL_HARPOON_LEVEL &&
            carrying(harpoon) &&
            QuestRequirements.hasCompleted(player, SONG_OF_THE_ELVES)

    private fun ProtectedAccess.carrying(obj: String): Boolean =
        invTotal(inv, obj) > 0 || obj in player.worn

    /**
     * Resolves which item is actually spent as bait. Diabolic worms stand in for sandworms, and
     * barbarian fishing prefers fish offcuts over every other bait; fine fish offcuts are accepted
     * but not prioritised.
     */
    private fun ProtectedAccess.resolveBait(method: FishingMethodRow): String? {
        val bait = method.bait ?: return null
        if (bait == SANDWORMS && invTotal(inv, DIABOLIC_WORMS) > 0) {
            return DIABOLIC_WORMS
        }
        if (method.tool == BARBARIAN_ROD) {
            if (invTotal(inv, FISH_OFFCUTS) > 0) {
                return FISH_OFFCUTS
            }
            if (invTotal(inv, bait) == 0 && invTotal(inv, FINE_FISH_OFFCUTS) > 0) {
                return FINE_FISH_OFFCUTS
            }
        }
        return bait
    }

    /**
     * How many shark lures are spent per shark. The selected amount is read from the client-side
     * quantity setting; anything the player cannot afford falls back to using none.
     */
    private fun ProtectedAccess.sharkLureQuantity(): Int {
        val selected = SHARK_LURE_QUANTITIES.getOrElse(sharkLureUseQuantity) { 1 }
        return if (invTotal(inv, SHARK_LURE) >= selected) selected else 0
    }

    private fun sharkLureRate(lures: Int): Double =
        when (lures) {
            5 -> 6.0
            3 -> 4.5
            else -> 3.0
        }

    private fun sharkLureXpMultiplier(lures: Int): Double =
        when (lures) {
            5 -> 0.16
            3 -> 0.20
            else -> 0.25
        }

    private fun ProtectedAccess.awardCatch(
        product: SkillingProduct,
        harpooned: Boolean,
        isBigFish: Boolean,
        onAwarded: ProtectedAccess.() -> Unit = {},
    ): Int? {
        val infernalHarpoon = InfernalToolsRow.getRow(INFERNAL_HARPOON)
        val cooks = harpooned && usableInfernalHarpoon() && infernalTools.works(player, infernalHarpoon)
        val cookingXp = if (cooks) cookingXpByRaw()[product.item] else null
        if (cookingXp == null || random.of(3) != 0) {
            val result = awardSkillingProduct(product, onAwarded)
            if (result == SkillingAwardResult.InventoryFull && isBigFish) {
                dropBigFish(product, onAwarded)
                return product.count
            }
            return if (result == SkillingAwardResult.Success) product.count else null
        }
        if (!product.isBonus) {
            publish(SkillingProductPrepareEvent(product))
        }
        if (product.cancelled) {
            return null
        }
        infernalTools.spend(player, infernalHarpoon)
        val fishingXp = if (product.grantsExperience) product.experience else 0.0
        if (fishingXp > 0.0) {
            statAdvance(product.skill, fishingXp)
        }
        statAdvance("stat.cooking", cookingXp / 2.0 * product.count * xpMods.get(player, "stat.cooking"))
        onAwarded()
        // Completion still credits the catch, but no raw product survives for storage.
        publish(
            SkillingActionCompleteEvent(
                player,
                SkillingActionContext.Product(
                    skill = product.skill,
                    item = product.item,
                    count = 0,
                    experienceGranted = fishingXp,
                    source = product.source,
                    isBonus = product.isBonus,
                ),
            )
        )
        if (!product.isBonus) {
            publish(SkillingProductAwardedEvent(product))
        }
        return 0
    }

    // UNVERIFIED: with no free slot a big fish falls to the ground (the sources only keep it out of the barrel)
    private fun ProtectedAccess.dropBigFish(
        product: SkillingProduct,
        onAwarded: ProtectedAccess.() -> Unit,
    ) {
        invAddOrDrop(objRepo, product.item, product.count)
        val fishingXp = if (product.grantsExperience) product.experience else 0.0
        if (fishingXp > 0.0) {
            statAdvance(product.skill, fishingXp)
        }
        player.recordSkillingProduct(product.skill, product.item, product.count)
        onAwarded()
        publish(
            SkillingActionCompleteEvent(
                player,
                SkillingActionContext.Product(
                    skill = product.skill,
                    item = product.item,
                    count = product.count,
                    experienceGranted = fishingXp,
                    source = product.source,
                ),
            )
        )
        publish(SkillingProductAwardedEvent(product))
    }

    private fun cookingXpByRaw(): Map<String, Double> =
        cachedCookingXp
            ?: CookingFoodsRow.all()
                .associate { it.input.internalName to it.xp / 10.0 }
                .also { cachedCookingXp = it }

    private companion object {
        private const val CATCH_QUEUE = "queue.fishing_catch"

        private const val SAME_TICK = 1
        private const val PULL_OUT_SOUND = "synth.brutal_pulloutfish"
        private const val CASKET = "obj.casket"
        private const val SPENT_SKILLS_NECKLACE = "obj.jewl_necklace_of_skills"
        private const val SKILLS_NECKLACE_CASKET_BONUS = 1
        private const val HARPOON = "obj.harpoon"
        private const val DRAGON_HARPOON = "obj.dragon_harpoon"
        private const val DRAGON_HARPOON_LEVEL = 61
        private const val BARB_TAIL_HARPOON = "obj.hunting_barbed_harpoon"
        private const val INFERNAL_HARPOON_LEVEL = 75
        private const val CRYSTAL_HARPOON = "obj.crystal_harpoon"
        private const val CRYSTAL_HARPOON_INACTIVE = "obj.crystal_harpoon_inactive"
        private const val CRYSTAL_HARPOON_LEVEL = 71
        private const val DRAGON_HARPOON_BONUS = 20
        private const val CRYSTAL_HARPOON_BONUS = 35
        private const val SONG_OF_THE_ELVES = "quest_songoftheelves"

        private const val BARBARIAN_ROD = "obj.brut_fishing_rod"
        private const val SANDWORMS = "obj.piscarilius_sandworms"
        private const val SHARK_LURE = "obj.shark_lure"
        private const val DIABOLIC_WORMS = "obj.diabolic_worms"
        private const val DIABOLIC_WORMS_XP_MULTIPLIER = 0.66
        private const val FISH_OFFCUTS = "obj.brut_fish_cuts"
        private const val FINE_FISH_OFFCUTS = "obj.sailing_fine_fish_offcuts"

        private val SHARK_LURE_QUANTITIES = listOf(1, 3, 5)
    }
}
