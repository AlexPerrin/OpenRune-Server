package org.rsmod.api.net.rsprot.handlers

import dev.or2.central.worldlink.protocol.WorldOpcodes
import jakarta.inject.Inject
import net.rsprot.protocol.game.incoming.social.FriendListAdd
import org.rsmod.api.db.gateway.GameDbManager
import org.rsmod.api.db.gateway.model.GameDbResult
import org.rsmod.api.db.gateway.model.fold
import org.rsmod.api.net.central.CentralSocialResult
import org.rsmod.api.net.central.CentralSocialService
import org.rsmod.api.net.central.OpenRuneCentralWorldLink
import org.rsmod.api.net.central.WorldLinkFrameSpecs
import org.rsmod.api.net.central.writeCentralFriendOffline
import org.rsmod.api.net.friendchat.FriendChats
import org.rsmod.api.player.output.ChatType
import org.rsmod.api.player.output.mes
import org.rsmod.api.social.writeSocialMessage
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList

class FriendListAddHandler
@Inject
constructor(
    private val playerList: PlayerList,
    private val db: GameDbManager,
    private val social: CentralSocialService,
    private val friendChats: FriendChats,
) : MessageHandler<FriendListAdd> {
    override fun handle(player: Player, message: FriendListAdd) {
        val uid = player.uid
        val requestedName = message.name
        val characterId = player.characterId

        if (characterId <= 0) {
            player.writeSocialMessage("Social is not available right now.")
            return
        }

        val add = social.beginFriendAdd(characterId, requestedName)

        db.request(
            request = {
                social.addFriend(characterId = characterId, name = requestedName).fold(
                    onOk = { GameDbResult.Ok(it to addedFriend(it, characterId, add)) },
                    onErr = { it },
                )
            },
            response = { result ->
                add.answer()
                val current = uid.resolve(playerList) ?: return@request

                result.fold(
                    onOk = { (socialResult, friend) ->
                        when (socialResult) {
                            CentralSocialResult.Ok -> {
                                friendChats.socialChanged(current, notify = false)
                                current.mes(
                                    "Changes will take effect on your friends channel in the next 60 seconds.",
                                    ChatType.FriendNotification,
                                )
                                if (friend != null) {
                                    current.writeCentralFriendOffline(
                                        friend.displayName,
                                        friend.previousDisplayName,
                                    )
                                } else {
                                    current.writeSocialMessage(
                                        "Unable to refresh social list right now."
                                    )
                                }
                            }

                            CentralSocialResult.Ignored -> Unit

                            is CentralSocialResult.Failed -> {
                                if (socialResult.reason == WorldOpcodes.SOCIAL_FAIL_USER_NOT_FOUND) {
                                    current.mes(
                                        "Unable to add friend - unknown player.",
                                        ChatType.FriendNotification,
                                    )
                                } else {
                                    current.writeSocialMessage(socialResult.message)
                                }
                            }
                        }
                    },
                    onErr = {
                        current.writeSocialMessage("Unable to add player right now.")
                    },
                )
            },
        )
    }

    private fun addedFriend(
        result: CentralSocialResult,
        characterId: Int,
        add: OpenRuneCentralWorldLink.PendingFriendAdd,
    ): WorldLinkFrameSpecs.CentralSocialFriend? {
        if (result != CentralSocialResult.Ok) {
            return null
        }
        val sync = social.socialSnapshot(characterId = characterId).fold({ it }, { null })
        return (sync as? OpenRuneCentralWorldLink.CentralSocialSnapshotResult.Ok)
            ?.snapshot
            ?.friends
            ?.firstOrNull { add.matches(it.displayName, it.previousDisplayName) }
    }
}
