package org.rsmod.content.other.greegrees

import dev.openrune.types.aconverted.SynthType
import dev.openrune.util.Wearpos
import jakarta.inject.Inject
import org.rsmod.api.area.checker.AreaChecker
import org.rsmod.api.invtx.invDel
import org.rsmod.api.player.output.ClientScripts
import org.rsmod.api.player.output.soundSynth
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.protect.ProtectedAccessLauncher
import org.rsmod.api.player.worn.WornUnequipOp
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.api.script.onAreaExit
import org.rsmod.api.script.onPlayerEquip
import org.rsmod.api.script.onPlayerLogin
import org.rsmod.api.script.onPlayerUnequip
import org.rsmod.api.table.GreegreesRow
import org.rsmod.content.other.greegrees.Greegrees.Companion.REACH
import org.rsmod.events.EventBus
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class GreegreeScript
@Inject
constructor(
    private val greegrees: Greegrees,
    private val areas: AreaChecker,
    private val objRepo: ObjRepository,
    private val eventBus: EventBus,
    private val protectedAccess: ProtectedAccessLauncher,
) : PluginScript() {
    override fun ScriptContext.startup() {
        onPlayerEquip { greegrees.of(item)?.let { player.hold(it) } }
        onPlayerUnequip { greegrees.of(item)?.let { player.release(it) } }
        onPlayerLogin { player.resume() }
        onAreaExit(REACH) { leave() }
    }

    private fun Player.hold(form: GreegreesRow) {
        puff()
        resetAnim()
        soundSynth(SynthType(form.intoMonkey))
        greegrees.become(this, form)
        ClientScripts.toplevelSidebuttonSwitch(this, INVENTORY_SIDE)
    }

    private fun Player.release(form: GreegreesRow) {
        puff()
        soundSynth(SynthType(form.intoHuman))
        greegrees.revert(this)
    }

    private fun Player.puff() = spotanim("spotanim.windwave_impact", height = PUFF_HEIGHT)

    private fun Player.resume() {
        val form = greegrees.held(this) ?: return
        if (areas.inArea(REACH, coords)) {
            greegrees.become(this, form)
        } else {
            protectedAccess.launch(this) { wrench() }
        }
    }

    private suspend fun ProtectedAccess.leave() {
        if (areas.inArea(REACH, coords)) return
        wrench()
        if (greegrees.isMonkey(player)) greegrees.revert(player)
    }

    internal suspend fun ProtectedAccess.wrench() {
        val form = greegrees.held(player) ?: return
        if (player.invDel(player.worn, form.obj.id, 1, slot = Wearpos.RightHand.slot).failure) return
        WornUnequipOp.notifyWornUnequip(player, Wearpos.RightHand, form.obj, eventBus)
        invAddOrDropType(objRepo, form.obj)
        mesbox("The Monkey Greegree wrenches itself from your hand as its power begins to fade...")
    }

    private companion object {
        const val PUFF_HEIGHT = 124
        const val INVENTORY_SIDE = 3
    }
}
