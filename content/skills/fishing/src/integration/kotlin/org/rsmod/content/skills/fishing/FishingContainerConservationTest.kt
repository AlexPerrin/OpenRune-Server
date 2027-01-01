package org.rsmod.content.skills.fishing

import com.google.inject.AbstractModule
import com.google.inject.multibindings.Multibinder
import dev.openrune.ServerCacheManager
import dev.openrune.definition.type.widget.IfEvent
import dev.openrune.types.ItemServerType
import dev.openrune.types.aconverted.interf.IfButtonOp
import dev.openrune.util.Wearpos
import org.junit.jupiter.api.Test
import org.rsmod.api.attr.AttributeKey
import org.rsmod.api.invtx.invAdd
import org.rsmod.api.player.events.interact.HeldObjEvents
import org.rsmod.api.player.ui.ifSetEvents
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.interfaces.bank.BankHook
import org.rsmod.content.interfaces.bank.openBank
import org.rsmod.content.interfaces.bank.scripts.BankInvScript
import org.rsmod.content.skills.fishing.scripts.FishBarrelScript
import org.rsmod.content.skills.fishing.scripts.TackleBoxScript
import org.rsmod.events.EventBus
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory

class FishingContainerConservationTest {
    @Test
    fun GameTestState.`28 sharks into 27 free slots leave one in the barrel`() =
        runGameTest(FishBarrelScript::class) {
            seedBarrel(28)
            player.clearInv()
            player.inv[0] = InvObj(BARREL, 1)

            emptyIntoInventory()

            assertEquals(27, player.inv.count(SHARK))
            assertEquals(1, stored())
        }

    @Test
    fun GameTestState.`repeated empty actions conserve every shark`() =
        runGameTest(FishBarrelScript::class) {
            seedBarrel(28)
            player.clearInv()
            player.inv[0] = InvObj(BARREL, 1)

            emptyIntoInventory()
            emptyIntoInventory()
            assertEquals(27, player.inv.count(SHARK))
            assertEquals(1, stored())

            for (slot in 1..27) player.inv[slot] = null
            emptyIntoInventory()

            assertEquals(1, player.inv.count(SHARK))
            assertEquals(0, stored())
        }

    @Test
    fun GameTestState.`with a full inventory an aerial fish fills an open barrel once, then is refused`() =
        runGameTest(FishBarrelScript::class) {
            seedBarrel(27)
            for (slot in player.inv.indices) player.inv[slot] = InvObj(HARPOON, 1)
            player.inv[0] = InvObj(BARREL, 1)

            assertTrue(player.invAdd(player.inv, EEL).success)
            assertTrue(player.invAdd(player.inv, EEL).failure)

            assertEquals(27, stored())
            assertEquals(1, storedOf(EEL))
            assertEquals(0, player.inv.count(EEL))
        }

    @Test
    fun GameTestState.`an aerial fish enters an open barrel and stays outside a full one`() =
        runGameTest(FishBarrelScript::class) {
            seedBarrel(27)
            player.clearInv()
            player.inv[0] = InvObj(BARREL, 1)

            repeat(2) { assertTrue(player.invAdd(player.inv, EEL).success) }

            assertEquals(1, storedOf(EEL))
            assertEquals(1, player.inv.count(EEL))
        }

    @Test
    fun GameTestState.`incoming fish fill a worn open sack barrel once and then stop at a full inventory`() =
        runGameTest(FishBarrelScript::class) {
            seedBarrel(27)
            fillInvAndWear(SACK_OPEN)

            assertTrue(player.invAdd(player.inv, SHARK).success)
            assertEquals(28, stored())
            assertTrue(player.invAdd(player.inv, SHARK).failure)

            assertEquals(28, stored())
            assertEquals(0, player.inv.count(SHARK))
        }

