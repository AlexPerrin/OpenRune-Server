package org.rsmod.content.other.greegrees

import org.rsmod.api.combat.commons.npc.NpcAttackHook
import org.rsmod.api.death.NpcAttackValidateHook
import org.rsmod.api.death.PvPAttackValidateHook
import org.rsmod.api.npc.aggression.AggressionToleranceHook
import org.rsmod.api.player.hook.HeldEquipValidateHook
import org.rsmod.plugin.module.PluginModule

class GreegreesModule : PluginModule() {
    override fun bind() {
        addSetBinding<AggressionToleranceHook>(ApeAtollTolerance::class.java)
        addSetBinding<HeldEquipValidateHook>(GreegreeEquipHook::class.java)
        addSetBinding<NpcAttackHook>(MarimGuardBlows::class.java)
        addSetBinding<NpcAttackHook>(RavineArcherArrows::class.java)
        addSetBinding<NpcAttackValidateHook>(GreegreeNpcAttackHook::class.java)
        addSetBinding<PvPAttackValidateHook>(GreegreePlayerAttackHook::class.java)
    }
}
