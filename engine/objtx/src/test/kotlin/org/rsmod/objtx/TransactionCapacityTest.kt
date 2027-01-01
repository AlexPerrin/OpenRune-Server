package org.rsmod.objtx

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

private typealias Inv = TransactionInventory<TransactionObj>

class TransactionCapacityTest {
    @ParameterizedTest
    @ValueSource(booleans = [true, false])
    fun `no capacity refuses an obj as full and one place takes it`(stackable: Boolean) {
        val obj = TransactionObj(id = 1, count = 1)
        val moves =
            listOf<Transaction<TransactionObj>.(Inv, Inv, Int) -> Unit>(
                { _, bank, places ->
                    insert {
                        into = bank
                        this.obj = obj.id
                        strictCount = 1
                        capacity = places
                    }
                },
                { held, bank, places ->
                    transfer {
                        from = held
                        into = bank
                        fromSlot = 0
                        intoCapacity = places
                    }
                },
                { held, bank, places ->
                    transfer {
                        from = held
                        into = bank
                        fromSlot = 0
                        intoCapacity = places
                        strict = false
                    }
                },
                { held, bank, places ->
                    dump {
                        from = held
                        into = bank
                        intoCapacity = places
                    }
                },
            )

        for (move in moves) {
            val transaction = Transaction<TransactionObj>(input = { it }, output = { it })
            transaction.stackableLookup = if (stackable) setOf(obj.id) else emptySet()
            val held = transaction.register(inventory(obj, null))
            val bank = transaction.register(inventory(null, null))

            val refused =
                assertThrows(TransactionCancellation::class.java) {
                    transaction.move(held, bank, 0)
                }
            assertEquals(TransactionResult.NotEnoughSpace, refused.err)
            assertArrayEquals(arrayOf(obj, null), held.image)
            assertArrayEquals(arrayOf<TransactionObj?>(null, null), bank.image)

            transaction.move(held, bank, 1)
            assertArrayEquals(arrayOf(obj, null), bank.image)
        }
    }

    private fun inventory(vararg slots: TransactionObj?): Inv {
        val objs = arrayOf(*slots)
        return TransactionInventory(
            TransactionInventory.NormalStack,
            output = objs,
            image = objs.copyOf(),
        )
    }
}
