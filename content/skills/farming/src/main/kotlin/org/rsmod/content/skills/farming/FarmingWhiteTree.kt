package org.rsmod.content.skills.farming

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.invtx.add
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.api.player.stat.statAdvance
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.player.vars.showVarBit
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onPlayerLogin
import org.rsmod.api.script.onPlayerSoftTimer
import org.rsmod.api.stats.xpmod.XpModifiers
import org.rsmod.api.table.QuestRow
import org.rsmod.content.quest.manager.QuestRequirementResolver
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

@Singleton
internal class FarmingWhiteTree
@Inject
constructor(
    private val requirements: QuestRequirementResolver,
    private val xpMods: XpModifiers,
) {
    private val questEnd by lazy { QuestRow.getRow("dbrow.$QUEST").endstate }

    private fun available(player: Player): Boolean =
        requirements.hasCompleted(player, QUEST) || player.vars[QUEST_PROGRESS] >= questEnd

    internal fun refresh(player: Player, millis: Long = System.currentTimeMillis()) {
        takeOutSavedTree(player)
        if (!available(player)) return
        val fruit = fruit(player, millis)
        player.showVarBit(TREE, EMPTY + fruit)
        if (fruit < MAX_FRUIT) {
            player.softTimer(TIMER, FarmingClock.ticksUntilNext(player, REGROW_MINUTES, millis))
        } else {
            player.clearSoftTimer(TIMER)
        }
    }

    internal fun fruit(player: Player, millis: Long = System.currentTimeMillis()): Int {
        if (!available(player)) return 0
        val regrowing = player.vars[CLOCK] - FarmingClock.cycle(player, REGROW_MINUTES, millis)
        return MAX_FRUIT - regrowing.coerceIn(0, MAX_FRUIT.toLong()).toInt()
    }

    internal fun pick(player: Player, millis: Long = System.currentTimeMillis()): Boolean {
        val fruit = fruit(player, millis)
        if (fruit == 0) return false
        val award = player.invTransaction(player.inv) {
            add(select(player.inv), FRUIT.asRSCM(RSCMType.OBJ), 1)
        }
        if (!award.success) return false
        val now = FarmingClock.cycle(player, REGROW_MINUTES, millis).toInt()
        VarPlayerIntMapSetter.set(player, CLOCK, now + MAX_FRUIT - fruit + 1)
        refresh(player, millis)
        player.statAdvance(STAT_FARMING, HARVEST_XP * xpMods.get(player, STAT_FARMING))
        return true
    }

    private fun takeOutSavedTree(player: Player) {
        val saved = player.vars[TREE]
        if (saved !in EMPTY..FULL) return
        VarPlayerIntMapSetter.set(player, CLOCK, player.vars[CLOCK] + FULL - saved)
        VarPlayerIntMapSetter.set(player, TREE, 0)
    }

    internal companion object {
        const val TREE = "varbit.garden_white_tree_varbit"
        const val CLOCK = "varp.farming_white_tree_clock"
        const val TIMER = "timer.farming_white_tree"
        const val QUEST = "quest_gardenoftranquillity"
        const val QUEST_PROGRESS = "varbit.garden_quest"
        const val FRUIT = "obj.garden_white_tree_fruit"
        const val EMPTY = 8
        const val FULL = 12
        private const val MAX_FRUIT = FULL - EMPTY
        private const val REGROW_MINUTES = 5
        private const val HARVEST_XP = 12.0
    }
}

internal class FarmingWhiteTreeScript @Inject constructor(private val tree: FarmingWhiteTree) :
    PluginScript() {
    override fun ScriptContext.startup() {
        onPlayerLogin { tree.refresh(player) }
        onPlayerSoftTimer(FarmingWhiteTree.TIMER) { tree.refresh(player) }
        for (fruit in FRUIT_LOCS) {
            onOpLoc1(fruit) {
                faceLoc(it.loc)
                if (!tree.pick(player) && tree.fruit(player) > 0) {
                    mes("You don't have enough inventory space to hold any more fruit.")
                }
            }
        }
    }

    private companion object {
        val FRUIT_LOCS =
            listOf(
                "loc.garden_white_tree_fruit_1",
                "loc.garden_white_tree_fruit_2",
                "loc.garden_white_tree_fruit_3",
                "loc.garden_white_tree_fruit_4",
            )
    }
}
