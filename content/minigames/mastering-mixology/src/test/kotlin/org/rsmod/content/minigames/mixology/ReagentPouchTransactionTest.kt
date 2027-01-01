package org.rsmod.content.minigames.mixology

import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.annotations.InternalApi
import org.rsmod.api.inv.storage.PlayerItemStorage
import org.rsmod.api.invtx.InvTransactionsScript
import org.rsmod.api.invtx.invAdd
import org.rsmod.api.invtx.invDel
import org.rsmod.events.EventBus
import org.rsmod.game.cheat.CheatCommandMap
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.queue.EngineQueueCache
import org.rsmod.plugin.scripts.ScriptContext

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
@OptIn(InternalApi::class)
class ReagentPouchTransactionTest : MixologyTransactionTestBase() {
    private fun playerWithPouch(): Player =
        newPlayer().apply {
            inv.owner = this
            invMap[ReagentPouch.INV] = inventory(ReagentPouch.INV, 32)
        }

    private fun Player.total(obj: String): Int = inv.count(obj) + reagentPouch().count(obj)

    @Test
    fun `fill moves secondaries into the pouch without losing any`() {
        val player = playerWithPouch()
        player.inv[0] = InvObj(NEWT, 1)
        player.inv[1] = InvObj(NEWT, 1)
        player.inv[2] = InvObj(SNAPE, 1)
        assertTrue(player.fillReagentPouch())
        assertEquals(0, player.inv.count(NEWT))
        assertEquals(2, player.reagentPouch().count(NEWT))
        assertEquals(1, player.reagentPouch().count(SNAPE))
    }

    @Test
    fun `fill stops at the capacity and keeps the rest in the inventory`() {
        val player = playerWithPouch()
        for (slot in 0 until 28) player.inv[slot] = InvObj(NEWT, 1)
        assertTrue(player.fillReagentPouch())
        assertEquals(ReagentPouch.CAPACITY, player.reagentPouch().count(NEWT))
        assertEquals(28 - ReagentPouch.CAPACITY, player.inv.count(NEWT))
        assertFalse(player.fillReagentPouch())
        assertEquals(28, player.total(NEWT))
    }

    @Test
    fun `fill ignores items that are not storable`() {
        val player = playerWithPouch()
        player.inv[0] = InvObj("obj.spade", 1)
        assertFalse(player.fillReagentPouch())
        assertEquals(1, player.inv.count("obj.spade"))
    }

    @Test
    fun `empty returns everything and leaves the pouch empty`() {
        val player = playerWithPouch()
        player.inv[0] = InvObj(NEWT, 1)
        player.inv[1] = InvObj(SNAPE, 1)
        player.fillReagentPouch()
        assertTrue(player.emptyReagentPouchInto(player.inv))
        assertEquals(1, player.inv.count(NEWT))
        assertEquals(1, player.inv.count(SNAPE))
        assertEquals(0, player.reagentPouch().count(NEWT))
        assertEquals(0, player.reagentPouch().count(SNAPE))
    }

    @Test
    fun `empty with no room rolls the failing item back and loses nothing`() {
        val player = playerWithPouch()
        player.inv[0] = InvObj(NEWT, 1)
        player.fillReagentPouch()
        player.fillWith("obj.spade")
        assertFalse(player.emptyReagentPouchInto(player.inv))
        assertEquals(1, player.reagentPouch().count(NEWT))
        assertEquals(0, player.inv.count(NEWT))
        assertEquals(28, player.inv.count("obj.spade"))
    }

    private fun withPouchStorage(nearBank: Boolean, block: () -> Unit) {
        val banks = mockk<BankProximity> { every { isNear(any()) } returns nearBank }
        install(PlayerItemStorage(setOf(ReagentPouchStorageHook(banks))))
        try {
            block()
        } finally {
            install(PlayerItemStorage(emptySet()))
        }
    }

