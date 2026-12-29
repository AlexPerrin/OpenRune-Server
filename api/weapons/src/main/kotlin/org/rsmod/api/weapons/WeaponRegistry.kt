package org.rsmod.api.weapons

import dev.openrune.types.ItemServerType
import org.rsmod.game.inv.InvObj

public class WeaponRegistry {
    private val melee = hashMapOf<Int, MeleeWeapon>()
    private val ranged = hashMapOf<Int, RangedWeapon>()
    private val magic = hashMapOf<Int, MagicWeapon>()

    public fun getMelee(obj: InvObj?): MeleeWeapon? = melee[obj?.id]

    public fun getRanged(obj: InvObj): RangedWeapon? = ranged[obj.id]

    public fun getMagic(obj: InvObj): MagicWeapon? = magic[obj.id]

    public fun add(obj: ItemServerType, weapon: Weapon<*>): Result.Add {
        val previous =
            when (weapon) {
                is MeleeWeapon -> melee.putIfAbsent(obj.id, weapon)
                is RangedWeapon -> ranged.putIfAbsent(obj.id, weapon)
                is MagicWeapon -> magic.putIfAbsent(obj.id, weapon)
                else -> error("Weapon has no combat style: $weapon")
            }
        return if (previous == null) Result.Add.Success else Result.Add.AlreadyAdded
    }

    public fun remove(obj: ItemServerType) {
        melee.remove(obj.id)
        ranged.remove(obj.id)
        magic.remove(obj.id)
    }

    public class Result {
        public sealed class Add {
            public data object Success : Add()

            public sealed class Failure : Add()

            public data object AlreadyAdded : Failure()
        }
    }
}
