package org.rsmod.api.net.rsprot

import jakarta.inject.Inject
import net.rsprot.protocol.api.NetworkService
import org.rsmod.api.registry.region.RegionRegistry
import org.rsmod.api.repo.region.RegionRepository
import org.rsmod.api.repo.region.RegionTemplate
import org.rsmod.api.table.WorldEntitySpawnRow
import org.rsmod.game.entity.Player
import org.rsmod.map.CoordGrid
import org.rsmod.map.zone.ZoneKey

class RspWorldEntities
@Inject
constructor(
    private val service: NetworkService<Player>,
    private val regionRepo: RegionRepository,
    private val regions: RegionRegistry,
) {
    fun spawnAll() {
        WorldEntitySpawnRow.all().forEach(::spawn)
    }

    private fun spawn(spawn: WorldEntitySpawnRow) {
        val source = ZoneKey.from(spawn.template)
        val template =
            RegionTemplate.create {
                copyAllLevels(source.x, source.z) {
                    zoneWidth = spawn.zoneWidth
                    zoneLength = spawn.zoneLength
                }
            }
        val region = checkNotNull(regionRepo.addWorldEntity(template)) { "No region is free." }
        val base = region.southWestZone
        service.worldEntityAvatarFactory.alloc(
            index = regions.worldEntityIndex(region),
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
    }

    private companion object {
        private const val NO_OWNER = -1
        private const val FINE_PER_TILE = 128
    }
}