    @Test
    fun GameTestState.`fish past the space of the barrel and the inventory are refused whole`() =
        runGameTest(FishBarrelScript::class) {
            seedBarrel(27)
            fillInvAndWear(SACK_OPEN)
            player.inv[0] = null

            assertTrue(player.invAdd(player.inv, SHARK, 3).failure)
            assertEquals(27, stored())
            assertEquals(0, player.inv.count(SHARK))

            assertTrue(player.invAdd(player.inv, SHARK, 2).success)
            assertEquals(28, stored())
            assertEquals(1, player.inv.count(SHARK))
        }

    @Test
    fun GameTestState.`a worn closed sack barrel and a stackable fish leave the barrel as it is`() =
        runGameTest(FishBarrelScript::class) {
            seedBarrel(1)
            player.clearInv()
            player.worn[Wearpos.Back.slot] = InvObj(SACK_CLOSED, 1)
            assertTrue(player.invAdd(player.inv, SHARK).success)

            player.worn[Wearpos.Back.slot] = InvObj(SACK_OPEN, 1)
            assertTrue(player.invAdd(player.inv, MINNOW, 10).success)

            assertEquals(1, stored())
            assertEquals(0, storedOf(MINNOW))
            assertEquals(1, player.inv.count(SHARK))
            assertEquals(10, player.inv.count(MINNOW))
        }

    @Test
    fun GameTestState.`fill past the space of the barrel leaves the rest and a fish it refuses in the inventory`() =
        runGameTest(FishBarrelScript::class) {
            seedBarrel(26)
            player.clearInv()
            player.inv[0] = InvObj(BARREL, 1)
            player.inv[1] = InvObj(HARPOONFISH, 1)
            for (slot in 2..4) player.inv[slot] = InvObj(MANTA_RAY, 1)

            player.withProtectedAccess {
                opHeld1(0)
                opHeld1(0)
            }
            advance()

            assertEquals(26, stored())
            assertEquals(2, storedOf(MANTA_RAY))
            assertEquals(1, player.inv.count(MANTA_RAY))
            assertEquals(0, storedOf(HARPOONFISH))
            assertEquals(1, player.inv.count(HARPOONFISH))
        }

    @Test
    fun GameTestState.`a full bank keeps the barrel contents`() =
        bankTest {
            seedBarrel(10)
            val bank = fullBank()

            emptyIntoBank()

            assertEquals(10, stored())
            assertEquals(0, bank.count(SHARK))
        }

    @Test
    fun GameTestState.`a bank stack overflow keeps the remainder in the barrel`() =
        bankTest {
            seedBarrel(10)
            val bank = smallBank(tabMain = 1)
            bank[0] = InvObj(SHARK, Int.MAX_VALUE - 4)

            emptyIntoBank()

            assertEquals(Int.MAX_VALUE, bank.count(SHARK))
            assertEquals(6, stored())
        }

    @Test
    fun GameTestState.`a bank with room takes the whole barrel`() =
        bankTest {
            seedBarrel(10)
            val bank = smallBank(tabMain = 0)

            emptyIntoBank()
            assertEquals(1, player.vars["varbit.bank_tab_main"])
            emptyIntoBank()

            assertEquals(10, bank.count(SHARK))
            assertEquals(0, stored())
            assertEquals(1, player.vars["varbit.bank_tab_main"])
        }

    @Test
    fun GameTestState.`a later fish type still stacks after an earlier one cannot be banked`() =
        bankTest {
            seedBarrel(10)
            player.clearInv()
            player.inv[0] = InvObj(BARREL, 1)
            for (slot in 1..3) player.inv[slot] = InvObj(TUNA, 1)
            player.withProtectedAccess { opHeld1(0) }
            advance()
            check(stored() == 10 && storedOf(TUNA) == 3) { "Barrel not seeded with sharks then tuna." }
            player.setVarBit("varbit.bank_capacity", 1)
            player.setVarBit("varbit.bank_tab_main", 1)
            val bank = player.invMap.getOrPut("inv.bank")
            bank[0] = InvObj(TUNA, 10)

            emptyIntoBank()

            assertEquals(13, bank.count(TUNA))
            assertEquals(0, bank.count(SHARK))
            assertEquals(10, stored())
            assertEquals(0, storedOf(TUNA))
        }

