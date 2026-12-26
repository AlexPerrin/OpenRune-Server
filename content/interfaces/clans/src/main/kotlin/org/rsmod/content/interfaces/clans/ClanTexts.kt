package org.rsmod.content.interfaces.clans

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.rsmod.api.net.clan.Clan

private const val TITLE_BITS = 10
private val CREATION_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.UK)

internal const val HIGHLIGHT = "<col=ffb83f>"
internal const val END = "</col>"

internal fun cacheEnum(id: Int): Map<Int, Any> = ServerCacheManager.getEnum(id)?.values?.toSortedMap() ?: emptyMap()

internal fun cacheEnum(name: String): Map<Int, Any> = cacheEnum(name.asRSCM(RSCMType.ENUM))

internal fun clanRanks(): List<Int> = cacheEnum("enum.clan_ranks").values.map { it as Int }

internal fun titledRanks(): Set<Int> = cacheEnum("enum.clan_ranktitle_settings").keys

internal fun titleCount(): Int = cacheEnum("enum.clan_rank_titles").keys.max()

private fun titleField(rank: Int): Pair<Int, Int>? {
    val setting = cacheEnum("enum.clan_ranktitle_settings")[rank] as? Int ?: return null
    return setting to cacheEnum("enum.clan_ranktitle_startbits")[rank] as Int
}

internal fun lockedRank(rank: Int): Boolean =
    cacheEnum("enum.clan_ranks_locked")[clanRanks().indexOf(rank)].let { it == true || it == 1 }

internal fun Clan.titleOf(rank: Int): Int {
    cacheEnum("enum.clan_fixed_titles")[rank]?.let {
        return it as Int
    }
    val (setting, start) = titleField(rank) ?: return 0
    return ((intSettings[setting] ?: 0) ushr start) and ((1 shl TITLE_BITS) - 1)
}

internal fun Clan.withTitle(titles: Map<Int, Int>): Map<Int, Int> {
    val settings = HashMap<Int, Int>()
    for (rank in titledRanks()) {
        val (setting, start) = titleField(rank) ?: continue
        val current = settings[setting] ?: intSettings[setting] ?: 0
        val mask = ((1 shl TITLE_BITS) - 1) shl start
        settings[setting] = (current and mask.inv()) or ((titles[rank] ?: 0) shl start)
    }
    return settings
}

internal fun Clan.rankName(rank: Int): String {
    val title = cacheEnum("enum.clan_rank_titles")[titleOf(rank)] as? String
    if (!title.isNullOrEmpty()) {
        return title
    }
    return if (rank > 0) "Rank $rank" else "Not ranked"
}

internal fun interestsText(bits: Int): String {
    val names =
        cacheEnum("enum.clan_interest_names").filterKeys { bits and (1 shl it) != 0 }
    if (names.isEmpty()) {
        return "${HIGHLIGHT}None$END"
    }
    val items = names.values.map { "$HIGHLIGHT$it$END" }
    return if (items.size == 1) "${items[0]}." else items.dropLast(1).joinToString(", ") + " and ${items.last()}."
}

internal fun creationDate(minute: Int): String =
    CREATION_DATE.format(Instant.ofEpochSecond(minute * 60L).atZone(ZoneOffset.UTC))
