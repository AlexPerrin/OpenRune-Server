package org.rsmod.content.other.greegrees

import dev.openrune.ServerCacheManager
import dev.openrune.util.Wearpos
import io.mockk.mockk
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.annotations.InternalApi
import org.rsmod.api.inv.storage.PlayerItemStorage
import org.rsmod.api.invtx.InvTransactionsScript
import org.rsmod.api.player.dialogue.align.TextAlignment
import org.rsmod.api.player.input.ResumePauseButtonInput
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.protect.ProtectedAccessContextFactory
import org.rsmod.api.registry.obj.ObjRegistry
import org.rsmod.api.registry.zone.ZoneUpdateMap
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.coroutine.GameCoroutine
import org.rsmod.events.EventBus
import org.rsmod.game.MapClock
import org.rsmod.game.cheat.CheatCommandMap
import org.rsmod.game.client.Client
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.game.queue.EngineQueueCache
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.ScriptContext

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
class GreegreeWrenchTest {
    private val f = Fixture()

    @Test
    fun `a greegree wrenched from the hand twice is one greegree`() {
        repeat(2) { f.wrench() }
        assertEquals(listOf(0, 1, 0), f.totals())
    }

    @Test
    fun `a full inventory drops the wrenched greegree once`() {
        repeat(f.player.inv.size) { f.player.inv[it] = InvObj("obj.spade", 1) }
        repeat(2) { f.wrench() }
        assertEquals(listOf(0, 0, 1), f.totals())
        assertEquals(f.player.inv.size, f.player.inv.count("obj.spade"))
    }

    private class Fixture {
        private val events = EventBus()
        private val registry = ObjRegistry(ZoneUpdateMap())
        private val coroutine = GameCoroutine("greegree-wrench-test")
        private val script =
            GreegreeScript(Greegrees(events), mockk(), ObjRepository(MapClock(100), registry), events, mockk())
        private val context =
            ProtectedAccessContextFactory.empty()
                .copy(getEventBus = { events }, getAlignment = { TextAlignment() })

        @OptIn(InternalApi::class)
        val player =
            Player().apply {
                this.client = SilentClient()
                uuid = 795L
                observerUUID = 795L
                slotId = 1
                assignUid()
                coords = CoordGrid(3222, 3218, 0)
                currentMapClock = 100
                processedMapClock = 100
                inv = Inventory("inv.inv", 28)
                worn = Inventory("inv.worn", 14)
                invMap["inv.inv"] = inv
                invMap["inv.worn"] = worn
                worn[Wearpos.RightHand.slot] = InvObj(GREEGREE, 1)
            }

        fun totals(): List<Int> =
            listOf(
                player.worn.count(GREEGREE),
                player.inv.count(GREEGREE),
                registry.findAll(player.coords).filter { it.type == InvObj(GREEGREE, 1).id }.sumOf { it.count },
            )

        fun wrench() {
            var outcome: Result<Unit>? = null
            player.activeCoroutine = coroutine
            val access = ProtectedAccess(player, coroutine, context)
            val body: suspend () -> Unit = { with(script) { access.wrench() } }
            body.startCoroutine(
                object : Continuation<Unit> {
                    override val context = EmptyCoroutineContext

                    override fun resumeWith(result: Result<Unit>) {
                        outcome = result
                    }
                }
            )
            if (coroutine.isAwaiting(ResumePauseButtonInput::class)) {
                coroutine.resumeWith(ResumePauseButtonInput("component.messagebox:continue", -1))
            }
            checkNotNull(outcome).getOrThrow()
        }
    }

    private class SilentClient : Client<Any, Any> {
        override fun write(message: Any) {}

        override fun close() {}

        override fun read(player: Player) {}

        override fun flush() {}

        override fun flushHighPriority() {}

        override fun unregister(service: Any, player: Player) {}
    }

    companion object {
        private const val GREEGREE = "obj.mm_monkey_greegree_for_normal_monkey"

        @JvmStatic
        @BeforeAll
        fun cache() {
            ServerCacheManager.init(240).close()
            with(InvTransactionsScript(PlayerItemStorage(emptySet()))) {
                ScriptContext(EventBus(), CheatCommandMap(), EngineQueueCache()).startup()
            }
        }
    }
}