    @Test
    fun GameTestState.`the empty containers button leaves in the barrel what a full bank refuses`() =
        bankTest {
            seedBarrel(10)
            val bank = fullBank()

            pressEmptyContainers(times = 2)

            assertEquals(10, stored())
            assertEquals(0, bank.count(SHARK))
            assertEquals(BANK_CAPACITY, bank.occupiedSpace())
        }

    @Test
    fun GameTestState.`the empty containers button fills a bank stack up to its limit and no further`() =
        bankTest {
            seedBarrel(10)
            val bank = smallBank(tabMain = 1)
            bank[0] = InvObj(SHARK, Int.MAX_VALUE - 9)

            pressEmptyContainers(times = 2)
            assertEquals(Int.MAX_VALUE, bank.count(SHARK))
            assertEquals(1, stored())

            bank[0] = InvObj(SHARK, Int.MAX_VALUE - 1)
            pressEmptyContainers(times = 2)
            assertEquals(Int.MAX_VALUE, bank.count(SHARK))
            assertEquals(0, stored())
        }

    @Test
    fun GameTestState.`a held and a worn barrel of one store bank it once into the selected tab`() =
        bankTest {
            seedBarrel(10)
            val bank = smallBank(tabMain = 1)
            bank[0] = InvObj(HARPOON, 1)
            bank[1] = InvObj(POT, 1)
            player.setVarBit("varbit.bank_tab_1", 1)
            player.setVarBit("varbit.bank_currenttab", 1)
            player.worn[Wearpos.Back.slot] = InvObj("obj.fish_sack_barrel_open", 1)

            pressEmptyContainers(times = 2)

            assertEquals(InvObj(HARPOON, 1), bank[0])
            assertEquals(InvObj(SHARK, 10), bank[1])
            assertEquals(InvObj(POT, 1), bank[2])
            assertEquals(3, bank.occupiedSpace())
            assertEquals(2, player.vars["varbit.bank_tab_1"])
            assertEquals(1, player.vars["varbit.bank_tab_main"])
            assertEquals(0, stored())
        }

    @Test
    fun GameTestState.`empty into a full inventory moves nothing`() =
        runGameTest(TackleBoxScript::class) {
            openBox(freeSlots = 0)
            box[0] = InvObj(BAIT, 50)
            box[1] = InvObj(HARPOON, 1)

            repeat(2) { press(EMPTY) }

            assertEquals(50, box.count(BAIT))
            assertEquals(1, box.count(HARPOON))
            assertEquals(0, player.inv.count(BAIT))
            assertEquals(0, player.inv.count(HARPOON))
        }

    @Test
    fun GameTestState.`empty into a partly full inventory conserves every item`() =
        runGameTest(TackleBoxScript::class) {
            openBox(freeSlots = 1)
            box[0] = InvObj(HARPOON, 1)
            box[1] = InvObj(ROD, 1)
            box[2] = InvObj(POT, 1)
            box[3] = InvObj(BAIT, 50)

            repeat(2) { press(EMPTY) }

            for ((name, total) in mapOf(HARPOON to 1, ROD to 1, POT to 1, BAIT to 50)) {
                assertEquals(total.toLong(), combined(name))
            }
            assertTrue(player.inv.isFull())
        }

    @Test
    fun GameTestState.`empty into a full inventory still merges a stack behind a blocked item`() =
        runGameTest(TackleBoxScript::class) {
            openBox(freeSlots = 0)
            player.inv[1] = InvObj(BAIT, 10)
            box[0] = InvObj(HARPOON, 1)
            box[1] = InvObj(BAIT, 50)

            repeat(2) { press(EMPTY) }

            assertEquals(60, player.inv.count(BAIT))
            assertEquals(0, box.count(BAIT))
            assertEquals(1, box.count(HARPOON))
            assertEquals(0, player.inv.count(HARPOON))
        }

