package org.rsmod.content.other.greegrees

import dev.openrune.definition.type.widget.IfEvent
import dev.openrune.types.BasType
import dev.openrune.types.ItemServerType
import jakarta.inject.Inject
import org.rsmod.api.player.righthand
import org.rsmod.api.player.ui.ifCloseOverlay
import org.rsmod.api.player.ui.ifOpenOverlay
import org.rsmod.api.player.ui.ifSetEvents
import org.rsmod.api.player.vars.walkOnly
import org.rsmod.api.table.GreegreesRow
import org.rsmod.events.EventBus
import org.rsmod.game.entity.Player
import org.rsmod.game.type.getInvObj

class Greegrees @Inject constructor(private val eventBus: EventBus) {
    fun of(type: ItemServerType): GreegreesRow? = GreegreesRow.all().firstOrNull { it.obj.id == type.id }

    fun held(player: Player): GreegreesRow? = player.righthand?.let { of(getInvObj(it)) }

    fun isMonkey(player: Player): Boolean = GreegreesRow.all().any { it.npc.id == player.transmog?.id }

    fun become(player: Player, form: GreegreesRow) {
        player.transmog = form.npc
        player.bas = form.bas()
        player.walkOnly = form.run == null
        player.rebuildAppearance()
        player.ifCloseOverlay(SPELLBOOK, eventBus)
        player.ifSetEvents(SPELLBOOK_STONE, -1..-1)
    }

    fun revert(player: Player) {
        player.transmog = null
        player.bas = null
        player.walkOnly = false
        player.rebuildAppearance()
        player.ifOpenOverlay(SPELLBOOK, SPELLBOOK_SIDE, eventBus)
        player.ifSetEvents(SPELLBOOK_STONE, -1..-1, IfEvent.Op1, IfEvent.Op2)
    }

    private fun GreegreesRow.bas(): BasType =
        BasType(
            readyAnim = ready.id,
            turnOnSpot = walk.id,
            walkForward = walk.id,
            walkBack = walk.id,
            walkLeft = walk.id,
            walkRight = walk.id,
            running = run?.id ?: -1,
        )

    internal companion object {
        // UNVERIFIED: the bounds of the zoo, the cave behind the wall of flame and Glough's laboratory (guess)
        const val REACH = "area.greegree_reach"
        const val SPELLBOOK = "interface.magic_spellbook"
        const val SPELLBOOK_SIDE = "component.toplevel_osrs_stretch:side6"
        const val SPELLBOOK_STONE = "component.toplevel_osrs_stretch:stone6"
    }
}
