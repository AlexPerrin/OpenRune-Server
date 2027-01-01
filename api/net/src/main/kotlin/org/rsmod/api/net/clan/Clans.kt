package org.rsmod.api.net.clan

import com.github.michaelbull.logging.InlineLogger
import jakarta.inject.Inject
import jakarta.inject.Singleton
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import net.rsprot.protocol.game.outgoing.clan.ClanChannelDelta
import net.rsprot.protocol.game.outgoing.clan.ClanChannelFull
import net.rsprot.protocol.game.outgoing.clan.ClanSettingsDelta
import net.rsprot.protocol.game.outgoing.clan.ClanSettingsFull
import net.rsprot.protocol.game.outgoing.clan.MessageClanChannel
import net.rsprot.protocol.game.outgoing.clan.MessageClanChannelSystem
import net.rsprot.protocol.game.outgoing.clan.VarClanDisable
import org.rsmod.api.db.gateway.GameDbManager
import org.rsmod.api.db.gateway.model.GameDbResult
import org.rsmod.api.db.gateway.model.isOk
import org.rsmod.api.player.output.ChatType
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.server.config.ServerConfig
import org.rsmod.events.EventBus
import org.rsmod.events.UnboundEvent
import org.rsmod.game.entity.Player

private const val CLAN_TYPE = 0
private const val MAX_MEMBERS = 500
private const val LAST_SEEN_RUNEDAY_BASE = 6880
private const val LAST_SEEN_END_BIT = 12
private const val HOME_WORLD_SETTING = 6
private const val OWNER_ACTIVE_DAY_SETTING = 8
private const val OWNER_INACTIVE_DAYS = 90
private const val RESIGN_MILLIS = 7L * 24 * 60 * 60 * 1000
private const val RENAME_COOLDOWN_MINUTES = 7 * 24 * 60
private const val LOGIN_SETTINGS_CYCLE = 5
private const val LOGIN_AFFINITY_CYCLE = 6
private const val LOGIN_LAST_SEEN_CYCLE = 7
private const val LOGIN_CHANNEL_CYCLE = 9
private const val AFFINITY_VARBIT = "varbit.clan_affinitystatus"
private const val GUEST_AFFINITY_VARBIT = "varbit.clan_guest_affinitystatus"
private const val HOME_WORLD_VARBIT = "varbit.clan_transmit_homeworld"
private const val CHANNEL_LEFT_VARBIT = "varbit.clan_channel_left"
private const val DISABLE_LAST_SEEN_VARBIT = "varbit.clan_disable_lastseen"
private const val NO_CLAN = 1
private const val LOADED = 3
private const val TALK_HINT = "To talk in your clan's channel, start each line of chat with // or /c."
private val RUNEDAY_EPOCH: LocalDate = LocalDate.of(2002, 2, 27)

public data class ClanFounderAccept(val player: Player, val leader: Player) : UnboundEvent

public data class ClanAccessChanged(val player: Player) : UnboundEvent

public fun runeDay(): Int = ChronoUnit.DAYS.between(RUNEDAY_EPOCH, LocalDate.now()).toInt()

private fun currentMinute(): Int = (System.currentTimeMillis() / 60_000).toInt()

private class ClanLogin(var clan: Clan? = null, var loaded: Boolean = false, var cycle: Int = 0)

