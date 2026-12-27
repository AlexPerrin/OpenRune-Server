package org.rsmod.api.net.rsprot

import jakarta.inject.Inject
import jakarta.inject.Singleton
import net.rsprot.protocol.api.NetworkService
import net.rsprot.protocol.game.outgoing.map.RebuildWorldEntityV2
import net.rsprot.protocol.game.outgoing.map.util.RebuildRegionZone
import net.rsprot.protocol.game.outgoing.map.util.ReferenceZone
import net.rsprot.protocol.game.outgoing.zone.header.UpdateZoneFullFollowsV2
import org.rsmod.api.registry.region.RegionRegistry
import org.rsmod.api.repo.region.RegionRepository
import org.rsmod.api.repo.region.RegionTemplate
import org.rsmod.api.table.WorldEntitySpawnRow
import org.rsmod.game.entity.Player
import org.rsmod.game.region.Region
import org.rsmod.game.region.zone.RegionZoneCopy
import org.rsmod.map.CoordGrid
import org.rsmod.map.zone.ZoneGrid
import org.rsmod.map.zone.ZoneKey

@Singleton
class RspWorldEntities
@Inject
constructor(
    private val service: NetworkService<Player>,
    private val regionRepo: RegionRepository,
    private val regions: RegionRegistry,
) {
    private val decks = HashMap<Int, Deck>()

    fun spawnAll() {
        WorldEntitySpawnRow.all().forEachIndexed { slot, spawn -> spawn(slot + 1, spawn) }
    }

    private fun spawn(index: Int, spawn: WorldEntitySpawnRow) {
        val templateZone = ZoneKey.from(spawn.template)
        val template =
            RegionTemplate.create {
                copyAllLevels(templateZone.x, templateZone.z) {
                    zoneWidth = spawn.zoneWidth
                    zoneLength = spawn.zoneLength
                }
            }
        val region = checkNotNull(regionRepo.addWorldEntity(template)) { "No region for $index." }
        val base = region.southWestZone
        service.worldEntityAvatarFactory.alloc(
            index = index,
            id = spawn.worldEntity,
            ownerIndex = NO_OWNER,
            sizeX = spawn.zoneWidth,
            sizeZ = spawn.zoneLength,
            southWestZoneX = base.x,
            southWestZoneZ = base.z,
            minLevel = 0,
            maxLevel = CoordGrid.LEVEL_COUNT - 1,
            fineX = spawn.coord.x * FINE_PER_TILE + FINE_PER_TILE / 2,
            fineZ = spawn.coord.z * FINE_PER_TILE + FINE_PER_TILE / 2,
            projectedLevel = spawn.coord.level,
            activeLevel = spawn.deckLevel,
            angle = spawn.angle,
        )
        decks[index] = Deck(region, spawn.zoneWidth, spawn.zoneLength)
    }

    fun rebuild(index: Int): RebuildWorldEntityV2 {
        val deck = decks.getValue(index)
        val base = deck.region.southWest
        return RebuildWorldEntityV2(base.x, base.z, deck.zoneWidth, deck.zoneLength) { x, z, level ->
            val copy = regions[ZoneKey(x, z, level)]
            if (copy == RegionZoneCopy.NULL) {
                null
            } else {
                val source = ReferenceZone(copy.packed)
                RebuildRegionZone(source.zoneX, source.zoneZ, source.level, source.rotation)
            }
        }
    }

    fun zoneResets(index: Int): List<UpdateZoneFullFollowsV2> {
        val deck = decks.getValue(index)
        val base = deck.region.southWestZone
        return buildList {
            for (level in 0 until CoordGrid.LEVEL_COUNT) {
                for (x in 0 until deck.zoneWidth) {
                    for (z in 0 until deck.zoneLength) {
                        if (regions[ZoneKey(base.x + x, base.z + z, level)] == RegionZoneCopy.NULL) {
                            continue
                        }
                        add(UpdateZoneFullFollowsV2(x * ZoneGrid.LENGTH, z * ZoneGrid.LENGTH, level))
                    }
                }
            }
        }
    }

    private class Deck(val region: Region, val zoneWidth: Int, val zoneLength: Int)

    private companion object {
        private const val NO_OWNER = -1
        private const val FINE_PER_TILE = 128
    }
}
