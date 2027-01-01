package org.rsmod.api.net.rsprot

import net.rsprot.protocol.android.AndroidUpdateZonePartialEnclosed
import net.rsprot.protocol.game.outgoing.info.InfoPackets
import net.rsprot.protocol.game.outgoing.info.Infos
import net.rsprot.protocol.game.outgoing.info.npcinfo.NpcInfoPacket
import net.rsprot.protocol.game.outgoing.info.util.BuildArea
import net.rsprot.protocol.game.outgoing.info.util.PacketResult
import net.rsprot.protocol.game.outgoing.info.util.getOrThrow
import net.rsprot.protocol.game.outgoing.info.util.isEmpty
import net.rsprot.protocol.game.outgoing.info.util.safeReleaseOrThrow
import net.rsprot.protocol.game.outgoing.map.RebuildLoginV2
import net.rsprot.protocol.game.outgoing.map.RebuildNormalV3
import net.rsprot.protocol.game.outgoing.map.RebuildRegionV2
import net.rsprot.protocol.game.outgoing.map.RebuildWorldEntityV2
import net.rsprot.protocol.game.outgoing.map.util.RebuildRegionZone
import net.rsprot.protocol.game.outgoing.map.util.ReferenceZone
import net.rsprot.protocol.game.outgoing.misc.client.PacketGroupStart
import net.rsprot.protocol.game.outgoing.zone.header.UpdateZoneFullFollowsV2
import net.rsprot.protocol.game.outgoing.zone.header.UpdateZonePartialEnclosedV2
import net.rsprot.protocol.game.outgoing.zone.header.UpdateZonePartialFollowsV2
import net.rsprot.protocol.message.OutgoingGameMessage
import net.rsprot.protocol.message.ZoneProt
import org.rsmod.api.registry.region.RegionRegistry
import org.rsmod.game.client.ClientCycle
import org.rsmod.game.entity.Player
import org.rsmod.game.region.Region
import org.rsmod.game.region.zone.RegionZoneCopy
import org.rsmod.map.CoordGrid
import org.rsmod.map.zone.ZoneGrid
import org.rsmod.map.zone.ZoneKey

