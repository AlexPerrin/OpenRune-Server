package org.rsmod.content.bosses.corporealbeast

import jakarta.inject.Inject
import org.rsmod.annotations.InternalApi
import org.rsmod.api.bosses.dsl.*
import org.rsmod.api.bosses.runtime.BossCombat
import org.rsmod.api.bosses.runtime.BossDeps
import org.rsmod.api.bosses.runtime.BossPluginScript
import org.rsmod.api.bosses.runtime.clearOwnedNpcs
import org.rsmod.api.bosses.runtime.runAbility
import org.rsmod.api.bosses.runtime.startEncounter
import org.rsmod.api.bosses.spec.Condition
import org.rsmod.api.bosses.spec.Effect
import org.rsmod.api.bosses.spec.TargetExpr
import org.rsmod.api.combat.commons.types.MeleeAttackType
import org.rsmod.api.npc.events.NpcHitEvents
import org.rsmod.api.npc.isAliveInWorld
import org.rsmod.api.player.isValidTarget
import org.rsmod.api.player.ui.ifCloseOverlay
import org.rsmod.api.player.ui.ifOpenOverlay
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.api.script.onAiTimer
import org.rsmod.api.script.onArea
import org.rsmod.api.script.onAreaExit
import org.rsmod.events.EventBus
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.hit.HitType as EngineHitType
import org.rsmod.map.zone.ZoneKey
import org.rsmod.plugin.scripts.ScriptContext

