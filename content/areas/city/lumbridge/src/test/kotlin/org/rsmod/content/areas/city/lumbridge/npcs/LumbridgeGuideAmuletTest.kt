package org.rsmod.content.areas.city.lumbridge.npcs

import dev.openrune.ServerCacheManager
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.annotations.InternalApi
import org.rsmod.api.inv.storage.PlayerItemStorage
import org.rsmod.api.invtx.InvTransactionsScript
import org.rsmod.api.player.dialogue.align.TextAlignment
import org.rsmod.api.player.events.interact.NpcEvents
import org.rsmod.api.player.input.ResumePauseButtonInput
import org.rsmod.api.player.interact.NpcInteractions
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.protect.ProtectedAccessContextFactory
import org.rsmod.api.player.protect.clearPendingAction
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.coroutine.GameCoroutine
import org.rsmod.events.EventBus
import org.rsmod.game.cheat.CheatCommandMap
import org.rsmod.game.client.Client
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.InvVirtualStorageHolder
import org.rsmod.game.inv.Inventory
import org.rsmod.game.queue.EngineQueueCache
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.ScriptContext

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
class LumbridgeGuideAmuletTest {
    @Test
    fun `a lost amulet comes back once in its last colour`() {
        for ((colour, amulet) in AMULETS.withIndex()) {
            val f = Fixture(given = true, colour = colour)
            val before = f.totals()
            f.talk(MORE, LOST_AMULET, LEAVE)
            assertEquals(before + (amulet to 1), f.totals(), amulet)
            f.talk(MORE, LEAVE)
            assertEquals(before + (amulet to 1), f.totals(), amulet)
        }
    }

    @Test
    fun `a full inventory gets no amulet`() {
        val f = Fixture(given = true, freeSlots = 0)
        val before = f.totals()
        f.talk(MORE, LOST_AMULET)
        assertEquals(before, f.totals())
        assertTrue(f.output().contains("need to make space"), f.output())
    }

    @Test
    fun `an amulet still owned in any colour is not replaced`() {
        for (amulet in AMULETS) {
            for (place in listOf("inv.inv", "inv.worn", "inv.bank")) {
                val f = Fixture(given = true)
                checkNotNull(f.player.invMap[place])[1] = InvObj(amulet, 1)
                val before = f.totals()
                f.talk(MORE, LEAVE)
                assertEquals(before, f.totals(), "$amulet in $place")
                assertFalse(f.output().contains("I found it again"), "$amulet in $place")
            }
        }
    }

    @Test
    fun `a player never given the amulet gets none`() {
        val f = Fixture(given = false)
        val before = f.totals()
        f.talk(MORE, LEAVE)
        assertEquals(before, f.totals())
        assertFalse(f.output().contains("I found it again"), f.output())
    }

    @Test
    fun `a full inventory exchanges one locket for one amulet`() {
        for (lockets in 1..2) {
            val f = Fixture(given = false, freeSlots = 0, lockets = lockets)
            val before = f.totals()
            f.talk(LISTEN, GIVE)
            val left = if (lockets > 1) mapOf(LOCKET to lockets - 1) else emptyMap()
            assertEquals(before - LOCKET + left + (AMULETS[0] to 1), f.totals(), "$lockets")
        }
    }

    @Test
    fun `talking again after the exchange gives nothing more`() {
        val f = Fixture(given = false, lockets = 1)
        val before = f.totals()
        f.talk(LISTEN, GIVE)
        f.talk(MORE, LEAVE)
        assertEquals(before - LOCKET + (AMULETS[0] to 1), f.totals())
    }

    @Test
    fun `keeping the locket moves nothing`() {
        val f = Fixture(given = false, lockets = 1)
        val before = f.totals()
        f.talk(LISTEN, KEEP)
        f.talk(KEEP)
        assertEquals(before, f.totals())
    }

    @Test
    fun `a locket gone before the choice gives no amulet`() {
        val f = Fixture(given = false, lockets = 1)
        f.start()
        f.finish(listOf(LISTEN, GIVE)) { selection -> if (selection == 1) f.player.inv[0] = null }
        assertEquals(0, f.totals()[AMULETS[0]] ?: 0)
        assertEquals(0, f.player.vars["varbit.gotr_amulet_of_the_eye_obtained"])
    }

