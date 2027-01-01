package org.rsmod.content.other.greegrees

import dev.openrune.types.NpcServerType
import dev.openrune.types.enums.enum
import jakarta.inject.Inject
import org.rsmod.api.npc.aggression.AggressionToleranceHook
import org.rsmod.api.table.QuestRow
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player

internal class ApeAtollTolerance @Inject constructor(private val greegrees: Greegrees) :
    AggressionToleranceHook {
    private val afterMonkeyMadness =
        enum<NpcServerType, Boolean>("ape_atoll_tolerance").associate { (npc, tolerant) ->
            npc.id to (tolerant == true)
        }

    override fun isTolerant(npc: Npc, player: Player): Boolean =
        player.knockedOut || isAtPeace(npc, player)

    fun isAtPeace(npc: Npc, player: Player): Boolean {
        val tolerant = afterMonkeyMadness[npc.type.id] ?: return false
        return greegrees.held(player) != null || (tolerant && player.hasFinishedMonkeyMadness())
    }

    private fun Player.hasFinishedMonkeyMadness(): Boolean =
        QuestRequirements.hasReached(this, MM2, MM2_PROGRESS, MM2_COMPLETE)

    private companion object {
        const val MM2 = "quest_monkeymadness2"
        const val MM2_PROGRESS = "varbit.mm2_progress"
        val MM2_COMPLETE: Int = QuestRow.getRow("dbrow.quest_monkeymadness2").endstate
    }
}