    private fun install(storage: PlayerItemStorage) {
        with(InvTransactionsScript(storage)) {
            ScriptContext(EventBus(), CheatCommandMap(), EngineQueueCache()).startup()
        }
    }

    @Test
    fun `an open pouch near a bank is spent before the held secondary`() {
        val player = playerWithPouch()
        player.inv[0] = InvObj(ReagentPouch.OPEN, 1)
        player.inv[1] = InvObj(SNAPE, 1)
        player.reagentPouch()[0] = InvObj(SNAPE, 5)
        withPouchStorage(nearBank = true) {
            assertEquals(6, player.inv.count(SNAPE))
            assertTrue(player.invDel(player.inv, SNAPE, 3).success)
        }
        assertEquals(1, player.inv.physicalCount(SNAPE))
        assertEquals(2, player.reagentPouch().count(SNAPE))
    }

    @Test
    fun `an open pouch away from a bank is not counted or spent`() {
        val player = playerWithPouch()
        player.inv[0] = InvObj(ReagentPouch.OPEN, 1)
        player.inv[1] = InvObj(SNAPE, 1)
        player.reagentPouch()[0] = InvObj(SNAPE, 5)
        withPouchStorage(nearBank = false) {
            assertEquals(1, player.inv.count(SNAPE))
            assertFalse(player.invDel(player.inv, SNAPE, 2).success)
        }
        assertEquals(1, player.inv.physicalCount(SNAPE))
        assertEquals(5, player.reagentPouch().count(SNAPE))
    }

    @Test
    fun `a closed pouch near a bank is not counted`() {
        val player = playerWithPouch()
        player.inv[0] = InvObj(ReagentPouch.CLOSED, 1)
        player.reagentPouch()[0] = InvObj(SNAPE, 5)
        withPouchStorage(nearBank = true) {
            assertEquals(0, player.inv.count(SNAPE))
        }
    }

    @Test
    fun `an open pouch collects secondaries anywhere until it is full`() {
        val player = playerWithPouch()
        player.inv[0] = InvObj(ReagentPouch.OPEN, 1)
        player.reagentPouch()[0] = InvObj(SNAPE, ReagentPouch.CAPACITY - 1)
        withPouchStorage(nearBank = false) {
            assertTrue(player.invAdd(player.inv, SNAPE, 1).success)
            assertTrue(player.invAdd(player.inv, SNAPE, 1).success)
        }
        assertEquals(ReagentPouch.CAPACITY, player.reagentPouch().count(SNAPE))
        assertEquals(1, player.inv.physicalCount(SNAPE))
    }

    @Test
    fun `collecting more than fits takes nothing`() {
        val player = playerWithPouch()
        player.reagentPouch()[0] = InvObj(SNAPE, ReagentPouch.CAPACITY - 1)
        assertEquals(0, player.collectIntoReagentPouch(SNAPE, 2))
        assertEquals(ReagentPouch.CAPACITY - 1, player.reagentPouch().count(SNAPE))
    }

    @Test
    fun `emptying to the bank keeps what the bank refuses in the pouch`() {
        val player = playerWithPouch()
        player.reagentPouch()[0] = InvObj(NEWT, 3)
        player.reagentPouch()[1] = InvObj(SNAPE, 2)
        val banked = mutableMapOf<String, Int>()
        repeat(2) {
            player.emptyReagentPouchToBank { obj, count ->
                val taken = if (obj == SNAPE) minOf(count, 1 - (banked[obj] ?: 0)) else count
                banked.merge(obj, taken, Int::plus)
                taken
            }
        }
        assertEquals(mapOf(NEWT to 3, SNAPE to 1), banked)
        assertEquals(0, player.reagentPouch().count(NEWT))
        assertEquals(1, player.reagentPouch().count(SNAPE))
    }

    private companion object {
        const val NEWT = "obj.eye_of_newt"
        const val SNAPE = "obj.snape_grass"
    }
}
