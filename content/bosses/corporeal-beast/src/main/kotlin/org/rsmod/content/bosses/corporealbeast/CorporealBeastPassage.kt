package org.rsmod.content.bosses.corporealbeast

import jakarta.inject.Inject
import org.rsmod.api.player.hook.TeleportType
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLoc2
import org.rsmod.content.other.pets.PetFollowers
import org.rsmod.game.entity.PlayerList
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class CorporealBeastPassage
@Inject
constructor(private val playerList: PlayerList, private val followers: PetFollowers) :
    PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1(PASSAGE) { goThrough(it.loc) }
        onOpLoc2(PASSAGE) { peek(it.loc) }
    }

    private suspend fun ProtectedAccess.goThrough(passage: BoundLocInfo) {
        arriveDelay()
        val entering = coords.x < passage.coords.x
        if (entering && followers.hasFollower(player)) {
            mes("Your follower hides in fear and refuses to enter the cave.")
            return
        }
        // UNVERIFIED: they are on the other side at once, in their own row (no recording of it).
        val steps = passage.adjustedWidth + 1
        telejump(coords.translateX(if (entering) steps else -steps), TeleportType.Exempt)
    }

    private fun ProtectedAccess.peek(passage: BoundLocInfo) {
        val count =
            playerList.count {
                it.coords.chebyshevDistance(passage.coords) <= ROOM_REACH &&
                    inArea(DarkEnergyCore.LAIR, it.coords)
            }
        // UNVERIFIED: the wording (the news post says only that it tells how many are inside).
        val adventurers =
            when (count) {
                0 -> "no adventurers"
                1 -> "1 adventurer"
                else -> "$count adventurers"
            }
        mes("You look inside the passage and see $adventurers inside the cave.")
    }

    private companion object {
        private const val PASSAGE = "loc.corp_beast_entrance"
        private const val ROOM_REACH = 40
    }
}
