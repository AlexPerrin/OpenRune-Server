package org.rsmod.api.checks

import dev.openrune.ServerCacheManager
import dev.openrune.gamevals.GameValProvider
import dev.openrune.tools.GamevalChecker
import java.io.File
import kotlin.system.exitProcess

/** What the server loads for an id of each table; a table not listed has no definition of its own. */
private val DEFINITIONS: Map<String, (Int) -> Any?> =
    mapOf(
        "bas" to ServerCacheManager::getBas,
        "dbrow" to ServerCacheManager::getDbrow,
        "dbtable" to ServerCacheManager::getDbtable,
        "enum" to ServerCacheManager::getEnum,
        "headbar" to ServerCacheManager::getHealthBar,
        "hitmark" to ServerCacheManager::getHitSplats,
        "hunt" to ServerCacheManager::getHunt,
        "interface" to ServerCacheManager::getInterface,
        "inv" to ServerCacheManager::getInventory,
        "loc" to ServerCacheManager::getObject,
        "mesanim" to ServerCacheManager::getMesAnim,
        "npc" to ServerCacheManager::getNpc,
        "obj" to ServerCacheManager::getItem,
        "param" to ServerCacheManager::getParam,
        "projanim" to ServerCacheManager::getProjectile,
        "seq" to ServerCacheManager::getAnim,
        "stat" to ServerCacheManager::getStats,
        "struct" to ServerCacheManager::getStruct,
        "varbit" to ServerCacheManager::getVarbit,
        "varcon" to ServerCacheManager::getVarCon,
        "varn" to ServerCacheManager::getVarn,
        "varobj" to ServerCacheManager::getVarObj,
        "varp" to ServerCacheManager::getVarp,
        "walktrigger" to ServerCacheManager::getWalkTrigger,
    )

/**
 * checkGamevals proves that a name has an id. This proves that the id has something behind it: a
 * named id with no definition fails only when a player reaches the line that loads it.
 */
public fun main() {
    val root = File(".").canonicalFile
    val names = GameValProvider.loadIsolated()
    val revision = File(root, "game.example.yml").readLines().first { it.startsWith("revision:") }
    ServerCacheManager.init(revision.substringAfter(':').trim().substringBefore('.').toInt()).close()

    val references = GamevalChecker.scan(root).second.groupBy { it.key }
    var checked = 0
    val undefined =
        references.keys.sorted().filter { key ->
            val table = key.substringBefore('.')
            val id = names.mappings[table]?.get(key) ?: return@filter false
            val definition = DEFINITIONS[table] ?: return@filter false
            checked++
            definition(id) == null
        }
    // Undefined before this check existed, a symbol a line. In the tree, so the tree alone decides.
    val known =
        File(root, "api/checks/undefined.txt").readLines().filter { it.isNotBlank() }.toSet()
    val new = undefined - known
    for (key in new) {
        val uses = references.getValue(key)
        val id = names.mappings.getValue(key.substringBefore('.'))[key]
        val more = if (uses.size > 1) " (+${uses.size - 1} more)" else ""
        println(
            "FAIL symbols/$key ${uses[0].file}:${uses[0].line}$more id $id has no definition in the " +
                "built cache -> define it where the cache is packed, or name one that exists"
        )
    }
    println(
        "symbols: $checked checked, ${new.size} undefined, ${undefined.size - new.size} known; " +
            "defined since: ${(known - undefined.toSet()).joinToString().ifEmpty { "none" }}"
    )
    exitProcess(if (new.isEmpty()) 0 else 1)
}
