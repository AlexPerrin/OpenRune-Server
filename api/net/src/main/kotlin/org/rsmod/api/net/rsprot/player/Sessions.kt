package org.rsmod.api.net.rsprot.player

import com.github.michaelbull.logging.InlineLogger
import net.rsprot.protocol.api.Session
import org.rsmod.events.UnboundEvent
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.player.PlayerEvent

data class SessionStart(override val player: Player, val session: Session<Player>) :
    UnboundEvent, PlayerEvent

data class SessionReconnect(val player: Player, val session: Session<Player>) : UnboundEvent

private val logger = InlineLogger()

fun disconnectionHook(player: Player, session: Session<Player>): Runnable = Runnable {
    logger.info { "Game session lost: user='${player.username}' channel=${session.ctx.channel()}" }
    player.clientDisconnected.set(true)
}
