package org.rsmod.content.interfaces.clans

import dev.openrune.ServerCacheManager
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.api.net.clan.Clan

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
class ClanPermissionRankTest {
    @Test
    fun `every rank permission is listed once and has the client's setting`() {
        assertEquals(EXPECTED.flatMap { it.permissions }.sorted(), rankPermissions().sorted())
        assertEquals((rankPermissions() + GUESTS_LISTEN).sorted(), SETTINGS.keys.sorted())
    }

    @Test
    fun `every permission has the client's rank unset, set alone and set with all others`() {
        for (case in EXPECTED) {
            for (permission in case.permissions) {
                assertEquals(case.unset, clan().permissionRank(permission), "$permission unset")
                val alone = RANKS.map { clan(permission to it).permissionRank(permission) }
                assertEquals(case.alone, alone, "$permission alone")
                val all =
                    RANKS.map { rank ->
                        clan(*rankPermissions().map { it to rank }.toTypedArray()).permissionRank(permission)
                    }
                assertEquals(case.all, all, "$permission with all others")
            }
        }
    }

    private fun clan(vararg ranks: Pair<Int, Int>): Clan =
        Clan(1, "Test", 0, 0).apply {
            for ((permission, rank) in ranks) {
                val setting = SETTINGS.getValue(permission) as Int
                intSettings[setting] = if (setting < 0) rank else rank + 2
            }
        }

    private class Case(
        val permissions: List<Int>,
        val unset: Int,
        val alone: List<Int>,
        val all: List<Int> = alone,
    )

    companion object {
        private const val GUESTS_LISTEN = 2957
        private val SETTINGS by lazy { cacheEnum("enum.clan_permission_settings") }
        private val RANKS = listOf(-1, 0, 100, 126, 127, 128)
        private val OWNER = listOf(126, 126, 126, 126, 126, 126)
        private val FROM_GUEST = listOf(-1, 0, 100, 126, 126, 126)
        private val FROM_MEMBER = listOf(126, 0, 100, 126, 126, 126)
        private val FROM_ADMINISTRATOR = listOf(126, 100, 100, 126, 126, 126)
        private val BROADCAST = listOf(128, 0, 100, 126, 128, 128)
        private val EXPECTED =
            listOf(
                Case(
                    listOf(853, 3106, 4243, 4244, 4246, 4248, 4677) + (4230..4234) + (4236..4237) + (6240..6244),
                    128,
                    BROADCAST,
                ),
                Case(listOf(2943, 2947, 2948, 2949, 2952, 2956), 126, FROM_ADMINISTRATOR),
                Case(listOf(2950, 2970), 126, OWNER, FROM_ADMINISTRATOR),
                Case(listOf(2951, 2963, 2966, 2967), 126, FROM_MEMBER),
                Case(listOf(2954), -1, FROM_GUEST),
                Case(listOf(2955), 100, FROM_MEMBER),
                Case(listOf(2964), 126, OWNER, FROM_MEMBER),
                Case(listOf(2969, 4387, 4388, 4389), 126, FROM_GUEST),
            )

        @JvmStatic
        @BeforeAll
        fun cache() {
            ServerCacheManager.init(241).close()
        }
    }
}
