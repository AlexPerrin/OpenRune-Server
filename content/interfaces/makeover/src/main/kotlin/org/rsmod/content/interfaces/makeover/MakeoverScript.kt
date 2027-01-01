package org.rsmod.content.interfaces.makeover

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.aconverted.SpotanimType
import jakarta.inject.Inject
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.ui.IfModalButton
import org.rsmod.api.repo.world.WorldRepository
import org.rsmod.api.script.onIfClose
import org.rsmod.api.script.onIfModalButton
import org.rsmod.api.script.onPlayerSoftTimer
import org.rsmod.content.interfaces.makeover.Makeover.makeoverSelection
import org.rsmod.content.other.savedappearance.saveAppearance
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.player.Appearance
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class MakeoverScript @Inject constructor(private val worldRepo: WorldRepository) : PluginScript() {
    override fun ScriptContext.startup() {
        onIfModalButton("component.makeover:item_area") { previewStyle(it) }
        onIfModalButton("component.makeover:colours") { previewColour(it) }
        onIfModalButton("component.makeover:select") { selectStyle(close = false) }
        onIfModalButton("component.makeover:select_and_close") { selectStyle(close = true) }
        onIfModalButton("component.makeover:burger_menu_frame") { changePage(it) }
        onIfClose("interface.makeover") {
            player.revertPreview()
            player.leaveBooth()
        }

        onIfModalButton("component.makeover_mage:bodytype_a") {
            vars[Makeover.VAR_BODY_TYPE] = Appearance.BODY_TYPE_A
        }
        onIfModalButton("component.makeover_mage:bodytype_b") {
            vars[Makeover.VAR_BODY_TYPE] = Appearance.BODY_TYPE_B
        }
        onIfModalButton("component.makeover_mage:colour") { button ->
            Makeover.skinColours[button.comsub]?.let {
                vars[Makeover.VAR_SKIN_COLOUR] = (it as Number).toInt()
            }
        }
        onIfModalButton("component.makeover_mage:he_him") {
            vars[Makeover.VAR_PRONOUN] = Appearance.PRONOUN_HE
        }
        onIfModalButton("component.makeover_mage:she_her") {
            vars[Makeover.VAR_PRONOUN] = Appearance.PRONOUN_SHE
        }
        onIfModalButton("component.makeover_mage:they_them") {
            vars[Makeover.VAR_PRONOUN] = Appearance.PRONOUN_THEY
        }
        onIfModalButton("component.makeover_mage:apply_button") { selectBodyType(close = false) }
        onIfModalButton("component.makeover_mage:confirm_button") { selectBodyType(close = true) }
        onIfModalButton("component.makeover_mage:burger_menu_frame") { changePage(it) }
        onIfClose("interface.makeover_mage") { player.leaveBooth() }

        val booth = SpotanimType("spotanim.makeover_changing_booth_idle".asRSCM(RSCMType.SPOTANIM))
        onPlayerSoftTimer(Makeover.BOOTH_TIMER) { worldRepo.spotanimMap(booth, player.coords) }
    }

    private fun ProtectedAccess.previewStyle(button: IfModalButton) {
        val catalogue = player.openPage()?.catalogue ?: return
        val index = button.comsub / Makeover.SUBS_PER_STYLE
        val style = catalogue.styles.getOrNull(index) ?: return
        vars[Makeover.VAR_STYLE] = index
        player.appearance.setIdentKit(catalogue.kitSlot, style.kit(player.appearance.bodyType))
    }

    private fun ProtectedAccess.previewColour(button: IfModalButton) {
        val catalogue = player.openPage()?.catalogue ?: return
        val colour = button.comsub / Makeover.SUBS_PER_COLOUR
        if (colour !in 0 until catalogue.colourCount) {
            return
        }
        vars[Makeover.VAR_COLOUR] = colour
        player.appearance.setColour(catalogue.colourSlot, colour)
    }

    private suspend fun ProtectedAccess.selectStyle(close: Boolean) {
        val page = player.openPage() ?: return
        val catalogue = page.catalogue ?: return
        val appearance = player.appearance
        vars[Makeover.VAR_ORIGINAL_KIT] = appearance.identKitSnapshot()[catalogue.kitSlot].toInt()
        vars[Makeover.VAR_ORIGINAL_COLOUR] =
            appearance.coloursSnapshot()[catalogue.colourSlot].toInt()
        finishSelection(page, close)
    }

    private suspend fun ProtectedAccess.selectBodyType(close: Boolean) {
        val appearance = player.appearance
        val bodyType = vars[Makeover.VAR_BODY_TYPE]
        if (bodyType != appearance.bodyType) {
            appearance.convertIdentKits(bodyType)
            appearance.bodyType = bodyType
        }
        appearance.setColour(Makeover.SKIN_COLOUR_SLOT, vars[Makeover.VAR_SKIN_COLOUR])
        appearance.pronoun = vars[Makeover.VAR_PRONOUN]
        finishSelection(MakeoverPage.BodyTypes, close)
    }

    private suspend fun ProtectedAccess.finishSelection(page: MakeoverPage, close: Boolean) {
        player.saveAppearance()
        val onSelect = player.makeoverSelection ?: return
        if (close) {
            ifClose()
        }
        onSelect(page, close)
    }

    private suspend fun ProtectedAccess.changePage(button: IfModalButton) {
        val interfaceType = (button.comsub - Makeover.MENU_SUBS.first) / SUBS_PER_MENU_ENTRY
        val page = MakeoverPage.entries.firstOrNull { it.interfaceType == interfaceType } ?: return
        val onSelect = player.makeoverSelection ?: return
        ifClose()
        Makeover.open(this, page, onSelect)
    }

    private fun Appearance.convertIdentKits(toBodyType: Int) {
        val kits = identKitSnapshot()
        for (catalogue in MakeoverPage.entries.mapNotNull { it.catalogue }) {
            val current = kits[catalogue.kitSlot].toInt()
            val style =
                catalogue.styles.firstOrNull { it.kit(bodyType) == current }
                    ?: catalogue.styles.first()
            setIdentKit(catalogue.kitSlot, style.kit(toBodyType))
        }
    }

    private fun Player.revertPreview() {
        val catalogue = openPage()?.catalogue ?: return
        appearance.setIdentKit(catalogue.kitSlot, vars[Makeover.VAR_ORIGINAL_KIT])
        appearance.setColour(catalogue.colourSlot, vars[Makeover.VAR_ORIGINAL_COLOUR])
    }

    private fun Player.leaveBooth() {
        makeoverSelection = null
        appearance.wornHidden = false
        clearSoftTimer(Makeover.BOOTH_TIMER)
    }

    private fun Player.openPage(): MakeoverPage? {
        val interfaceType = vars[Makeover.VAR_PAGE]
        return MakeoverPage.entries.firstOrNull { it.interfaceType == interfaceType }
    }

    private companion object {
        const val SUBS_PER_MENU_ENTRY = 2
    }
}