    @Test
    fun GameTestState.`empty returns old fish chunks when inventory space becomes available`() =
        runGameTest(TackleBoxScript::class) {
            openBox(freeSlots = 0)
            val chunks = "obj.fish_chunks"
            box[0] = InvObj(chunks, 5)

            press(EMPTY)

            assertEquals(5, box.count(chunks))
            assertEquals(0, player.inv.count(chunks))

            player.inv[1] = null
            repeat(2) { press(EMPTY) }

            assertEquals(0, box.count(chunks))
            assertEquals(5, player.inv.count(chunks))
        }

    @Test
    fun GameTestState.`fill moves supported items into a box with room`() =
        runGameTest(TackleBoxScript::class) {
            openBox(freeSlots = 27)
            player.inv[1] = InvObj(ROD, 1)
            player.inv[2] = InvObj(BAIT, 20)
            val offcuts = "obj.brut_fish_cuts"
            player.inv[3] = InvObj(offcuts, 3)

            press(FILL)

            assertEquals(1, box.count(ROD))
            assertEquals(20, box.count(BAIT))
            assertEquals(3, box.count(offcuts))
            assertEquals(0, player.inv.count(ROD) + player.inv.count(BAIT) + player.inv.count(offcuts))
        }

    @Test
    fun GameTestState.`fill refuses a new kind past the distinct limit but stacks an existing one`() =
        runGameTest(TackleBoxScript::class) {
            openBox(freeSlots = 27)
            check(box.size > DISTINCT_LIMIT) { "Tackle box smaller than its distinct limit." }
            box[0] = InvObj(FEATHER, 5)
            fillerTypes(DISTINCT_LIMIT - 1).forEachIndexed { i, type -> box[i + 1] = InvObj(type, 1) }
            player.inv[1] = InvObj(FEATHER, 7)
            player.inv[2] = InvObj(BAIT, 100)

            repeat(2) { press(FILL) }

            assertEquals(12, box.count(FEATHER))
            assertEquals(0, player.inv.count(FEATHER))
            assertEquals(0, box.count(BAIT))
            assertEquals(100, player.inv.count(BAIT))
        }

    @Test
    fun GameTestState.`fill past a full stack conserves the overflow`() =
        runGameTest(TackleBoxScript::class) {
            openBox(freeSlots = 27)
            box[0] = InvObj(BAIT, Int.MAX_VALUE - 5)
            player.inv[1] = InvObj(BAIT, 10)

            repeat(2) { press(FILL) }

            assertEquals(Int.MAX_VALUE, box.count(BAIT))
            assertEquals(5, player.inv.count(BAIT))
        }

    private fun GameTestScope.seedBarrel(count: Int) {
        var remaining = count
        while (remaining > 0) {
            val round = minOf(remaining, 27)
            player.clearInv()
            player.inv[0] = InvObj(BARREL, 1)
            for (slot in 1..round) player.inv[slot] = InvObj(SHARK, 1)
            player.withProtectedAccess { opHeld1(0) }
            advance()
            remaining -= round
        }
        check(stored() == count) { "Barrel seeded with ${stored()} instead of $count." }
    }

    private fun GameTestScope.fillInvAndWear(barrel: String) {
        for (slot in player.inv.indices) player.inv[slot] = InvObj(HARPOON, 1)
        player.worn[Wearpos.Back.slot] = InvObj(barrel, 1)
    }

    private fun GameTestScope.stored(): Int =
        player.attr.getOrPut(BARREL_ATTR) { mutableMapOf() }[SHARK] ?: 0

    private fun GameTestScope.storedOf(name: String): Int =
        player.attr.getOrPut(BARREL_ATTR) { mutableMapOf() }[name] ?: 0

    private fun GameTestScope.fullBank(): Inventory {
        val bank = player.invMap.getOrPut("inv.bank")
        check(bank.size > BANK_CAPACITY) { "Bank has no physical slots beyond the logical capacity." }
        player.setVarBit("varbit.bank_capacity", BANK_CAPACITY)
        player.setVarBit("varbit.bank_tab_main", BANK_CAPACITY)
        fillerTypes(BANK_CAPACITY).forEachIndexed { i, type -> bank[i] = InvObj(type, 1) }
        return bank
    }

