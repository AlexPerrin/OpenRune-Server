package org.rsmod.content.other.special.weapons

import dev.openrune.types.ItemServerType
import jakarta.inject.Inject
import org.rsmod.api.combat.commons.CombatAttack
import org.rsmod.api.combat.commons.CombatEffects
import org.rsmod.api.combat.manager.RangedAmmoManager
import org.rsmod.api.config.constants
import org.rsmod.api.config.refs.params
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.quiver
import org.rsmod.api.player.stat.magicLvl
import org.rsmod.api.weapons.MagicWeapon
import org.rsmod.api.weapons.MeleeWeapon
import org.rsmod.api.weapons.RangedWeapon
import org.rsmod.api.weapons.WeaponAttackManager
import org.rsmod.api.weapons.WeaponMap
import org.rsmod.api.weapons.WeaponRepository
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.PathingEntity
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.type.getInvObj
import org.rsmod.game.type.getOrNull

class SalamanderWeapons @Inject constructor(private val ammunition: RangedAmmoManager) :
    WeaponMap {
    override fun WeaponRepository.register(manager: WeaponAttackManager) {
        val poison = Breath(manager, ammunition, "spotanim.poisonbreath")
        // UNVERIFIED: the breath of the other four (only the swamp lizard's is recorded).
        val fire = Breath(manager, ammunition, "spotanim.firebreath")
        register("obj.green_salamander", poison, poisons = true)
        register("obj.orange_salamander", fire)
        register("obj.red_salamander", fire)
        register("obj.black_salamander", fire)
        register("obj.mountain_salamander", fire)
    }

    private fun WeaponRepository.register(obj: String, breath: Breath, poisons: Boolean = false) {
        register(obj, Scorch(breath, poisons))
        register(obj, Flare(breath))
        register(obj, Blaze(breath))
    }

    private class Breath(
        val manager: WeaponAttackManager,
        private val ammunition: RangedAmmoManager,
        private val spotanim: String,
    ) {
        fun attack(
            access: ProtectedAccess,
            target: PathingEntity,
            weapon: InvObj,
            sound: String,
            hit: (weapon: ItemServerType, tar: ItemServerType) -> Unit,
        ): Boolean {
            val type = getInvObj(weapon)
            val tar = getOrNull(access.player.quiver)
            if (!ammunition.attemptAmmoUsage(access.player, type, tar) || tar == null) {
                manager.stopCombat(access)
                return true
            }
            access.anim("seq.human_attack_salamander")
            access.spotanim(spotanim, height = 104, slot = constants.spotanim_slot_combat)
            access.soundSynth(sound)
            hit(type, tar)
            ammunition.burnQuiverAmmo(access.player, tar)
            manager.continueCombat(access, target)
            return true
        }
    }

    private class Scorch(private val breath: Breath, private val poisons: Boolean) : MeleeWeapon {
        override suspend fun ProtectedAccess.attack(
            target: Npc,
            attack: CombatAttack.Melee,
        ): Boolean = scorch(target, attack)

        override suspend fun ProtectedAccess.attack(
            target: Player,
            attack: CombatAttack.Melee,
        ): Boolean = scorch(target, attack)

        private fun ProtectedAccess.scorch(
            target: PathingEntity,
            attack: CombatAttack.Melee,
        ): Boolean {
            val weapon = attack.weapon ?: return false
            return breath.attack(this, target, weapon, "synth.salamander_flame") { _, _ ->
                val manager = breath.manager
                val damage =
                    manager.rollMeleeDamage(
                        source = this,
                        target = target,
                        attack = attack,
                        accuracyMultiplier = 1.0,
                        maxHitMultiplier = 1.0,
                    )
                manager.giveCombatXp(this, target, attack, damage)
                manager.queueMeleeHit(this, target, damage)
                if (poisons && damage > 0 && random.randomBoolean(POISON_ODDS)) {
                    when (target) {
                        is Npc -> CombatEffects.poison(target, POISON_DAMAGE)
                        is Player -> CombatEffects.poison(target, POISON_DAMAGE)
                    }
                }
            }
        }
    }

    private class Flare(private val breath: Breath) : RangedWeapon {
        override suspend fun ProtectedAccess.attack(
            target: Npc,
            attack: CombatAttack.Ranged,
        ): Boolean = flare(target, attack)

        override suspend fun ProtectedAccess.attack(
            target: Player,
            attack: CombatAttack.Ranged,
        ): Boolean = flare(target, attack)

        private fun ProtectedAccess.flare(
            target: PathingEntity,
            attack: CombatAttack.Ranged,
        ): Boolean =
            breath.attack(this, target, attack.weapon, "synth.salamander_blaze") { _, tar ->
                val manager = breath.manager
                val damage = manager.rollRangedDamage(this, target, attack)
                manager.giveCombatXp(this, target, attack, damage)
                manager.queueRangedHit(this, target, tar, damage, clientDelay = 0)
            }
    }

    private class Blaze(private val breath: Breath) : MagicWeapon {
        override suspend fun ProtectedAccess.attack(
            target: Npc,
            attack: CombatAttack.Staff,
        ): Boolean = blaze(target, attack)

        override suspend fun ProtectedAccess.attack(
            target: Player,
            attack: CombatAttack.Staff,
        ): Boolean = blaze(target, attack)

        private fun ProtectedAccess.blaze(
            target: PathingEntity,
            attack: CombatAttack.Staff,
        ): Boolean =
            breath.attack(this, target, attack.weapon, "synth.salamander_scorch") { weapon, _ ->
                val manager = breath.manager
                manager.setNextAttackDelay(this, weapon.param(params.attackrate))
                // UNVERIFIED: a missed Blaze shows a hit of 0 and no splash.
                val damage =
                    if (manager.rollStaffAccuracy(this, target, attack)) {
                        val bonus = weapon.param(params.npc_magic_damage_bonus)
                        val baseMaxHit = (320 + player.magicLvl * (64 + bonus)) / 640
                        manager.rollStaffMaxHit(this, target, baseMaxHit)
                    } else {
                        0
                    }
                manager.giveCombatXp(this, target, attack, damage)
                manager.queueMagicHit(this, target, damage, clientDelay = 0)
            }
    }

    private companion object {
        const val POISON_ODDS = 4
        const val POISON_DAMAGE = 6
    }
}
