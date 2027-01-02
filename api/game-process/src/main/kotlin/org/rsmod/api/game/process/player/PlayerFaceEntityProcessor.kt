package org.rsmod.api.game.process.player

import jakarta.inject.Inject
import org.rsmod.api.random.CoreRandom
import org.rsmod.api.random.GameRandom
import org.rsmod.game.entity.NpcList
import org.rsmod.game.entity.PathingEntity
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.game.entity.util.EntityFaceAngle
import org.rsmod.game.map.Direction
import org.rsmod.map.CoordGrid

public class PlayerFaceEntityProcessor
@Inject
constructor(
    @CoreRandom private val random: GameRandom,
    private val players: PlayerList,
    private val npcs: NpcList,
) {
    public fun process(player: Player) {
        when {
            player.isFacingEntity -> player.updateFaceEntityAngle()
            player.hasTurnedAway() -> player.faceEntityAngle = EntityFaceAngle.NULL
        }
    }

    private fun Player.updateFaceEntityAngle() {
        val angle = resolveFaceEntity()?.let { calculateAngle(it.coords, it.size, it.size) }
        if (angle != null) {
            faceEntityAngle = EntityFaceAngle(angle)
        } else if (lastFaceEntity == currentMapClock) {
            faceEntityAngle = EntityFaceAngle(random.pick(Direction.CARDINAL).angle)
        }
        if (isPendingFaceSquareOfEntity()) {
            resetPendingFaceSquare()
        }
    }

    private fun Player.isPendingFaceSquareOfEntity(): Boolean =
        pendingFaceSquare != CoordGrid.NULL &&
            calculateAngle(pendingFaceSquare, pendingFaceWidth, pendingFaceLength) ==
                faceEntityAngle.intValue

    private fun Player.resolveFaceEntity(): PathingEntity? =
        if (isFacingNpc) npcs[faceEntity.npcSlot] else players[faceEntity.playerSlot]

    private fun Player.hasTurnedAway(): Boolean =
        pendingStepCount > 0 ||
            (pendingFaceAngle != EntityFaceAngle.NULL && pendingFaceAngle != faceEntityAngle)
}
