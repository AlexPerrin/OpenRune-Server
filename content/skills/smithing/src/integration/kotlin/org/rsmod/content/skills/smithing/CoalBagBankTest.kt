package org.rsmod.content.skills.smithing

import com.google.inject.AbstractModule
import com.google.inject.multibindings.Multibinder
import dev.openrune.ServerCacheManager
import dev.openrune.definition.type.widget.IfEvent
import dev.openrune.types.aconverted.interf.IfButtonOp
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.player.ui.ifSetEvents
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.interfaces.bank.BankHook
import org.rsmod.content.interfaces.bank.openBank
import org.rsmod.content.interfaces.bank.scripts.BankInvScript
import org.rsmod.content.skills.smithing.coalbag.CoalBagScript
import org.rsmod.events.EventBus
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory

@Execution(ExecutionMode.SAME_THREAD)
class CoalBagBankTest {
    @Test
    fun GameTestState.`the bag takes its capacity out of the bank and puts it back with a full inventory`() =
        bankTest {
            val bank = openBankWith(coal = 100)

            click(times = 1)
            assertEquals(27, stored())
            assertEquals(73, bank.count(COAL))

            click(times = 2)
            assertEquals(27, stored())
            assertEquals(73, bank.count(COAL))

            click(times = 1)
            assertEquals(0, stored())
            assertEquals(100, bank.count(COAL))
            assertEquals(27, player.inv.count(SPADE))
            assertEquals(1, player.inv.count(BAG))
        }

    @Test
    fun GameTestState.`a bank with less coal gives all of it once and keeps its placeholder`() =
        bankTest {
            val bank = openBankWith(coal = 21)
            player.setVarBit("varbit.bank_leaveplaceholders", 1)

            click(times = 1)

            assertEquals(21, stored())
            assertEquals(0, bank.count(COAL))
            assertEquals(1, bank.count("obj.placeholder_coal"))
            assertEquals(1, player.vars["varbit.bank_tab_main"])

            click(times = 1)
            assertEquals(0, stored())
            assertEquals(InvObj(COAL, 21), bank[0])
        }

    @Test
    fun GameTestState.`a bank without coal fills nothing`() =
        bankTest {
            val bank = openBankWith(coal = 0)

            click(times = 2)

            assertEquals(0, stored())
            assertEquals(0, bank.occupiedSpace())
        }

    @Test
    fun GameTestState.`a bank stack at its limit leaves the rest in the bag`() =
        bankTest {
            val bank = openBankWith(coal = Int.MAX_VALUE - 4)
            player.setVarBit(STORED, 10)

            click(times = 2)
            assertEquals(Int.MAX_VALUE, bank.count(COAL))
            assertEquals(6, stored())
        }

    private fun GameTestState.bankTest(body: GameTestScope.() -> Unit) =
        runInjectedGameTest(
            EventBus::class,
            object : AbstractModule() {
                override fun configure() {
                    Multibinder.newSetBinder(binder(), BankHook::class.java)
                }
            },
            CoalBagScript::class,
            BankInvScript::class,
        ) {
            body()
        }

    private fun GameTestScope.openBankWith(coal: Int): Inventory {
        player.clearAllInvs()
        for (slot in 1..27) player.inv[slot] = InvObj(SPADE, 1)
        player.inv[0] = InvObj(BAG, 1)
        val bank = player.invMap.getOrPut("inv.bank")
        player.setVarBit("varbit.bank_capacity", 5)
        player.setVarBit("varbit.bank_tab_main", if (coal > 0) 1 else 0)
        if (coal > 0) bank[0] = InvObj(COAL, coal)
        player.openBank(eventBus)
        return bank
    }

    private fun GameTestScope.click(times: Int) {
        player.ifSetEvents("component.bankside:items", player.inv.indices, IfEvent.Op9)
        val items = ServerCacheManager.fromComponent("component.bankside:items")
        repeat(times) { player.ifButton(items, comsub = 0, op = IfButtonOp.Op9) }
        advance()
    }

    private fun GameTestScope.stored(): Int = player.vars[STORED]

    private companion object {
        const val COAL = "obj.coal"
        const val BAG = "obj.coal_bag"
        const val SPADE = "obj.spade"
        const val STORED = "varbit.coal_bag_storage_count"
    }
}
