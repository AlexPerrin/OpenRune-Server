package org.rsmod.content.interfaces.makeover

import dev.openrune.definition.type.widget.IfEvent
import dev.openrune.util.Wearpos
import org.rsmod.api.attr.AttributeKey
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.game.entity.Player

typealias MakeoverSelection =
    suspend ProtectedAccess.(page: MakeoverPage, closed: Boolean) -> Unit

object Makeover {
    internal const val BOOTH_TIMER = "timer.makeover_changing_booth"
    internal const val VAR_PAGE = "varbit.makeover_interface_type"
    internal const val VAR_STYLE = "varp.makeover_hair"
    internal const val VAR_COLOUR = "varp.makeover_colour"
    internal const val VAR_ORIGINAL_KIT = "varbit.makeover_original_kit"
    internal const val VAR_ORIGINAL_COLOUR = "varbit.makeover_original_colour"
    internal const val VAR_BODY_TYPE = "varp.if1"
    internal const val VAR_SKIN_COLOUR = "varp.if2"
    internal const val VAR_PRONOUN = "varp.if3"

    internal const val SUBS_PER_STYLE = 5
    internal const val SUBS_PER_COLOUR = 2
    internal const val SKIN_COLOUR_SLOT = 4
    internal val MENU_SUBS = 10..24

    internal val SKIN_COLOUR_ORDER = listOf(7, 0, 1, 2, 3, 4, 5, 6, 8, 9, 10, 11, 12, 13)

    private const val OPENING_STYLE_FACTOR = 4
    private val BUTTON_SUBS = 0..10
    private val SELECTION = AttributeKey<MakeoverSelection>()

    internal var Player.makeoverSelection: MakeoverSelection?
        get() = attr[SELECTION]
        set(value) {
            if (value == null) attr.remove(SELECTION) else attr[SELECTION] = value
        }

    suspend fun open(
        access: ProtectedAccess,
        page: MakeoverPage,
        onSelect: MakeoverSelection = { _, _ -> },
    ) {
        val catalogue = page.catalogue
        val hat = access.player.worn[Wearpos.Hat.slot]
        if (catalogue?.refusesHat == true && hat != null) {
            access.objbox(hat, "You should take off your hat if you want to get a haircut!")
            return
        }
        if (catalogue == null) access.openBodyTypes() else access.openCatalogue(page, catalogue)
        access.player.makeoverSelection = onSelect
        access.player.appearance.wornHidden = true
        access.softTimer(BOOTH_TIMER, 1)
    }

    private fun ProtectedAccess.openCatalogue(page: MakeoverPage, catalogue: MakeoverCatalogue) {
        val appearance = player.appearance
        val kit = appearance.identKitSnapshot()[catalogue.kitSlot].toInt()
        val colour = appearance.coloursSnapshot()[catalogue.colourSlot].toInt()
        val current = catalogue.styles.indexOfFirst { it.kit(appearance.bodyType) == kit }

        vars[VAR_ORIGINAL_KIT] = kit
        vars[VAR_ORIGINAL_COLOUR] = colour
        vars[VAR_COLOUR] = colour
        vars[VAR_PAGE] = page.interfaceType
        vars[VAR_STYLE] = current.coerceAtLeast(0) * OPENING_STYLE_FACTOR
        vars["varbit.makeover_bodytype"] = appearance.bodyType

        ifOpenMainModal("interface.makeover", transparency = -2)
        ifSetEvents(
            "component.makeover:item_area",
            0..catalogue.styles.size * SUBS_PER_STYLE,
            IfEvent.Op1,
        )
        if (catalogue.colourCount > 0) {
            ifSetEvents(
                "component.makeover:colours",
                0..catalogue.colourCount * SUBS_PER_COLOUR,
                IfEvent.Op1,
            )
        }
        ifSetEvents("component.makeover:select", BUTTON_SUBS, IfEvent.Op1)
        ifSetEvents("component.makeover:select_and_close", BUTTON_SUBS, IfEvent.Op1)
        ifSetEvents("component.makeover:burger_menu_frame", MENU_SUBS, IfEvent.Op1)
    }

    private fun ProtectedAccess.openBodyTypes() {
        val appearance = player.appearance
        vars[VAR_PAGE] = MakeoverPage.BodyTypes.interfaceType
        vars[VAR_BODY_TYPE] = appearance.bodyType
        vars[VAR_SKIN_COLOUR] = appearance.coloursSnapshot()[SKIN_COLOUR_SLOT].toInt()
        vars[VAR_PRONOUN] = appearance.pronoun

        ifOpenMainModal("interface.makeover_mage")
        ifSetText("component.makeover_mage:confirm", "Confirm")
        ifSetText("component.makeover_mage:apply", "Apply")
        ifSetEvents(
            "component.makeover_mage:colour",
            SKIN_COLOUR_ORDER.indices,
            IfEvent.Op1,
        )
        ifSetEvents("component.makeover_mage:burger_menu_frame", MENU_SUBS, IfEvent.Op1)
    }
}