    private class Fixture(
        given: Boolean,
        colour: Int = 0,
        freeSlots: Int = 20,
        lockets: Int = 0,
    ) {
        private val events = EventBus()
        private val client = RecordingClient()
        private val coroutine = GameCoroutine("lumbridge-guide-amulet-test")
        private var result: Result<Unit>? = null
        private val context =
            ProtectedAccessContextFactory.empty()
                .copy(
                    getEventBus = { events },
                    getAlignment = { TextAlignment() },
                    getNpcInteractions = { NpcInteractions(events) },
                )

        @OptIn(InternalApi::class)
        val player =
            Player().apply {
                this.client = this@Fixture.client
                uuid = 794L
                observerUUID = 794L
                slotId = 1
                assignUid()
                coords = CoordGrid(3237, 3220, 0)
                currentMapClock = 100
                processedMapClock = 100
                inv = Inventory("inv.inv", 28)
                worn = Inventory("inv.worn", 14)
                invMap["inv.inv"] = inv
                invMap["inv.worn"] = worn
                invMap["inv.bank"] = Inventory("inv.bank", 28)
            }

        init {
            with(LumbridgeGuide()) {
                ScriptContext(events, CheatCommandMap(), EngineQueueCache()).startup()
            }
            for (slot in 0 until 28 - freeSlots) {
                player.inv[slot] = InvObj(if (slot < lockets) LOCKET else "obj.bronze_dagger", 1)
            }
            VarPlayerIntMapSetter.set(player, "varbit.lumbridge_guide_met", 1)
            VarPlayerIntMapSetter.set(player, "varbit.gotr_locket_opened", 1)
            VarPlayerIntMapSetter.set(
                player,
                "varbit.gotr_amulet_of_the_eye_obtained",
                if (given) 1 else 0,
            )
            VarPlayerIntMapSetter.set(player, "varbit.gotr_amulet_colour", colour)
        }

        fun talk(vararg options: Int) {
            start()
            finish(options.toList())
        }

        fun totals(): Map<String, Int> {
            val totals = mutableMapOf<String, Int>()
            for (obj in player.invMap.values.flatMap { it.filterNotNull() }) {
                val name = checkNotNull(ServerCacheManager.getItem(obj.id)).internalName
                totals.merge(name, obj.count, Int::plus)
            }
            return totals
        }

        private fun access() = ProtectedAccess(player, coroutine, context)

        fun start() {
            while (player.isDelayed) {
                player.currentMapClock++
                player.processedMapClock = player.currentMapClock
            }
            player.clearPendingAction(events)
            result = null
            player.activeCoroutine = coroutine
            val npc = Npc("npc.lumbridge_guide", player.coords.translateZ(1))
            val block: suspend () -> Unit = {
                assertTrue(events.publish(access(), NpcEvents.Op1(npc)))
            }
            block.startCoroutine(
                object : Continuation<Unit> {
                    override val context = EmptyCoroutineContext

                    override fun resumeWith(result: Result<Unit>) {
                        this@Fixture.result = result
                    }
                }
            )
            result?.getOrThrow()
        }

        fun finish(options: List<Int>, beforeSelection: (Int) -> Unit = {}) {
            val selections = options.withIndex().iterator()
            repeat(150) {
                if (coroutine.isIdle) {
                    assertFalse(selections.hasNext(), output())
                    return
                }
                advance(selections, beforeSelection)
            }
            fail<Unit>("Interaction did not finish: ${output()}")
        }

        private fun advance(options: Iterator<IndexedValue<Int>>, beforeSelection: (Int) -> Unit) {
            if (coroutine.isAwaiting(ResumePauseButtonInput::class)) {
                val component =
                    when {
                        player.ui.containsModal("interface.chatmenu") -> "component.chatmenu:options"
                        player.ui.containsModal("interface.objectbox") -> "component.objectbox:universe"
                        player.ui.containsModal("interface.objectbox_double") ->
                            "component.objectbox_double:pausebutton"
                        else ->
                            listOf("chat_left", "chat_right", "messagebox")
                                .firstOrNull { player.ui.containsModal("interface.$it") }
                                ?.let { "component.$it:continue" } ?: error("Unknown dialogue: ${output()}")
                    }
                val sub =
                    if (component == "component.chatmenu:options") {
                        val (index, option) = options.next()
                        beforeSelection(index)
                        option
                    } else {
                        -1
                    }
                coroutine.resumeWith(ResumePauseButtonInput(component, sub))
            } else {
                player.currentMapClock++
                player.processedMapClock = player.currentMapClock
                coroutine.advance()
            }
            result?.getOrThrow()
        }

        fun output() = client.messages.joinToString("\n").replace("<br>", " ")
    }

    private class RecordingClient : Client<Any, Any> {
        val messages = mutableListOf<Any>()

        override fun write(message: Any) {
            messages += message
        }

        override fun close() {}

        override fun read(player: Player) {}

        override fun flush() {}

        override fun flushHighPriority() {}

        override fun unregister(service: Any, player: Player) {}
    }

    companion object {
        private const val MORE = 5
        private const val LOST_AMULET = 3
        private const val LEAVE = 3
        private const val LISTEN = 1
        private const val GIVE = 1
        private const val KEEP = 2
        private const val LOCKET = "obj.gotr_tarnished_locket"
        private val AMULETS =
            listOf(
                "obj.gotr_amulet_of_the_eye",
                "obj.gotr_amulet_of_the_eye_red",
                "obj.gotr_amulet_of_the_eye_green",
                "obj.gotr_amulet_of_the_eye_blue",
            )

        private val restored = mutableListOf<() -> Unit>()

        @OptIn(InternalApi::class)
        @JvmStatic
        @BeforeAll
        fun cache() {
            ServerCacheManager.init(240).close()
            for ((owner, name) in
                listOf(
                    "org.rsmod.api.invtx.InvTransactionsScriptKt" to "cachedInventoryTransactions",
                    "org.rsmod.api.invtx.VirtualInvTransactionsKt" to "cachedPlayerItemStorage",
                )) {
                val field =
                    Class.forName(owner).getDeclaredField(name).apply { isAccessible = true }
                val old = field.get(null)
                restored += { field.set(null, old) }
            }
            val oldStorage = InvVirtualStorageHolder.instance
            restored += { InvVirtualStorageHolder.instance = oldStorage }
            with(InvTransactionsScript(PlayerItemStorage(emptySet()))) {
                ScriptContext(EventBus(), CheatCommandMap(), EngineQueueCache()).startup()
            }
        }

        @JvmStatic
        @AfterAll
        fun restore() {
            restored.asReversed().forEach { it() }
            restored.clear()
        }
    }
}
