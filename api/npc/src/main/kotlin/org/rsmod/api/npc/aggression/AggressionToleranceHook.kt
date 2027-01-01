package org.rsmod.api.npc.aggression

import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player

public fun interface AggressionToleranceHook {
    public fun isTolerant(npc: Npc, player: Player): Boolean
}
