package org.rsmod.api.net.rsprot.provider

import com.github.michaelbull.logging.InlineLogger
import io.netty.channel.ChannelHandlerContext
import java.io.IOException
import net.rsprot.protocol.api.ChannelExceptionHandler
import net.rsprot.protocol.api.IncomingGameMessageConsumerExceptionHandler
import net.rsprot.protocol.api.Session
import net.rsprot.protocol.api.handlers.ExceptionHandlers
import net.rsprot.protocol.message.IncomingGameMessage
import org.rsmod.game.entity.Player

object ExceptionHandlersProvider {
    private val logger = InlineLogger()

    fun provide(): ExceptionHandlers<Player> {
        val channelHandler = ChannelExceptionHandler { ctx: ChannelHandlerContext, cause: Throwable ->
            if (cause is IOException) {
                logger.debug(cause) { "Connection lost: ${ctx.channel()}" }
            } else {
                logger.error(cause) { "Closing ${ctx.channel()}: ${cause.message}" }
            }
        }
        val messageHandler =
            IncomingGameMessageConsumerExceptionHandler {
                _: Session<Player>,
                _: IncomingGameMessage,
                throwable: Throwable ->
                throw throwable
            }
        return ExceptionHandlers(channelHandler, messageHandler)
    }
}
