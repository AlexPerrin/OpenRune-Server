package org.rsmod.content.interfaces.grandexchange

import dev.openrune.ServerCacheManager
import dev.openrune.definition.type.widget.IfEvent
import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import jakarta.inject.Inject
import org.rsmod.api.market.MarketPrices
import org.rsmod.api.player.output.objExamine
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.game.entity.Player

class TradeHistory
@Inject
constructor(private val book: OfferBook, private val marketPrices: MarketPrices) {
    fun ProtectedAccess.show() {
        ifOpenMainModal("interface.ge_history")
        runClientScript(INIT.asRSCM(RSCMType.CLIENTSCRIPT))
        val addLine = ADD_LINE.asRSCM(RSCMType.CLIENTSCRIPT)
        for ((line, shown) in lines(player).withIndex()) {
            val (trade, type) = shown
            val sold = if (trade.sell) 1 else 0
            runClientScript(addLine, line, type.id, sold, trade.count, trade.gold, trade.fee)
        }
        runClientScript(FINISH.asRSCM(RSCMType.CLIENTSCRIPT))
        ifSetEvents("component.ge_history:list", 0..LAST_LINE, IfEvent.Op1, IfEvent.Op10)
    }

    fun at(player: Player, comsub: Int): Pair<Trade, ItemServerType>? =
        lines(player).getOrNull(comsub / LINE_SIZE)

    fun ProtectedAccess.examine(trade: Trade, type: ItemServerType) {
        player.objExamine(type, trade.count, marketPrices[type] ?: 0)
    }

    private fun lines(player: Player): List<Pair<Trade, ItemServerType>> =
        book[player].trades.mapNotNull { trade ->
            val id = RSCM.getRSCMOrNull(trade.obj, RSCMType.OBJ)
            id?.let(ServerCacheManager::getItem)?.let { trade to it }
        }

    private companion object {
        private const val LINE_SIZE = 6
        private const val LAST_LINE = (OfferAccount.TRADE_COUNT - 1) * LINE_SIZE

        private const val INIT = "clientscript.[clientscript,ge_history_init]"
        private const val ADD_LINE = "clientscript.[clientscript,ge_history_addline]"
        private const val FINISH = "clientscript.[clientscript,ge_history_finish]"
    }
}
