package org.rsmod.content.bosses.corporealbeast

import dev.openrune.ServerCacheManager
import jakarta.inject.Inject
import org.rsmod.api.death.NpcDeath
import org.rsmod.api.npc.access.StandardNpcAccess
import org.rsmod.api.player.hook.TeleportType
import org.rsmod.api.player.ironman.isAnyIronman
import org.rsmod.api.player.output.ChatType
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.repo.loc.LocRepository
import org.rsmod.api.script.onNpcQueue
import org.rsmod.api.script.onOpLoc1
import org.rsmod.content.travel.maptransports.MapTransportTable
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.game.loc.LocShape
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class CorporealBeastIronmanRoom
@Inject
constructor(
    private val transports: MapTransportTable,
    private val locRepo: LocRepository,
    private val playerList: PlayerList,
    private val death: NpcDeath,
) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1("loc.corp_cave_entrance") { enterCave(it.loc) }
        onNpcQueue(checkNotNull(ServerCacheManager.getNpc("npc.corp_beast")), "queue.death") {
            die()
        }
    }

    fun joinFight(beast: Npc, player: Player) {
        if (!isHomeOf(beast)) return
        val fighter = player.uid.uuid + 1
        when (beast.vars[FIGHTER]) {
            NOBODY -> {
                beast.vars[FIGHTER] = fighter
                setBrazier("loc.corp_ironman_brazier_on")
            }
            fighter -> return
            else -> beast.vars[FIGHTER] = SEVERAL
        }
    }

    // UNVERIFIED: that the brazier goes out as the beast dies or is reset.
    fun endFight(beast: Npc) {
        if (isHomeOf(beast)) setBrazier("loc.corp_ironman_brazier_off")
    }

    private suspend fun ProtectedAccess.enterCave(cave: BoundLocInfo) {
        if (isInCombat()) {
            // UNVERIFIED: the wording (no recording of it).
            mes("You can't enter the cave while you're in combat.")
            return
        }
        if (player.isAnyIronman && player.combatLevel >= IRONMAN_LEVEL) {
            arriveDelay()
            telejump(LOBBY, TeleportType.Exempt)
        } else {
            with(transports) { travel(cave.id, op = 1) }
        }
    }

    private suspend fun StandardNpcAccess.die() {
        endFight(npc)
        if (npc.vars[FIGHTER] != SEVERAL) {
            death.deathWithDrops(this)
            return
        }
        death.deathNoDrops(this)
        // UNVERIFIED: that this room says it in the words of every other ironman's shared kill.
        findHero(playerList)
            ?.takeIf { it.isAnyIronman }
            ?.mes(
                "As an Ironman, you don't get loot if other players helped you kill the monster.",
                ChatType.Spam,
            )
    }

    private fun setBrazier(type: String) {
        val brazier = locRepo.findExact(BRAZIER, LocShape.CentrepieceStraight) ?: return
        locRepo.add(BRAZIER, type, Int.MAX_VALUE, brazier.angle, brazier.shape)
    }

    private fun isHomeOf(beast: Npc): Boolean =
        beast.spawnCoords.level == BRAZIER.level &&
            beast.spawnCoords.chebyshevDistance(BRAZIER) <= ROOM_REACH

    private companion object {
        private const val FIGHTER = "varn.corporeal_beast_fighter"
        private const val NOBODY = 0
        private const val SEVERAL = -1

        private const val IRONMAN_LEVEL = 90
        private const val ROOM_REACH = 30

        // UNVERIFIED: the tile (the one the other room's entrance leads to, in this copy).
        private val LOBBY = CoordGrid(2964, 4254, 2)
        private val BRAZIER = CoordGrid(2969, 4259, 2)
    }
}
