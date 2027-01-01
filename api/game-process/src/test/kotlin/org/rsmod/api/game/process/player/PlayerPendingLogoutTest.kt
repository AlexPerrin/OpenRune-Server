package org.rsmod.api.game.process.player

import dev.openrune.ServerCacheManager
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.api.utils.logging.GameExceptionHandler
import org.rsmod.events.EventBus
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.game.entity.util.ShuffledPlayerList

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
class PlayerPendingLogoutTest {
    private val playerList = PlayerList()
    private val exceptionHandler = mockk<GameExceptionHandler>(relaxed = true)
    private val logoutProcessor = mockk<PlayerLogoutProcessor>(relaxed = true)
    private val process =
        PlayerLogoutProcess(
            eventBus = EventBus(),
            playerList = ShuffledPlayerList(playerList),
            accountRegistry = mockk(relaxed = true),
            exceptionHandler = exceptionHandler,
            logoutProcessor = logoutProcessor,
            engineQueues = mockk(relaxed = true),
        )
    private val player =
        Player().apply {
            currentMapClock = 1000
            queue("queue.herblore_clean", 5)
        }

    init {
        playerList[1] = player
    }

    @Test
    fun `a client lost while a logout waits does not stall it`() {
        player.manualLogout = true
        process.process()
        player.clientDisconnected.set(true)
        assertLogsOutOnceTheQueueIsEmpty()
    }

    @Test
    fun `a kick while a logout waits does not stall it`() {
        player.manualLogout = true
        process.process()
        player.forceDisconnect = true
        assertLogsOutOnceTheQueueIsEmpty()
    }

    @Test
    fun `a kick on the tick of the logout button does not stall the logout`() {
        player.manualLogout = true
        player.forceDisconnect = true
        assertLogsOutOnceTheQueueIsEmpty()
    }

    private fun assertLogsOutOnceTheQueueIsEmpty() {
        repeat(20) { process.process() }
        verify(exactly = 0) { exceptionHandler.handle(any(), any()) }
        assertTrue(player.pendingLogout)
        assertFalse(player.loggingOut)

        player.queueList.iterator()?.apply {
            next()
            remove()
            cleanUp()
        }
        process.process()

        assertFalse(player.pendingLogout)
        assertTrue(player.loggingOut)
        assertTrue(player.closeClient)
        verify(exactly = 1) { logoutProcessor.process(player) }
    }

    private companion object {
        @JvmStatic
        @BeforeAll
        fun cache() {
            ServerCacheManager.init(242).close()
        }
    }
}
