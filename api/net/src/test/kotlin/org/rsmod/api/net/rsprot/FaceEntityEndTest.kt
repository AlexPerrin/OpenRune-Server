package org.rsmod.api.net.rsprot

import dev.openrune.types.NpcServerType
import io.mockk.MockKVerificationScope
import io.mockk.clearMocks
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import net.rsprot.protocol.game.outgoing.info.Infos
import net.rsprot.protocol.game.outgoing.info.playerinfo.PlayerAvatarExtendedInfo
import org.junit.jupiter.api.Test
import org.rsmod.api.game.process.player.PlayerFaceEntityProcessor
import org.rsmod.api.game.process.player.PlayerFaceSquareProcessor
import org.rsmod.api.random.DefaultGameRandom
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.NpcList
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.game.entity.util.EntityFaceAngle
import org.rsmod.game.seq.EntitySeq
import org.rsmod.map.CoordGrid

class FaceEntityEndTest {
    private val npcs = NpcList()
    private val players = PlayerList()
    private val facing = PlayerFaceSquareProcessor()
    private val facedEntity = PlayerFaceEntityProcessor(DefaultGameRandom(1), players, npcs)

    private val info = mockk<PlayerAvatarExtendedInfo>(relaxed = true)
    private val infos =
        mockk<Infos>(relaxed = true) { every { playerInfo.avatar.extendedInfo } returns info }
    private val avatar = RspAvatarSync(infos)

    private val player = Player().apply {
        coords = HOME
        appearance.clearRebuildFlag()
        pendingFaceAngle = EntityFaceAngle.NULL
        pendingSequence = EntitySeq.NULL
    }

    @Test
    fun `who stands still keeps the angle to where the target last was until they walk`() {
        val spot = addNpc(HOME.translate(-1, 0))
        player.faceNpc(spot)
        expect { it.setFaceNpc(spot.slotId, false, 0, 512) }

        spot.coords = HOME.translate(0, 3)
        player.resetFaceEntity()
        expect { it.setFaceAngle(512) }
        expect()
        player.facePathingEntitySquare(addNpc(HOME.translate(-1, 0)))
        expect { it.setFaceAngle(512) }
        expect(steps = 1) { it.resetFacing() }
    }

    @Test
    fun `who walks off as the facing ends is given no angle`() {
        val npc = addNpc(HOME.translate(-1, 0))
        player.faceNpc(npc)
        player.facePathingEntitySquare(npc)
        expect(steps = 1) { it.setFaceNpc(any(), any(), any(), any()) }

        player.resetFaceEntity()
        expect(steps = 2) { it.resetFacing() }
        expect()
    }

    @Test
    fun `the angle follows the centre of the target and stays once it is gone`() {
        val npc = addNpc(HOME.translate(1, 0), size = 2)
        player.faceNpc(npc)
        expect { it.setFaceNpc(npc.slotId, false, 0, 1432) }

        npc.coords = HOME.translate(-2, -1)
        expect()
        npcs.remove(npc.slotId)
        expect()
        player.resetFaceEntity()
        expect { it.setFaceAngle(407) }
    }

    @Test
    fun `a player faced ends as an npc does`() {
        val target = Player().apply { coords = HOME.translate(0, 1) }
        players[2] = target
        target.slotId = 2
        player.facePlayer(target)
        expect { it.setFacePlayer(2, false, 0, 1024) }

        player.resetFaceEntity()
        expect { it.setFaceAngle(1024) }
    }

    @Test
    fun `a target on the same tile is faced to one of the four sides`() {
        player.faceNpc(addNpc(HOME))
        expect { it.setFaceNpc(any(), any(), any(), match { side -> side in setOf(0, 512, 1024, 1536) }) }
    }

    private fun addNpc(coords: CoordGrid, size: Int = 1): Npc {
        val npc = Npc(NpcServerType(id = 1, name = "test_npc", size = size), coords)
        npcs[1] = npc
        npc.slotId = 1
        return npc
    }

    private fun expect(steps: Int = 0, sent: (MockKVerificationScope.(PlayerAvatarExtendedInfo) -> Unit)? = null) {
        player.pendingStepCount = steps
        player.processedMapClock = player.currentMapClock
        if (steps > 0) player.lastMovement = player.currentMapClock
        facing.process(player)
        facedEntity.process(player)
        avatar.updateExtendedInfo(player)
        if (sent != null) verify(exactly = 1) { sent(info) }
        confirmVerified(info)
        clearMocks(info, answers = false)
        player.pendingFaceAngle = EntityFaceAngle.NULL
        player.currentMapClock++
    }

    private companion object {
        private val HOME = CoordGrid(0, 50, 50, 20, 20)
    }
}