class CorporealBeast
@Inject
constructor(
    deps: BossDeps,
    private val eventBus: EventBus,
    private val core: DarkEnergyCore,
    private val healing: CorporealBeastHealing,
    private val ironmanRoom: CorporealBeastIronmanRoom,
) : BossPluginScript(deps) {

    private var Player.damageDealt by intVarBit("varbit.corp_beast_damage")

    private val hasNoCore = Condition.Custom { beast, _ -> !core.isOut(beast) }

    override val spec =
        boss("npc.corp_beast") {
            stats(attackRate = ATTACK_RATE)

            val rollCore =
                ability(
                    "roll_core",
                    whenever(
                        hasNoCore and chance(1, outOf = CORE_ODDS),
                        sequence(nextAttackIn(ATTACK_RATE), external(SEND_CORE)),
                    ),
                )
            val rollCoreWhenWeak = whenever(HpBelow(WEAK_HP), run(rollCore))

            fun attack(name: String, effect: Effect) =
                ability(name, sequence(external(JOIN_FIGHT), effect, rollCoreWhenWeak))

            val melee = attack("melee", melee())
            val strong = attack("strong", strongMagic())
            val drain = attack("drain", drainingMagic())
            val splash = attack("splash", splashingMagic())

            phase("fight") {
                weightedSelectorRandom {
                    +random(melee, weight = MELEE_WEIGHT, requires = WithinMeleeRange)
                    +random(strong, weight = MAGIC_WEIGHT)
                    +random(drain, weight = MAGIC_WEIGHT)
                    +random(splash, weight = MAGIC_WEIGHT)
                }
            }

            ability(STOMP, stomp())
            onIncomingHit(rollCore, requires = hitDamageAtLeast(CORE_HIT))
        }

    override fun ScriptContext.startup() {
        BossCombat.register(this, spec, deps, onHit = { onBeastHit() })
        deps.extensionRegistry.register(SEND_CORE) { context -> core.send(context.npc) }
        deps.extensionRegistry.register(JOIN_FIGHT) { context ->
            if (context.npc.hitpoints > 0) ironmanRoom.joinFight(context.npc, context.target)
        }

        onAiTimer("npc.corp_beast") { if (npc.isAliveInWorld()) npc.pulse() }

        onArea(DarkEnergyCore.LAIR) {
            if (!player.isFightingBeast()) player.damageDealt = 0
            player.ifOpenOverlay(DAMAGE_COUNT, DAMAGE_COUNT_TARGET, eventBus)
        }
        onAreaExit(DarkEnergyCore.LAIR) { player.ifCloseOverlay(DAMAGE_COUNT, eventBus) }
    }

    private fun Npc.pulse() {
        val under =
            deps.playerList.firstOrNull {
                it.isValidTarget() && it.level == level && isWithinDistance(it, 0)
            }
        if (under != null) deps.runAbility(this, under, STOMP)
        if (healing.isLeftAlone(this)) reset() else healing.heal(this)
    }

    // UNVERIFIED: that the counts go with the reset (the news says only "in full").
    @OptIn(InternalApi::class)
    private fun Npc.reset() {
        clearCounts(this)
        ironmanRoom.endFight(this)
        deps.startEncounter(this, spec)
        setRespawnValues()
    }

    // UNVERIFIED: which of the two attack animations it plays when.
    private fun melee(): Effect =
        sequence(
            oneOf(anim("seq.corpbeast_swiping_attack"), anim("seq.corpbeast_stomp_attack")),
            hit {
                damage(Accuracy(Roll(0..MELEE_MAX), meleeAttackType = MeleeAttackType.Crush))
                type(Melee)
            },
        )

    // UNVERIFIED: each magic attack's animation and projectile are matched by their cache names.
    private fun strongMagic(): Effect =
        sequence(
            anim("seq.corpbeast_sprite_shoot_3"),
            projectile(
                spotanim = "spotanim.corp_spirit_beast_strong_proj",
                travel = MAGIC_FLIGHT,
                resolveOnImpact = true,
                hit =
                    hit {
                        damage(Accuracy(Roll(0..STRONG_MAX)))
                        type(Magic)
                        penetration(MAGIC_PENETRATION)
                    },
            ),
        )

    private fun drainingMagic(): Effect =
        sequence(
            anim("seq.corpbeast_sprite_shoot_1"),
            projectile(
                spotanim = "spotanim.corp_spirit_beast_weak_proj",
                travel = MAGIC_FLIGHT,
                resolveOnImpact = true,
                hit =
                    hit {
                        damage(Accuracy(Roll(0..DRAIN_MAX)))
                        type(Magic)
                        penetration(MAGIC_PENETRATION)
                        lifesteal(DRAIN_HEAL_PERCENT)
                        // UNVERIFIED: the chance of a drain, and both messages.
                        onHit(
                            chance(
                                oneIn = 2,
                                oneOf(
                                    drain("stat.magic", "Your Magic has been slightly drained!"),
                                    drain("stat.prayer", "Your Prayer has been slightly drained!"),
                                ),
                            )
                        )
                    },
            ),
        )

    private fun drain(stat: String, message: String): Effect =
        parallel(
            oneOf(statDrain(stat, amount = 1), statDrain(stat, amount = 2)),
            message(message),
        )

    private fun splashingMagic(): Effect {
        val around =
            area(
                offset(ImpactTile, -SHARD_REACH, -SHARD_REACH),
                offset(ImpactTile, SHARD_REACH, SHARD_REACH),
            )
        // UNVERIFIED: the pieces fly as the whole does.
        val shard =
            projectile(
                spotanim = SPLASH_PROJECTILE,
                travel = "projanim.corporeal_beast_shard",
                from = ImpactTile,
                target = CurrentTile,
                impact = SPLASH,
                onImpact = burst(direct = SHARD_MAX, beside = SHARD_BESIDE_MAX),
            )
        return sequence(
            anim("seq.corpbeast_sprite_shoot_2"),
            projectile(
                spotanim = SPLASH_PROJECTILE,
                travel = MAGIC_FLIGHT,
                target = CurrentTargetTile,
                impact = SPLASH,
                onImpact =
                    parallel(
                        burst(direct = SPLASH_MAX, beside = SPLASH_BESIDE_MAX),
                        onTiles(randomFreeTiles(around, SHARDS..SHARDS), shard),
                    ),
            ),
        )
    }

    private fun burst(direct: Int, beside: Int): Effect =
        onEach(
            TargetExpr.AllInRadius(1, ImpactTile),
            parallel(
                external(JOIN_FIGHT),
                whenever(targetWithin(0, of = ImpactTile), magicHit(direct), magicHit(beside)),
            ),
        )

    private fun magicHit(max: Int): Effect = hit {
        damage(0..max).roll()
        type(Magic)
        penetration(MAGIC_PENETRATION)
    }

    private fun stomp(): Effect =
        parallel(
            anim("seq.corp_double_stomp"),
            spotanim("spotanim.corp_ground_stomp"),
            onEach(
                TargetExpr.AllInRadius(0),
                parallel(
                    external(JOIN_FIGHT),
                    hit {
                        damage(STOMP_DAMAGE).roll()
                        type(Typeless)
                    },
                ),
            ),
        )

    private fun NpcHitEvents.Impact.onBeastHit() {
        val player = if (hit.isFromPlayer) hit.resolvePlayerSource(deps.playerList) else null
        if (player != null && hit.damage > 0) ironmanRoom.joinFight(npc, player)
        if (
            player != null &&
                hit.type != EngineHitType.Typeless &&
                !healing.isBeforeAnother(npc, player)
        ) {
            player.damageDealt = (player.damageDealt + hit.damage).coerceAtMost(MAX_COUNT)
        }
        if (npc.hitpoints > 0) return
        deps.clearOwnedNpcs(npc)
        // UNVERIFIED: the tick the counts go back to 0; RuneLite sees it before the beast is gone.
        deps.worldQueues.add(1) { clearCounts(npc) }
    }

    private fun clearCounts(beast: Npc) {
        deps.playerList
            .filter { it.hasHurt(beast) && !healing.isBeforeAnother(beast, it) }
            .forEach { it.damageDealt = 0 }
    }

    private fun Player.isFightingBeast(): Boolean =
        deps.npcRepo.findAll(ZoneKey.from(coords), LAIR_ZONES).any {
            it.isType("npc.corp_beast") && it.hitpoints > 0 && hasHurt(it)
        }

    private fun Player.hasHurt(beast: Npc): Boolean =
        beast.heroPoints.toMutableList().any { it.uuid == uuid }

    private companion object {
        private const val DAMAGE_COUNT = "interface.corp_beast"
        private const val DAMAGE_COUNT_TARGET = "component.toplevel_osrs_stretch:overlay_hud"

        private const val MAGIC_FLIGHT = "projanim.corporeal_beast_magic"
        private const val SPLASH_PROJECTILE = "spotanim.corp_spirit_beast_mid_proj"
        private const val SPLASH = "spotanim.corp_magic_splash"

        private const val SEND_CORE = "corporeal_beast.send_core"
        private const val JOIN_FIGHT = "corporeal_beast.join_fight"

        private const val ATTACK_RATE = 4
        private const val MELEE_WEIGHT = 2
        private const val MAGIC_WEIGHT = 1
        private const val MELEE_MAX = 33
        private const val STRONG_MAX = 65
        private const val DRAIN_MAX = 55
        private const val DRAIN_HEAL_PERCENT = 50
        private const val SPLASH_MAX = 40
        private const val SPLASH_BESIDE_MAX = 30
        private const val SHARD_MAX = 30
        private const val SHARD_BESIDE_MAX = 20
        private const val SHARDS = 6
        private const val SHARD_REACH = 3
        private const val MAGIC_PENETRATION = 67

        private const val STOMP = "stomp"
        private val STOMP_DAMAGE = 30..51

        private const val CORE_ODDS = 8
        private const val CORE_HIT = 32
        private const val WEAK_HP = 0.5

        private const val MAX_COUNT = 4095
        private const val LAIR_ZONES = 5
    }
}
