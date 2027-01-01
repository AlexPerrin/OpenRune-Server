package org.rsmod.content.other.greegrees

import dev.openrune.types.ItemServerType
import jakarta.inject.Inject
import org.rsmod.api.area.checker.AreaChecker
import org.rsmod.api.death.NpcAttackValidateHook
import org.rsmod.api.death.NpcAttackValidateResult
import org.rsmod.api.death.PvPAttackValidateHook
import org.rsmod.api.death.PvPAttackValidateResult
import org.rsmod.api.player.hook.HeldEquipValidateHook
import org.rsmod.api.player.isInCombat
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player

// UNVERIFIED: the wording of the three refusals (guess)
private const val OUT_OF_REACH = "The greegree's magic does not reach this far from Ape Atoll."
private const val IN_COMBAT = "You can't hold a greegree while in combat."
private const val NO_ATTACK = "You can't attack while you are a monkey."

internal class GreegreeEquipHook
@Inject
constructor(private val greegrees: Greegrees, private val areas: AreaChecker) : HeldEquipValidateHook {
    override fun validate(player: Player, type: ItemServerType): String? =
        when {
            greegrees.of(type) == null -> null
            !areas.inArea(Greegrees.REACH, player.coords) -> OUT_OF_REACH
            player.isInCombat() -> IN_COMBAT
            else -> null
        }
}

internal class GreegreeNpcAttackHook @Inject constructor(private val greegrees: Greegrees) :
    NpcAttackValidateHook {
    override fun validate(player: Player, npc: Npc): NpcAttackValidateResult =
        if (greegrees.held(player) == null) {
            NpcAttackValidateResult.Pass
        } else {
            NpcAttackValidateResult.Deny(NO_ATTACK)
        }
}

internal class GreegreePlayerAttackHook @Inject constructor(private val greegrees: Greegrees) :
    PvPAttackValidateHook {
    override fun validate(attacker: Player, target: Player): PvPAttackValidateResult =
        if (greegrees.held(attacker) == null) {
            PvPAttackValidateResult.Pass
        } else {
            PvPAttackValidateResult.Deny(NO_ATTACK)
        }
}