@Singleton
public class Clans
@Inject
constructor(
    private val db: GameDbManager,
    private val config: ServerConfig,
    private val eventBus: EventBus,
) {
    private val logger = InlineLogger()
    private val loaded = HashMap<Int, Clan>()
    private val clanOf = HashMap<Player, Clan>()
    private val sessions = HashSet<Player>()
    private val logins = HashMap<Player, ClanLogin>()
    private val founderInvites = HashMap<Player, Player>()
    private val founding = HashSet<Player>()
    private val memberInvites = HashMap<Player, Player>()
    private var messageCounter = 0

    init {
        db.request(
            request = { connection -> GameDbResult.Ok(ClanStore.createTables(connection)) },
            response = { if (!it.isOk()) logger.error { "Could not create the clan tables: $it" } },
        )
    }

    public fun clanOf(player: Player): Clan? = clanOf[player]

    public fun onlineMember(clan: Clan, characterId: Int): Player? =
        clan.online.firstOrNull { it.characterId == characterId }

    public fun isLoggedIn(player: Player): Boolean = player in sessions

    public fun inviteMember(invitee: Player, recruiter: Player) {
        memberInvites[invitee] = recruiter
    }

    public fun takeMemberInvite(invitee: Player, recruiter: Player): Boolean =
        memberInvites.remove(invitee, recruiter)

    public fun isFounding(player: Player): Boolean = player in founding

    public fun setFounding(player: Player, founder: Boolean) {
        if (founder) founding += player else founding -= player
    }

    public fun inviteFounder(invitee: Player, leader: Player) {
        founderInvites[invitee] = leader
    }

    public fun acceptFounderInvite(player: Player, target: Player): Boolean {
        if (founderInvites[player] != target) {
            return false
        }
        founderInvites.remove(player)
        eventBus.publish(ClanFounderAccept(player, target))
        return true
    }

    public fun login(player: Player) {
        sessions += player
        for (varbit in listOf(AFFINITY_VARBIT, GUEST_AFFINITY_VARBIT, HOME_WORLD_VARBIT)) {
            VarPlayerIntMapSetter.set(player, varbit, 0)
        }
        player.client.write(VarClanDisable)
        logins[player] = ClanLogin()
        player.softTimer("timer.clan_login", 1)
        val characterId = player.characterId
        val online = loaded.keys.toSet()
        db.request(
            request = { connection ->
                ClanStore.deleteResigned(connection, System.currentTimeMillis(), online)
                val clanId = ClanStore.clanIdOf(connection, characterId)
                val clan = clanId?.let { ClanStore.load(connection, it) }
                GameDbResult.Ok(clan)
            },
            response = { result ->
                val login = logins[player] ?: return@request
                if (!result.isOk()) {
                    logger.error { "Could not load the clan of $player: $result" }
                    logins -= player
                    return@request
                }
                login.clan = result.value?.let { loaded.getOrPut(it.id) { it } }
                login.loaded = true
            },
        )
    }

    public fun loginCycle(player: Player) {
        val login = logins[player]
        if (login == null) {
            player.clearSoftTimer("timer.clan_login")
            return
        }
        if (!login.loaded && login.cycle == LOGIN_SETTINGS_CYCLE - 1) {
            return
        }
        when (++login.cycle) {
            LOGIN_SETTINGS_CYCLE -> {
                login.clan?.takeIf { clanOf[player] == null }?.let { enter(player, it) }
            }
            LOGIN_AFFINITY_CYCLE -> {
                VarPlayerIntMapSetter.set(player, GUEST_AFFINITY_VARBIT, NO_CLAN)
                sendAffinity(player)
            }
            LOGIN_LAST_SEEN_CYCLE -> clanOf[player]?.let { updateLastSeen(player, it) }
            LOGIN_CHANNEL_CYCLE -> {
                logins -= player
                player.clearSoftTimer("timer.clan_login")
                clanOf[player]?.let { rejoinChannel(player, it) }
            }
        }
    }

    private fun attach(player: Player, clan: Clan) {
        enter(player, clan)
        sendAffinity(player)
        updateLastSeen(player, clan)
        rejoinChannel(player, clan)
    }

    private fun enter(player: Player, clan: Clan) {
        if (clan.memberOf(player) == null) {
            return
        }
        clan.online += player
        clanOf[player] = clan
        sendSettingsFull(player, clan)
        eventBus.publish(ClanAccessChanged(player))
    }

    private fun sendAffinity(player: Player) {
        val clan = clanOf[player]
        VarPlayerIntMapSetter.set(player, AFFINITY_VARBIT, if (clan == null) NO_CLAN else LOADED)
        VarPlayerIntMapSetter.set(player, HOME_WORLD_VARBIT, clan?.intSettings?.get(HOME_WORLD_SETTING) ?: 0)
    }

    private fun updateLastSeen(player: Player, clan: Clan) {
        applyResignation(clan)
        val member = clan.memberOf(player) ?: return
        val today = runeDay()
        val seen = player.vars[DISABLE_LAST_SEEN_VARBIT] == 0
        if (member.name != player.displayName || seen) {
            member.name = player.displayName
            if (seen) member.lastSeenDay = today
            saveMember(clan, member)
        }
        if (seen) {
            val slot = clan.members.indexOf(member)
            val updates =
                mutableListOf<ClanSettingsDelta.Update>(
                    ClanSettingsDelta.SetMemberExtraInfoUpdate(
                        slot,
                        today - LAST_SEEN_RUNEDAY_BASE,
                        0,
                        LAST_SEEN_END_BIT,
                    )
                )
            if (member.rank == ClanRank.OWNER) {
                clan.intSettings[OWNER_ACTIVE_DAY_SETTING] = today
                saveSetting(clan, OWNER_ACTIVE_DAY_SETTING)
                updates += ClanSettingsDelta.SetIntSettingUpdate(OWNER_ACTIVE_DAY_SETTING, today)
            }
            settingsDelta(clan, updates)
        }
        if (member.rank == ClanRank.OWNER) {
            clan.intSettings[Clan.OWNER_ACTIVE_DAY_KEY] = today
            saveSetting(clan, Clan.OWNER_ACTIVE_DAY_KEY)
        }
    }

    private fun rejoinChannel(player: Player, clan: Clan) {
        if (player.vars[CHANNEL_LEFT_VARBIT] == 0) {
            joinChannel(player, clan)
        }
    }

    public fun logout(player: Player) {
        sessions -= player
        founderInvites.remove(player)
        founderInvites.values.removeIf { it == player }
        founding -= player
        memberInvites.remove(player)
        memberInvites.values.removeIf { it == player }
        val pending = logins.remove(player)?.clan
        val clan = clanOf.remove(player)
        if (clan != null) {
            removeFromChannel(player, clan)
            clan.online -= player
        }
        (clan ?: pending)?.let { unloadIfUnused(it) }
    }

    private fun unloadIfUnused(clan: Clan) {
        if (clan.online.isEmpty() && logins.values.none { it.clan === clan }) {
            loaded.remove(clan.id)
        }
    }

    public fun toggleChannel(player: Player) {
        val clan = clanOf[player] ?: return
        if (player in clan.channel) {
            leaveChannel(player, clan, explicit = true)
        } else {
            VarPlayerIntMapSetter.set(player, CHANNEL_LEFT_VARBIT, 0)
            joinChannel(player, clan)
        }
    }

    private fun joinChannel(player: Player, clan: Clan) {
        if (player in clan.channel) {
            return
        }
        val add = ClanChannelDelta.AddUserEvent(player.displayName, config.world, clan.rankOf(player))
        channelDelta(clan, listOf(add))
        clan.channel += player
        player.client.write(ClanChannelFull(CLAN_TYPE, channelJoinUpdate(clan)))
        player.softTimer("timer.clan_channel_hint", 1)
    }

    public fun channelHint(player: Player) {
        player.clearSoftTimer("timer.clan_channel_hint")
        if (clanOf[player]?.channel?.contains(player) == true) {
            player.mes(TALK_HINT, ChatType.ClanMessage)
        }
    }

    private fun leaveChannel(player: Player, clan: Clan, explicit: Boolean) {
        if (player !in clan.channel) {
            return
        }
        if (explicit) {
            VarPlayerIntMapSetter.set(player, CHANNEL_LEFT_VARBIT, 1)
            player.mes("You have left the channel.", ChatType.ClanMessage)
        }
        player.client.write(ClanChannelFull(CLAN_TYPE, ClanChannelFull.LeaveUpdate))
        removeFromChannel(player, clan)
    }

    private fun removeFromChannel(player: Player, clan: Clan) {
        val slot = clan.channel.indexOf(player)
        if (slot != -1) {
            clan.channel.removeAt(slot)
            channelDelta(clan, listOf(ClanChannelDelta.DeleteUserEvent(slot)))
        }
    }

    public fun message(player: Player, text: String) {
        val clan = clanOf[player] ?: return
        if (player !in clan.channel) {
            return
        }
        if (clan.rankOf(player) < clan.talkRank()) {
            player.mes("You do not have the required rank to talk in the clan's channel.", ChatType.ClanMessage)
            return
        }
        val message =
            MessageClanChannel(
                CLAN_TYPE,
                player.displayName,
                config.world,
                nextMessageCounter(),
                player.modLevel.clientCode,
                text,
            )
        clan.channel.forEach { it.client.write(message) }
    }

    public fun systemMessage(clan: Clan, text: String) {
        val message = MessageClanChannelSystem(CLAN_TYPE, config.world, nextMessageCounter(), text)
        clan.channel.forEach { it.client.write(message) }
    }

    public fun setRank(clan: Clan, slot: Int, rank: Int) {
        val member = clan.members.getOrNull(slot) ?: return
        if (member.rank == rank) {
            return
        }
        member.rank = rank
        saveMember(clan, member)
        val online = clan.channel.indexOfFirst { it.characterId == member.characterId }
        if (online != -1) {
            val user = clan.channel[online]
            val update =
                ClanChannelDelta.UpdateUserDetailsV2Event(online, user.displayName, rank, config.world)
            channelDelta(clan, listOf(update))
        }
        settingsDelta(clan, listOf(ClanSettingsDelta.SetMemberRankUpdate(slot, rank)))
        clan.online.firstOrNull { it.characterId == member.characterId }?.let {
            eventBus.publish(ClanAccessChanged(it))
        }
    }

    public fun addMember(clan: Clan, player: Player, rank: Int): Boolean {
        if (clan.members.size >= MAX_MEMBERS || clan.memberOf(player) != null) {
            return false
        }
        val member =
            ClanMember(
                characterId = player.characterId,
                name = player.displayName,
                rank = rank,
                joinRuneDay = runeDay(),
                joinedAt = System.currentTimeMillis(),
            )
        clan.members += member
        saveMember(clan, member)
        settingsDelta(clan, listOf(ClanSettingsDelta.AddMemberV2Update(member.name, member.joinRuneDay)))
        attach(player, clan)
        return true
    }

    public fun removeMember(clan: Clan, slot: Int) {
        val member = clan.members.getOrNull(slot) ?: return
        val player = clan.online.firstOrNull { it.characterId == member.characterId }
        if (player != null) {
            leaveChannel(player, clan, explicit = false)
            clan.online -= player
            clanOf.remove(player)
            player.client.write(ClanSettingsFull(CLAN_TYPE, ClanSettingsFull.LeaveUpdate))
            VarPlayerIntMapSetter.set(player, AFFINITY_VARBIT, NO_CLAN)
            VarPlayerIntMapSetter.set(player, CHANNEL_LEFT_VARBIT, 0)
            VarPlayerIntMapSetter.set(player, HOME_WORLD_VARBIT, 0)
            eventBus.publish(ClanAccessChanged(player))
        }
        clan.members.removeAt(slot)
        val clanId = clan.id
        val characterId = member.characterId
        if (clan.members.isEmpty()) {
            loaded.remove(clanId)
            db.request(
                request = { connection -> GameDbResult.Ok(ClanStore.deleteClan(connection, clanId)) },
                response = { logError(it) },
            )
            return
        }
        db.request(
            request = { connection -> GameDbResult.Ok(ClanStore.deleteMember(connection, characterId)) },
            response = { logError(it) },
        )
        settingsDelta(clan, listOf(ClanSettingsDelta.DeleteMemberUpdate(slot)))
    }

    public fun setIntSetting(clan: Clan, setting: Int, value: Int) {
        clan.intSettings[setting] = value
        saveSetting(clan, setting)
        settingsDelta(clan, listOf(ClanSettingsDelta.SetIntSettingUpdate(setting, value)))
        if (setting == HOME_WORLD_SETTING) {
            clan.online.forEach { VarPlayerIntMapSetter.set(it, HOME_WORLD_VARBIT, value) }
        }
        clan.online.toList().forEach { eventBus.publish(ClanAccessChanged(it)) }
    }

    public fun setBaseSettings(clan: Clan, talkRank: Int, kickRank: Int, allowUnaffined: Boolean) {
        clan.intSettings[Clan.TALK_RANK_KEY] = talkRank
        clan.intSettings[Clan.KICK_RANK_KEY] = kickRank
        clan.intSettings[Clan.ALLOW_UNAFFINED_KEY] = if (allowUnaffined) 1 else 0
        listOf(Clan.TALK_RANK_KEY, Clan.KICK_RANK_KEY, Clan.ALLOW_UNAFFINED_KEY).forEach {
            saveSetting(clan, it)
        }
        settingsDelta(
            clan,
            listOf(ClanSettingsDelta.BaseSettingsUpdate(allowUnaffined, talkRank, kickRank, 0, 0)),
        )
        channelDelta(
            clan,
            listOf(ClanChannelDelta.UpdateBaseSettingsEvent(clan.name, talkRank, kickRank)),
        )
    }

    public fun resign(clan: Clan) {
        setResignation(clan, System.currentTimeMillis() + RESIGN_MILLIS)
    }

    public fun cancelResignation(clan: Clan) {
        setResignation(clan, 0)
    }

    public fun replacementOwner(clan: Clan): ClanMember? =
        clan.members
            .filter { it.rank != ClanRank.OWNER }
            .sortedWith(compareByDescending<ClanMember> { it.rank }.thenBy { it.joinedAt })
            .firstOrNull()

    private fun applyResignation(clan: Clan) {
        val owner = clan.owner ?: return
        val ownerActiveDay = clan.intSettings[Clan.OWNER_ACTIVE_DAY_KEY] ?: runeDay()
        val inactive = runeDay() - ownerActiveDay >= OWNER_INACTIVE_DAYS
        val resigned = clan.resignAt in 1..System.currentTimeMillis()
        if (!inactive && !resigned) {
            return
        }
        val next = replacementOwner(clan) ?: return
        setResignation(clan, 0)
        clan.intSettings[Clan.OWNER_ACTIVE_DAY_KEY] = runeDay()
        saveSetting(clan, Clan.OWNER_ACTIVE_DAY_KEY)
        setRank(clan, clan.members.indexOf(owner), ClanRank.DEPUTY_OWNER)
        setRank(clan, clan.members.indexOf(next), ClanRank.OWNER)
        settingsDelta(clan, listOf(ClanSettingsDelta.SetClanOwnerUpdate(clan.members.indexOf(next))))
    }

    public fun create(
        name: String,
        founders: List<Player>,
        onCreated: (Clan?) -> Unit,
    ) {
        val createdMinute = currentMinute()
        val online = loaded.keys.toSet()
        db.request(
            request = { connection ->
                ClanStore.deleteResigned(connection, System.currentTimeMillis(), online)
                val id = ClanStore.create(connection, name, createdMinute)
                GameDbResult.Ok(id?.let { Clan(it, name, createdMinute, 0) })
            },
            response = { result ->
                val clan = if (result.isOk()) result.value else null
                if (clan == null) {
                    onCreated(null)
                    return@request
                }
                loaded[clan.id] = clan
                founders.forEachIndexed { index, founder ->
                    if (founder in sessions) {
                        addMember(clan, founder, if (index == 0) ClanRank.OWNER else ClanRank.MEMBER)
                    }
                }
                onCreated(clan)
            },
        )
    }

    public fun nameTaken(name: String, onResult: (Boolean) -> Unit) {
        val online = loaded.keys.toSet()
        db.request(
            request = { connection ->
                ClanStore.deleteResigned(connection, System.currentTimeMillis(), online)
                GameDbResult.Ok(ClanStore.nameTaken(connection, name))
            },
            response = { onResult(!it.isOk() || it.value) },
        )
    }

    public fun hasClan(player: Player, onResult: (Boolean) -> Unit) {
        val characterId = player.characterId
        db.request(
            request = { connection -> GameDbResult.Ok(ClanStore.clanIdOf(connection, characterId)) },
            response = { onResult(!it.isOk() || it.value != null) },
        )
    }

    public fun canRename(clan: Clan): Boolean {
        val renamed = clan.intSettings[Clan.RENAMED_MINUTE_KEY] ?: return true
        return currentMinute() - renamed >= RENAME_COOLDOWN_MINUTES
    }

    public fun rename(clan: Clan, name: String, onResult: (Boolean) -> Unit) {
        val clanId = clan.id
        val online = loaded.keys.toSet()
        db.request(
            request = { connection ->
                ClanStore.deleteResigned(connection, System.currentTimeMillis(), online)
                GameDbResult.Ok(ClanStore.rename(connection, clanId, name))
            },
            response = { result ->
                val renamed = result.isOk() && result.value
                if (renamed) {
                    clan.name = name
                    clan.intSettings[Clan.RENAMED_MINUTE_KEY] = currentMinute()
                    saveSetting(clan, Clan.RENAMED_MINUTE_KEY)
                    settingsDelta(clan, listOf(ClanSettingsDelta.SetClanNameUpdate(name)))
                    channelDelta(
                        clan,
                        listOf(ClanChannelDelta.UpdateBaseSettingsEvent(name, clan.talkRank(), clan.kickRank())),
                    )
                }
                onResult(renamed)
            },
        )
    }

    public fun worlds(onResult: (Set<Int>) -> Unit) {
        db.request(
            request = { connection -> GameDbResult.Ok(ClanStore.worlds(connection)) },
            response = { onResult(if (it.isOk()) it.value else emptySet()) },
        )
    }

    public fun resendSettings(player: Player) {
        clanOf[player]?.let { sendSettingsFull(player, it) }
    }

    public fun resendChannel(player: Player) {
        val clan = clanOf[player] ?: return
        if (player in clan.channel) {
            player.client.write(ClanChannelFull(CLAN_TYPE, channelJoinUpdate(clan)))
        }
    }

    private fun sendSettingsFull(player: Player, clan: Clan) {
        player.client.write(ClanSettingsFull(CLAN_TYPE, settingsJoinUpdate(clan)))
    }

    private fun settingsJoinUpdate(clan: Clan): ClanSettingsFull.JoinUpdate =
        ClanSettingsFull.JoinUpdate(
            updateNum = clan.settingsUpdateNum,
            creationTime = clan.createdMinute,
            clanName = clan.name,
            allowUnaffined = clan.allowUnaffined(),
            talkRank = clan.talkRank(),
            kickRank = clan.kickRank(),
            lootshareRank = 0,
            coinshareRank = 0,
            affinedMembers =
                clan.members.map {
                    ClanSettingsFull.AffinedClanMember(
                        name = it.name,
                        rank = it.rank,
                        extraInfo = if (it.lastSeenDay > 0) it.lastSeenDay - LAST_SEEN_RUNEDAY_BASE else 0,
                        joinRuneDay = it.joinRuneDay,
                        muted = false,
                    )
                },
            bannedMembers = emptyList(),
            settings =
                clan.intSettings.filterKeys { it >= 0 }.map { ClanSettingsFull.IntClanSetting(it.key, it.value) } +
                    clan.stringSettings.map { ClanSettingsFull.StringClanSetting(it.key, it.value) },
        )

    private fun channelJoinUpdate(clan: Clan): ClanChannelFull.JoinUpdate =
        ClanChannelFull.JoinUpdate(
            clanHash = clan.id.toLong(),
            updateNum = clan.channelUpdateNum,
            clanName = clan.name,
            discardedBoolean = true,
            kickRank = clan.kickRank(),
            talkRank = clan.talkRank(),
            members =
                clan.channel.map {
                    ClanChannelFull.ClanMember(it.displayName, clan.rankOf(it), config.world)
                },
        )

    private fun settingsDelta(clan: Clan, updates: List<ClanSettingsDelta.Update>) {
        val delta = ClanSettingsDelta(CLAN_TYPE, 0, clan.settingsUpdateNum++, updates)
        clan.online.forEach { it.client.write(delta) }
    }

    private fun channelDelta(clan: Clan, events: List<ClanChannelDelta.Event>) {
        val delta = ClanChannelDelta(CLAN_TYPE, clan.id.toLong(), clan.channelUpdateNum++, events)
        clan.channel.forEach { it.client.write(delta) }
    }

    private fun nextMessageCounter(): Int {
        messageCounter = (messageCounter + 1) and 0xFFFFFF
        return messageCounter
    }

    private fun saveMember(clan: Clan, member: ClanMember) {
        val clanId = clan.id
        db.request(
            request = { connection -> GameDbResult.Ok(ClanStore.saveMember(connection, clanId, member)) },
            response = { logError(it) },
        )
    }

    private fun saveSetting(clan: Clan, setting: Int) {
        val clanId = clan.id
        val int = clan.intSettings[setting] ?: 0
        val string = clan.stringSettings[setting]
        db.request(
            request = { connection ->
                GameDbResult.Ok(ClanStore.saveSetting(connection, clanId, setting, int, string))
            },
            response = { logError(it) },
        )
    }

    private fun setResignation(clan: Clan, resignAt: Long) {
        clan.resignAt = resignAt
        val clanId = clan.id
        db.request(
            request = { connection ->
                GameDbResult.Ok(ClanStore.saveResignation(connection, clanId, resignAt))
            },
            response = { logError(it) },
        )
    }

    private fun logError(result: GameDbResult<Unit>) {
        if (!result.isOk()) {
            logger.error { "Clan database request failed: $result" }
        }
    }
}
