package org.rsmod.content.bosses.corporealbeast

import com.google.inject.AbstractModule
import io.mockk.every
import io.mockk.mockk
import jakarta.inject.Inject
import kotlin.reflect.KClass
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.instances.InstanceManager
import org.rsmod.api.net.friendchat.FriendChatMembership
import org.rsmod.api.net.friendchat.FriendChats
import org.rsmod.api.player.input.ResumePauseButtonInput
import org.rsmod.api.player.ironman.PlayerGamemode
import org.rsmod.api.player.ironman.setGamemode
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript

@Execution(ExecutionMode.SAME_THREAD)
class CorporealBeastPortalTest {
    @Test
    fun GameTestState.`a member enters the channel's open lair for nothing`() = runPortalTest {
        val captain = visitor(CAPTAIN)
        val member = visitor(rank = -1)
        val stranger = visitor(rank = 7, channel = "other")
        open(captain)

        enter(member)
        assertEquals(lairOf(captain), lairOf(member))
        assertEquals(FULL, coins(member))

        enter(stranger)
        assertNull(lairOf(stranger))
        pay(stranger)
        assertNotNull(lairOf(stranger))
        assertEquals(listOf(FULL - FEE, FULL - FEE), listOf(coins(captain), coins(stranger)))
        assertEquals(2, manager.sessionsForKey(KEY).size)
    }

    @Test
    fun GameTestState.`nobody below captain opens a lair`() = runPortalTest {
        val lieutenant = visitor(CAPTAIN - 1)
        enter(lieutenant)
        assertNull(lieutenant.activeCoroutine)
        assertNothingHappened(lieutenant)
    }

    @Test
    fun GameTestState.`of two captains who pay in one tick one pays`() = runPortalTest {
        val first = visitor(CAPTAIN)
        val second = visitor(CAPTAIN)
        enter(first)
        enter(second)
        pay(first)
        pay(second)

        assertNotNull(lairOf(first))
        assertEquals(lairOf(first), lairOf(second))
        assertEquals(FULL - FEE, coins(first))
        assertEquals(FULL, coins(second))
    }

    @Test
    fun GameTestState.`a captain who is none any more when they pay keeps the coins`() =
        runPortalTest {
            val demoted = visitor(CAPTAIN)
            enter(demoted)
            seats[demoted] = FriendChatMembership(CHANNEL, CAPTAIN - 1)
            pay(demoted)
            assertNothingHappened(demoted)

            val kicked = visitor(CAPTAIN)
            enter(kicked)
            seats.remove(kicked)
            pay(kicked)
            assertNothingHappened(kicked)
        }

    @Test
    fun GameTestState.`coins gone while asked to pay open nothing`() = runPortalTest {
        val captain = visitor(CAPTAIN)
        enter(captain)
        captain.inv[0] = InvObj(COINS, FEE - 1)
        pay(captain)
        assertNull(lairOf(captain))
        assertEquals(FEE - 1, coins(captain))
        assertEquals(0, manager.sessionsForKey(KEY).size)
    }

    @Test
    fun GameTestState.`inventory and bank together pay the price once`() = runPortalTest {
        val captain = visitor(CAPTAIN)
        captain.inv[0] = InvObj(COINS, 1)
        captain.invMap.getOrPut(BANK)[0] = InvObj(COINS, FEE)
        open(captain)
        assertNotNull(lairOf(captain))
        assertEquals(0, captain.inv.count(COINS))
        assertEquals(1, captain.invMap.getOrPut(BANK).count(COINS))
    }

