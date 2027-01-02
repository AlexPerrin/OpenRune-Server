package org.rsmod.content.bosses.corporealbeast

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.area.checker.AreaChecker
import org.rsmod.api.bosses.dsl.*
import org.rsmod.api.bosses.runtime.BossCombat
import org.rsmod.api.bosses.runtime.BossDeps
import org.rsmod.api.bosses.runtime.BossPluginScript
import org.rsmod.api.bosses.runtime.clearOwnedNpcs
import org.rsmod.api.bosses.runtime.encounter
import org.rsmod.api.bosses.runtime.ownerOf
import org.rsmod.api.bosses.runtime.spawnOwnedNpc
import org.rsmod.api.bosses.spec.Condition
import org.rsmod.api.bosses.spec.TargetExpr
import org.rsmod.api.death.NpcDeath
import org.rsmod.api.mechanics.toxins.impl.NpcPoison
import org.rsmod.api.npc.heal
import org.rsmod.api.player.hit.queueHit
import org.rsmod.api.player.isValidTarget
import org.rsmod.api.player.stat.hitpoints
import org.rsmod.api.script.onNpcQueue
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.util.PathingEntityCommon
import org.rsmod.game.hit.HitType as EngineHitType
import org.rsmod.game.proj.ProjAnim
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.ScriptContext

class DarkEnergyCore
@Inject
constructor(deps: BossDeps, private val areas: AreaChecker, private val death: NpcDeath) :
    BossPluginScript(deps) {

    private val hasLanded = Condition.Custom { core, _ -> core.isVisible }

    private val isBesidePlayer = Condition.Custom { core, _ ->
        deps.playerList.any {
            it.isValidTarget() && it.level == core.level && core.isWithinDistance(it, 1)
        }
    }

    private val isSluggish = Condition.Custom { core, _ ->
        NpcPoison.isPoisoned(core) && core.vars[STEADIED] == 0
    }

    override val spec =
        boss(CORE) {
            ambient()
            stats(attackRate = LEECH_RATE)

            val leech =
                ability(
                    "leech",
                    parallel(
                        onEach(TargetExpr.AllInRadius(1), external(LEECH)),
                        // UNVERIFIED: the rate; the wiki says only "extremely slow".
                        whenever(isSluggish, nextAttackIn(SLUGGISH_RATE)),
                    ),
                )
            val leap = ability("leap", external(LEAP))

            phase("hunt") {
                weightedSelectorRandom {
                    +random(leech, weight = 1, requires = hasLanded and isBesidePlayer)
                    +random(leap, weight = 1, requires = hasLanded and !isBesidePlayer)
                }
            }
        }

    override fun ScriptContext.startup() {
        BossCombat.register(
            this,
            spec,
            deps,
            onHit = { if (npc.hitpoints <= 0 && npc.wasHitInFlight()) dieInFlight(npc) },
        )
        deps.extensionRegistry.register(LEECH) { context -> leech(context.npc, context.target) }
        deps.extensionRegistry.register(LEAP) { context -> leap(context.npc) }
        onNpcQueue(checkNotNull(ServerCacheManager.getNpc(CORE)), "queue.death") {
            death.deathWithDrops(this)
            deps.ownerOf(npc)?.let(deps::clearOwnedNpcs)
        }
    }

    fun isOut(beast: Npc): Boolean = deps.encounter(beast).hasOwnedNpc { it.isType(CORE) }

    fun send(beast: Npc) {
        val target = nextVictim(beast) ?: return
        val core = deps.spawnOwnedNpc(beast, CORE, target.coords) ?: return
        core.respawns = false
        fly(core, from = beast, to = target.coords)
    }

    private fun leap(core: Npc) {
        val beast = deps.ownerOf(core) ?: return
        val target = nextVictim(beast) ?: return
        if (NpcPoison.isPoisoned(core)) core.vars[STEADIED] = 1
        fly(core, from = core, to = target.coords)
    }

    private fun fly(core: Npc, from: Npc, to: CoordGrid) {
        val type = checkNotNull(ServerCacheManager.getProjectile("projanim.dark_core_leap"))
        val spotanim = "spotanim.dark_core_jump".asRSCM(RSCMType.SPOTANIM)
        val flight = ProjAnim.fromNpcToCoord(from, to, spotanim, type)
        deps.worldRepo.projAnim(flight)
        deps.npcRepo.hide(core, flight.serverCycles)
        PathingEntityCommon.telejump(core, deps.collision, to)
        deps.encounter(core).nextAttackTick =
            deps.mapClock.cycle + flight.serverCycles + LEECH_RATE
    }

    private fun nextVictim(beast: Npc): Player? {
        val players =
            deps.playerList.filter {
                it.isValidTarget() &&
                    it.coords.level == beast.coords.level &&
                    it.coords.chebyshevDistance(beast.spawnCoords) <= LAIR_REACH &&
                    areas.inArea(LAIR, it.coords)
            }
        val north = players.filter { it.coords.z >= beast.coords.z + beast.size }
        return north.maxByOrNull { it.coords.z } ?: players.maxByOrNull { it.coords.x }
    }

    private fun leech(core: Npc, player: Player) {
        if (!player.isValidTarget()) return
        val damage = deps.random.of(LEECH_DAMAGE)
        val hit = player.queueHit(core, 1, EngineHitType.Typeless, damage, deps.playerHitModifier)
        val beast = deps.ownerOf(core)?.takeIf { it.hitpoints > 0 } ?: return
        beast.heal(minOf(hit.damage, player.hitpoints) / 2)
    }

    private fun Npc.wasHitInFlight(): Boolean = lifecycleRevealCycle == deps.mapClock.cycle

    private fun dieInFlight(core: Npc) {
        deps.npcRepo.del(core, Int.MAX_VALUE)
    }

    companion object {
        const val LAIR = "area.corporeal_beast_lair"

        private const val CORE = "npc.dark_core"
        private const val STEADIED = "varn.dark_core_steadied"

        private const val LEECH = "dark_core.leech"
        private const val LEAP = "dark_core.leap"

        private const val LEECH_RATE = 2
        private const val SLUGGISH_RATE = 10
        private val LEECH_DAMAGE = 5..13
        private const val LAIR_REACH = 30
    }
}