    private fun GameTestScope.smallBank(tabMain: Int): Inventory {
        player.setVarBit("varbit.bank_capacity", BANK_CAPACITY)
        player.setVarBit("varbit.bank_tab_main", tabMain)
        return player.invMap.getOrPut("inv.bank")
    }

    private fun GameTestScope.fillerTypes(count: Int): List<ItemServerType> {
        val types =
            findObjType { it.internalName != SHARK && it.internalName !in SUPPORTED && !it.isCert }
                .take(count)
                .toList()
        check(types.size == count) { "Cache has too few obj types for $count fillers." }
        return types
    }

    private fun GameTestScope.emptyIntoInventory() {
        val barrel = checkNotNull(player.inv[0])
        val type = checkNotNull(ServerCacheManager.getItem(barrel.id))
        // The cache exposes no op4; this tests only the existing consumer.
        player.withProtectedAccess { publish(HeldObjEvents.Op4(0, barrel, type, inv)) }
        advance()
    }

    private fun GameTestState.bankTest(body: GameTestScope.() -> Unit) =
        runInjectedGameTest(
            EventBus::class,
            object : AbstractModule() {
                override fun configure() {
                    Multibinder.newSetBinder(binder(), BankHook::class.java)
                }
            },
            FishBarrelScript::class,
            BankInvScript::class,
        ) {
            body()
        }

    private fun GameTestScope.emptyIntoBank() {
        player.inv[0] = InvObj(BARREL, 1)
        player.openBank(eventBus)
        player.ifSetEvents("component.bankside:items", player.inv.indices, IfEvent.Op9)
        val items = ServerCacheManager.fromComponent("component.bankside:items")
        repeat(2) { player.ifButton(items, comsub = 0, op = IfButtonOp.Op9) }
        advance()
    }

    private fun GameTestScope.pressEmptyContainers(times: Int) {
        player.openBank(eventBus)
        val button = ServerCacheManager.fromComponent("component.bankmain:depositcontainers")
        repeat(times) { player.ifButton(button) }
        advance()
    }

    private val GameTestScope.box: Inventory
        get() = player.invMap.getOrPut("inv.tackle_box")

    private fun GameTestScope.openBox(freeSlots: Int) {
        player.clearAllInvs()
        player.inv[0] = InvObj("obj.tackle_box", 1)
        val junk = firstObjType { !it.isStackable && !it.isCert && it.internalName !in SUPPORTED }
        for (slot in 1 until 28 - freeSlots) player.inv[slot] = InvObj(junk, 1)
        player.withProtectedAccess { opHeld1(0) }
        advance()
    }

    private fun GameTestScope.press(component: String) {
        player.ifButton(ServerCacheManager.fromComponent(component))
        advance()
    }

    private fun GameTestScope.combined(name: String): Long =
        player.inv.count(name).toLong() + box.count(name).toLong()

    private companion object {
        const val BARREL = "obj.fish_barrel_open"
        const val SACK_OPEN = "obj.fish_sack_barrel_open"
        const val SACK_CLOSED = "obj.fish_sack_barrel_closed"
        const val MINNOW = "obj.minnow"
        const val SHARK = "obj.raw_shark"
        const val MANTA_RAY = "obj.raw_mantaray"
        const val HARPOONFISH = "obj.tempoross_raw_harpoonfish"
        const val TUNA = "obj.raw_tuna"
        const val EEL = "obj.aerial_fishing_mottled_eel"
        const val BAIT = "obj.fishing_bait"
        const val FEATHER = "obj.feather"
        const val HARPOON = "obj.harpoon"
        const val ROD = "obj.fishing_rod"
        const val POT = "obj.lobster_pot"
        const val DISTINCT_LIMIT = 35
        const val BANK_CAPACITY = 5
        const val FILL = "component.tackle_box_main:fill"
        const val EMPTY = "component.tackle_box_main:empty"
        val SUPPORTED = setOf(BAIT, FEATHER, HARPOON, ROD, POT)
        val BARREL_ATTR = AttributeKey<MutableMap<String, Int>>(persistenceKey = "fish_barrel")
    }
}