    @Test
    fun GameTestState.`who is out of the channel is out of its lair, gone with the last`() =
        runPortalTest {
            val captain = visitor(CAPTAIN)
            val member = visitor(rank = 0)
            open(captain)
            enter(member)
            val lair = checkNotNull(lairOf(captain))

            seats.remove(captain)
            scope.advance(3)
            assertNull(lairOf(captain))
            assertEquals(OUTSIDE, captain.coords)
            assertEquals(lair, lairOf(member))

            seats[member] = FriendChatMembership("other", CAPTAIN)
            scope.advance(3)
            assertNull(lairOf(member))
            assertEquals(OUTSIDE, member.coords)
            assertNull(manager.sessionForId(lair.id))
            assertEquals(listOf(FULL - FEE, FULL), listOf(coins(captain), coins(member)))
        }

    @Test
    fun GameTestState.`an ironman pays for a lair nobody shares`() = runPortalTest {
        val captain = visitor(CAPTAIN)
        open(captain)
        val ironman = visitor(CAPTAIN)
        ironman.setGamemode(PlayerGamemode.IRONMAN)
        enter(ironman)
        assertNull(lairOf(ironman))
        pay(ironman)
        scope.advance(3)
        assertNotNull(lairOf(ironman))
        assertEquals(FULL - FEE, coins(ironman))

        val member = visitor(rank = 0)
        enter(member)
        assertEquals(lairOf(captain), lairOf(member))
        seats.remove(ironman)
        scope.advance(3)
        assertNotNull(lairOf(ironman))
    }

    private fun GameTestState.runPortalTest(body: Fixture.() -> Unit) {
        val seats = HashMap<Player, FriendChatMembership>()
        val channels = mockk<FriendChats>(relaxed = true)
        every { channels.membershipOf(any()) } answers { seats[firstArg()] }
        val module =
            object : AbstractModule() {
                override fun configure() {
                    bind(FriendChats::class.java).toInstance(channels)
                }
            }
        runInjectedGameTest(
            Deps::class,
            module,
            script("org.rsmod.api.instances.hook.InstanceCreateScript"),
            script("org.rsmod.api.instances.hook.InstanceTickScript"),
            CorporealBeastPortal::class,
        ) { deps ->
            val portal = placeMapLoc(PORTAL, "loc.corp_privateportal")
            Fixture(this, deps.manager, portal, seats).body()
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun script(name: String): KClass<out PluginScript> =
        Class.forName(name).kotlin as KClass<out PluginScript>

    private class Deps @Inject constructor(val manager: InstanceManager)

    private class Fixture(
        val scope: GameTestScope,
        val manager: InstanceManager,
        private val portal: BoundLocInfo,
        val seats: HashMap<Player, FriendChatMembership>,
    ) {
        fun visitor(rank: Int, channel: String = CHANNEL): Player {
            val player = scope.registerPlayer(OUTSIDE)
            player.inv.fillNulls()
            player.inv[0] = InvObj(COINS, FULL)
            seats[player] = FriendChatMembership(channel, rank)
            return player
        }

        fun enter(player: Player) {
            with(scope) { player.opLoc1(portal) }
            scope.advance(3)
        }

        fun pay(player: Player) {
            val input = ResumePauseButtonInput("component.chatmenu:options", 1)
            checkNotNull(player.activeCoroutine).resumeWith(input)
        }

        fun open(player: Player) {
            enter(player)
            pay(player)
        }

        fun lairOf(player: Player) = manager.sessionForPlayer(player)

        fun coins(player: Player): Int = player.inv.count(COINS)

        fun assertNothingHappened(player: Player) {
            assertNull(lairOf(player))
            assertEquals(FULL, coins(player))
            assertEquals(OUTSIDE, player.coords)
            assertEquals(0, manager.sessionsForKey(KEY).size)
        }
    }

    private companion object {
        private const val KEY = "corporeal_beast"
        private const val CHANNEL = "captain"
        private const val CAPTAIN = 5
        private const val COINS = "obj.coins"
        private const val BANK = "inv.bank"
        private const val FEE = 200_000
        private const val FULL = 450_000
        private val PORTAL = CoordGrid(2966, 4379, 2)
        private val OUTSIDE = CoordGrid(2966, 4380, 2)
    }
}