class RspCycle(
    private val client: RspClient,
    private val infos: Infos,
    private val regions: RegionRegistry,
) : ClientCycle {
    private val avatar = RspAvatarSync(infos)

    private var knownBuildArea: CoordGrid = CoordGrid.NULL

    /** Set by [forceSceneRebuild]; cleared once [rebuildArea] has acted on it. */
    private var pendingSceneRebuild: Boolean = false

    private var knownRegionUid: Int? = null

    private var cachedRegionZoneProvider: RebuildRegionV2.RebuildRegionZoneProvider? = null

    private var reconnectClient: RspClient? = null

    private var reconnectRebuild: OutgoingGameMessage? = null

    private val playerInfo
        get() = infos.playerInfo

    private val worldArea: Int
        get() = -1

    fun init(player: Player) {
        avatar.updateCoords(player)
        player.queueRebuildLogin()
        infos.worldEntityInfo.updateRenderDistance(0)
    }

    fun reconnect(player: Player, client: RspClient) {
        reconnectClient = client
        avatar.updateCoords(player)
        knownBuildArea = player.buildArea
        forceSceneRebuild()
        player.regionRebuildPending = true
    }

    override fun forceSceneRebuild() {
        // A flag, not a cleared `knownBuildArea`: `NULL` there means "login rebuild already sent".
        pendingSceneRebuild = true
        knownRegionUid = null
        cachedRegionZoneProvider = null
    }

    private fun Player.queueRebuildLogin() {
        val rebuild = RebuildLoginV2(x shr 3, z shr 3, worldArea, playerInfo)
        queueRebuild(rebuild)
    }

    private fun queueRebuild(rebuild: OutgoingGameMessage) {
        if (reconnectClient != null) {
            reconnectRebuild = rebuild
            return
        }
        client.session.ctx.channel().sceneLoading = true
        client.write(rebuild)
    }

    override fun update(player: Player) {
        reconnectClient?.group = ArrayList()
        avatar.updateMovement(player)
        player.rebuildArea()
        avatar.updateExtendedInfo(player)
    }

    override fun flush(player: Player) {
        val reconnecting = reconnectClient
        if (reconnecting != null) {
            flushReconnect(reconnecting)
            return
        }
        val infoPackets = infos.getPackets()
        val rootPackets = infoPackets.rootWorldInfoPackets

        val group = ArrayList<OutgoingGameMessage>()
        group += rootPackets.activeWorld
        group += rootPackets.npcUpdateOrigin
        group += rootPackets.worldEntityInfo.getOrThrow()
        group += rootPackets.playerInfo.getOrThrow()
        group.addNpcInfo(rootPackets.npcInfo)
        group.addActiveWorlds(infoPackets)
        group += rootPackets.activeWorld
        client.write(PacketGroupStart(group))
        infos.worldEntityInfo.updateRenderDistance(WORLD_ENTITY_RENDER_DISTANCE)
    }

    private fun MutableList<OutgoingGameMessage>.addActiveWorlds(infoPackets: InfoPackets) {
        for (world in infoPackets.activeWorlds) {
            add(world.activeWorld)
            add(world.npcUpdateOrigin)
            if (!world.added) {
                addNpcInfo(world.npcInfo)
                continue
            }
            val region = checkNotNull(regions.worldEntity(world.worldId))
            val zones = region.toZoneList().filter { regions[it] != RegionZoneCopy.NULL }
            add(createWorldEntityRebuild(region, zones))
            addNpcInfo(world.npcInfo)
            zones.mapTo(this) { createZoneReset(region.southWestZone, it) }
        }
    }

    private fun createWorldEntityRebuild(
        region: Region,
        zones: List<ZoneKey>,
    ): RebuildWorldEntityV2 {
        val base = region.southWestZone
        val zoneProvider = createRegionZoneProvider(region)
        return RebuildWorldEntityV2(
            baseX = region.southWest.x,
            baseZ = region.southWest.z,
            sizeX = zones.maxOf { it.x } - base.x + 1,
            sizeZ = zones.maxOf { it.z } - base.z + 1,
            zoneProvider = zoneProvider::provide,
        )
    }

    private fun createZoneReset(base: ZoneKey, zone: ZoneKey): UpdateZoneFullFollowsV2 =
        UpdateZoneFullFollowsV2(
            zoneX = (zone.x - base.x) * ZoneGrid.LENGTH,
            zoneZ = (zone.z - base.z) * ZoneGrid.LENGTH,
            level = zone.level,
        )

    private fun MutableList<OutgoingGameMessage>.addNpcInfo(result: PacketResult<NpcInfoPacket>) {
        if (result.isEmpty()) {
            result.safeReleaseOrThrow()
            return
        }
        add(result.getOrThrow())
    }

    private fun flushReconnect(client: RspClient) {
        val written = client.group.orEmpty()
        client.group = null
        reconnectClient = null
        val (zoneUpdates, others) = written.partition { it.isZoneUpdate() }

        val infoPackets = infos.getPackets()
        val rootPackets = infoPackets.rootWorldInfoPackets
        val group = ArrayList<OutgoingGameMessage>()
        group += rootPackets.activeWorld
        reconnectRebuild?.let { group += it }
        reconnectRebuild = null
        group += rootPackets.npcUpdateOrigin
        group += rootPackets.worldEntityInfo.getOrThrow()
        group += rootPackets.playerInfo.getOrThrow()
        group.addNpcInfo(rootPackets.npcInfo)
        group.addActiveWorlds(infoPackets)
        if (infoPackets.activeWorlds.isNotEmpty()) {
            group += rootPackets.activeWorld
        }
        group += zoneUpdates
        client.write(PacketGroupStart(group))
        for (message in others) {
            client.write(message)
        }
    }

    private fun OutgoingGameMessage.isZoneUpdate(): Boolean =
        this is ZoneProt ||
            this is UpdateZoneFullFollowsV2 ||
            this is UpdateZonePartialFollowsV2 ||
            this is UpdateZonePartialEnclosedV2 ||
            this is AndroidUpdateZonePartialEnclosed

    override fun release() {
        reconnectClient?.group = null
        reconnectClient = null
        reconnectRebuild = null
        val infoPackets = infos.getPackets()
        val rootPackets = infoPackets.rootWorldInfoPackets

        releasePacketResult(rootPackets.worldEntityInfo)
        releasePacketResult(rootPackets.playerInfo)
        releaseNpcInfoPacket(rootPackets.npcInfo)
        for (world in infoPackets.activeWorlds) {
            releaseNpcInfoPacket(world.npcInfo)
        }
    }

    private fun <T : OutgoingGameMessage> releasePacketResult(result: PacketResult<T>) {
        result.getOrThrow().safeRelease()
    }

    private fun releaseNpcInfoPacket(result: PacketResult<NpcInfoPacket>) {
        if (result.isEmpty()) {
            result.safeReleaseOrThrow()
            return
        }
        result.getOrThrow().safeRelease()
    }

    private fun Player.rebuildArea() {
        val staleBuildArea = pendingSceneRebuild || knownBuildArea != buildArea
        val recalcBuildArea = staleBuildArea && buildArea != CoordGrid.NULL
        if (recalcBuildArea) {
            val zone = ZoneKey.from(buildArea)
            val area = BuildArea(zone.x, zone.z)
            infos.updateRootBuildArea(area)
        }

        val forceRegionRebuild =
            regionRebuildPending && regionUid != null && knownBuildArea != CoordGrid.NULL
        if (forceRegionRebuild) {
            knownRegionUid = null
            cachedRegionZoneProvider = null
        }

        if (!recalcBuildArea && !forceRegionRebuild) {
            return
        }
        pendingSceneRebuild = false

        // Skip log-in rebuild as RebuildLogin is already sent, unless a login script moved the
        // player into a region: the client then needs the region's rebuild on the same tick.
        if (knownBuildArea == CoordGrid.NULL) {
            knownBuildArea = buildArea
            if (regionUid == null) {
                return
            }
        }

        val scene = sceneBuildArea
        if (scene != null) {
            val zoneProvider = createSceneZoneProvider(scene.zones)
            val rebuild =
                RebuildRegionV2(scene.center.x, scene.center.z, scene.reload, zoneProvider)
            knownBuildArea = buildArea
            knownRegionUid = regionUid
            cachedRegionZoneProvider = null
            queueRebuild(rebuild)
            return
        }

        if (regionUid == null) {
            val rebuild = RebuildNormalV3(x shr 3, z shr 3, worldArea)
            knownBuildArea = buildArea
            knownRegionUid = null
            cachedRegionZoneProvider = null
            queueRebuild(rebuild)
            return
        }

        val region = regions[coords]

        // The player's region uid should be reassigned every cycle before calling this function,
        // as such we should expect the region to always be valid at this point.
        checkNotNull(region) { "Unexpected invalid region: uid=$regionUid, coords=$coords" }

        // TODO: When implementing `net` module properly, figure out what the best way would be to
        //  "invalidate" the `cachedRebuildRegion` if the region is somehow altered. This can
        //  happen in regions such as the Gauntlet. (If we decide to keep this as a cached value
        //  as opposed to reconstructing it every time)
        if (regionUid != knownRegionUid) {
            cachedRegionZoneProvider = createRegionZoneProvider(region)
            knownRegionUid = regionUid
        }

        val zoneProvider = cachedRegionZoneProvider ?: createRegionZoneProvider(region)
        val rebuild = RebuildRegionV2(x shr 3, z shr 3, true, zoneProvider)
        knownBuildArea = buildArea
        cachedRegionZoneProvider = zoneProvider
        queueRebuild(rebuild)
    }

    private fun createSceneZoneProvider(
        zones: Map<ZoneKey, RegionZoneCopy>,
    ): RebuildRegionV2.RebuildRegionZoneProvider {
        val references =
            zones.mapValues { (_, copyZone) ->
                val reference = ReferenceZone(copyZone.packed)
                RebuildRegionZone(
                    zoneX = reference.zoneX,
                    zoneZ = reference.zoneZ,
                    level = reference.level,
                    rotation = reference.rotation,
                )
            }
        return RebuildRegionV2.RebuildRegionZoneProvider { zoneX, zoneZ, level ->
            references[ZoneKey(zoneX, zoneZ, level)]
        }
    }

    private fun createRegionZoneProvider(region: Region): RebuildRegionV2.RebuildRegionZoneProvider {
        val regionZones = region.toZoneList()
        val rebuildZones = regionZones.associateWith { zone ->
            val copyZone = regions[zone]
            if (copyZone == RegionZoneCopy.NULL) {
                return@associateWith null
            }
            ReferenceZone(copyZone.packed)
        }
        val zoneProvider = RebuildRegionV2.RebuildRegionZoneProvider { zoneX, zoneZ, level ->
            rebuildZones[ZoneKey(zoneX, zoneZ, level)]?.let { ref ->
                RebuildRegionZone(zoneX = ref.zoneX, zoneZ = ref.zoneZ, level = ref.level, rotation = ref.rotation)
            }
        }
        return zoneProvider
    }

    private companion object {
        private const val WORLD_ENTITY_RENDER_DISTANCE = 31
    }
}
