package org.rsmod.content.bosses.corporealbeast

import jakarta.inject.Inject
import org.rsmod.api.game.process.GameLifecycle
import org.rsmod.api.instances.BossInstanceRegistry
import org.rsmod.api.instances.InstanceAccess
import org.rsmod.api.instances.InstanceArea
import org.rsmod.api.instances.InstanceManager
import org.rsmod.api.instances.InstanceNpc
import org.rsmod.api.instances.InstanceScript
import org.rsmod.api.instances.InstanceSession
import org.rsmod.api.instances.InstanceSpec
import org.rsmod.api.invtx.FeeSplit
import org.rsmod.api.invtx.feeSplit
import org.rsmod.api.net.friendchat.FriendChatRank
import org.rsmod.api.net.friendchat.FriendChats
import org.rsmod.api.player.ironman.isAnyIronman
import org.rsmod.api.player.output.ChatType
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.api.script.onEvent
import org.rsmod.api.script.onPlayerLogin
import org.rsmod.api.script.onPlayerQueue
import org.rsmod.api.utils.format.formatAmount
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.ScriptContext

class CorporealBeastPortal
@Inject
constructor(
    registry: BossInstanceRegistry,
    private val friendChats: FriendChats,
    private val playerList: PlayerList,
) : InstanceScript(registry) {
    private var Player.seesExit by boolVarBit("varbit.corp_beast_insideinstance")

    override fun settingsRow(): String = "dbrow.instance_corporeal_beast"

    override fun area(): InstanceArea = LAIR

    override fun destroyWhenEmpty(): Boolean = true

    override fun recordsKillTime(player: Player): Boolean = false

    override fun ScriptContext.configure() {
        onEnterObject { enterLair(it) }
        onExitObject { defaultLeaveFlow() }
        onInstancePlayerJoin { player.seesExit = true }
        onInstancePlayerLeave { player.seesExit = false }
        onPlayerLogin { player.seesExit = false }
        onEvent<GameLifecycle.LateCycle> { queueEjections() }
        onPlayerQueue(EJECT) { eject() }
    }

    private suspend fun ProtectedAccess.enterLair(portal: BoundLocInfo) {
        if (joinChannelLair() || !mayOpenLair()) return
        // UNVERIFIED: the choice is worded as the recorded one of the King Black Dragon's lair.
        val pay =
            choice2(
                "Pay ${settingsRowData().fee.formatAmount} coins.",
                true,
                "Cancel.",
                false,
                title = "Enter a private Corporeal Beast lair?",
            )
        if (!pay || joinChannelLair() || !mayOpenLair()) return
        openLair(portal)
    }

    private suspend fun ProtectedAccess.joinChannelLair(): Boolean {
        val access = player.lairAccess() as? InstanceAccess.Code ?: return false
        val session = manager.sessionsForKey(key).firstOrNull { it.access == access } ?: return false
        completeInstanceEntry(manager.join(player, session, worldClock.cycle, access.value))
        return true
    }

    // UNVERIFIED: both refusals' wording (no recording of the portal).
    private fun ProtectedAccess.mayOpenLair(): Boolean {
        if (player.isAnyIronman) return true
        val membership = friendChats.membershipOf(player)
        if (membership == null) {
            mes("You need to be in a chat-channel to enter a private lair.")
            return false
        }
        if (membership.rank < FriendChatRank.CAPTAIN) {
            mes(
                "Your chat-channel has no private lair open. Only a member ranked Captain or " +
                    "above can open one."
            )
            return false
        }
        return true
    }

    private suspend fun ProtectedAccess.openLair(portal: BoundLocInfo) {
        val access = player.lairAccess() ?: return
        val split = player.feeSplit(settingsRowData().fee)
        val result = manager.create(player, key, specFor(portal), access, worldClock.cycle)
        if (result is InstanceManager.Result.Created) reportPayment(split)
        completeInstanceEntry(result)
        if (result !is InstanceManager.Result.Created) return
        mes("<col=ef1020>$ITEMS_LOST</col>")
        mesbox("<col=7f0000>$ITEMS_LOST</col>")
    }

    // UNVERIFIED: that a player arrives north of the portal, inside and outside.
    private fun specFor(portal: BoundLocInfo): InstanceSpec {
        val spec = buildSpec()
        val area = spec.area as InstanceArea.CopyRegions
        return spec.copy(area = area.copy(exitCoord = portal.coords.translateZ(1)))
    }

    private fun ProtectedAccess.reportPayment(split: FeeSplit) {
        for ((source, coins) in
            listOf("inventory" to split.fromInventory, "bank" to split.fromBank)) {
            if (coins == 0) continue
            mes(
                "Payment has been taken from your $source: ${coins.formatAmount} x Coins",
                ChatType.Spam,
            )
        }
    }

    // UNVERIFIED: an ironman's own lair asks for no chat-channel (the news names none for them).
    private fun Player.lairAccess(): InstanceAccess? =
        if (isAnyIronman) {
            InstanceAccess.Private
        } else {
            friendChats.membershipOf(this)?.let { InstanceAccess.Code(it.channel) }
        }

    private fun queueEjections() {
        for (session in manager.sessionsForKey(key)) {
            playerList
                .filter { it.uuid in session.occupants && !it.belongsIn(session) }
                .filter { EJECT !in it.queueList }
                .forEach { it.strongQueue(EJECT, cycles = 1) }
        }
    }

    private fun Player.belongsIn(session: InstanceSession): Boolean =
        session.access == InstanceAccess.Private || session.access == lairAccess()

    private suspend fun ProtectedAccess.eject() {
        val session = manager.sessionForPlayer(player) ?: return
        if (session.key != key || player.belongsIn(session)) return
        defaultLeaveFlow()
        // UNVERIFIED: that they are told why, and how.
        mes("You are no longer in the chat-channel, so you leave its private lair.")
    }

    private companion object {
        private const val EJECT = "queue.corporeal_beast_eject"
        private const val ITEMS_LOST = "Any items you leave in here will be lost."

        private val LAIR =
            InstanceArea.copyRegions(
                regionIds = listOf(11844),
                level = 2,
                npcSpawns = listOf(InstanceNpc("npc.corp_beast", CoordGrid(2993, 4382, 2))),
            )
    }
}
