package org.rsmod.content.skills.fishing

data class FishRow(
    val fishId: Int,
    val spot: Int,
    val method: Int,
    val level: Int,
    val xpTenths: Int,
    val low: Int,
    val high: Int,
    val message: String,
    val strXpTenths: Int = 0,
    val agiXpTenths: Int = 0,
    val strReq: Int = 0,
    val agiReq: Int = 0,
    val baitOverride: String? = null,
    val lootSource: Int? = null,
    val bigFish: String? = null,
    val bigFishRate: Int? = null,
    val countLevels: Int? = null,
    val countByLevel: Map<Int, Int> = emptyMap(),
    val rolls: Int = 1,
    val netOrder: Int = 0,
    val catchAnims: List<String> = emptyList(),
) {
    fun countAt(level: Int): Int =
        when {
            countLevels != null -> level / countLevels + 1
            else -> countByLevel.filterKeys { it <= level }.maxByOrNull { it.key }?.value ?: 1
        }
}
