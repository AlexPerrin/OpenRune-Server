package org.rsmod.content.interfaces.makeover

import dev.openrune.ServerCacheManager
import org.rsmod.api.table.FacialHairStylesRow
import org.rsmod.api.table.HairStylesRow
import org.rsmod.api.table.HandStylesRow
import org.rsmod.api.table.LeggingStylesRow
import org.rsmod.api.table.ShoeStylesRow
import org.rsmod.api.table.SleeveStylesRow
import org.rsmod.api.table.TorsoStylesRow
import org.rsmod.game.entity.player.Appearance

enum class MakeoverPage(internal val interfaceType: Int, internal val catalogue: MakeoverCatalogue?) {
    Hair(
        interfaceType = 0,
        MakeoverCatalogue(
            kitSlot = 0,
            colourSlot = 0,
            stylesEnum = "enum.makeover_hair_styles",
            coloursEnum = "enum.makeover_hair_colours",
            refusesHat = true,
        ) {
            val row = HairStylesRow.getRow(it)
            MakeoverStyle(row.playerKitIdTypeA, row.playerKitIdTypeB)
        },
    ),
    FacialHair(
        interfaceType = 1,
        MakeoverCatalogue(
            kitSlot = 1,
            colourSlot = 0,
            stylesEnum = "enum.makeover_facial_hair_styles",
            coloursEnum = "enum.makeover_hair_colours",
            refusesHat = true,
        ) {
            val row = FacialHairStylesRow.getRow(it)
            MakeoverStyle(row.playerKitIdTypeA, row.playerKitIdTypeB)
        },
    ),
    BodyTypes(interfaceType = 2, catalogue = null),
    Torsos(
        interfaceType = 3,
        MakeoverCatalogue(
            kitSlot = 2,
            colourSlot = 1,
            stylesEnum = "enum.makeover_torso_styles",
            coloursEnum = "enum.makeover_torso_colours",
        ) {
            val row = TorsoStylesRow.getRow(it)
            MakeoverStyle(row.playerKitIdTypeA, row.playerKitIdTypeB)
        },
    ),
    Sleeves(
        interfaceType = 4,
        MakeoverCatalogue(
            kitSlot = 3,
            colourSlot = 1,
            stylesEnum = "enum.makeover_sleeve_styles",
            coloursEnum = "enum.makeover_torso_colours",
        ) {
            val row = SleeveStylesRow.getRow(it)
            MakeoverStyle(row.playerKitIdTypeA, row.playerKitIdTypeB)
        },
    ),
    Bottoms(
        interfaceType = 5,
        MakeoverCatalogue(
            kitSlot = 5,
            colourSlot = 2,
            stylesEnum = "enum.makeover_legging_styles",
            coloursEnum = "enum.makeover_legging_colours",
        ) {
            val row = LeggingStylesRow.getRow(it)
            MakeoverStyle(row.playerKitIdTypeA, row.playerKitIdTypeB)
        },
    ),
    Shoes(
        interfaceType = 6,
        MakeoverCatalogue(
            kitSlot = 6,
            colourSlot = 3,
            stylesEnum = "enum.makeover_shoe_styles",
            coloursEnum = "enum.makeover_shoe_colours",
        ) {
            val row = ShoeStylesRow.getRow(it)
            MakeoverStyle(row.playerKitIdTypeA, row.playerKitIdTypeB)
        },
    ),
    Wristwear(
        interfaceType = 7,
        MakeoverCatalogue(
            kitSlot = 4,
            colourSlot = 1,
            stylesEnum = "enum.makeover_hand_styles",
            coloursEnum = null,
        ) {
            val row = HandStylesRow.getRow(it)
            MakeoverStyle(row.playerKitIdTypeA, row.playerKitIdTypeB)
        },
    ),
}

internal class MakeoverStyle(private val kitTypeA: Int, private val kitTypeB: Int) {
    fun kit(bodyType: Int): Int = if (bodyType == Appearance.BODY_TYPE_A) kitTypeA else kitTypeB
}

internal class MakeoverCatalogue(
    val kitSlot: Int,
    val colourSlot: Int,
    private val stylesEnum: String,
    private val coloursEnum: String?,
    val refusesHat: Boolean = false,
    private val style: (Int) -> MakeoverStyle,
) {
    val styles: List<MakeoverStyle> by lazy {
        enumValues(stylesEnum)
            .toSortedMap()
            .values
            .map { style((it as Number).toInt() and 0xFFFF) }
    }

    val colourCount: Int by lazy { coloursEnum?.let { enumValues(it).size } ?: 0 }

    private fun enumValues(enum: String): Map<Int, Any> =
        checkNotNull(ServerCacheManager.getEnum(enum)) { "Missing enum: $enum" }.values
}
