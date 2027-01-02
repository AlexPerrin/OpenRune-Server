package org.rsmod.content.interfaces.grandexchange

import com.github.michaelbull.logging.InlineLogger
import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import java.sql.ResultSet
import org.rsmod.api.account.AccountManager
import org.rsmod.api.account.character.CharacterDataStage
import org.rsmod.api.db.DatabaseConnection
import org.rsmod.api.db.gateway.GameDbManager
import org.rsmod.api.db.gateway.model.GameDbResult
import org.rsmod.api.db.gateway.model.isOk
import org.rsmod.api.server.config.ServerConfig
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.game.world.WorldType

data class StoredOffer(val owner: OfferOwner, val slot: Int, val offer: Offer?)

class OfferStore
@Inject
constructor(
    private val db: GameDbManager,
    private val accountManager: AccountManager,
    private val serverConfig: ServerConfig,
    private val playerList: PlayerList,
) {
    private val logger = InlineLogger()

    fun isRejecting(): Boolean = accountManager.isSaverRejectingExchanges()

    fun load(onLoaded: (List<StoredOffer>) -> Unit) {
        val world = serverConfig.world
        val worldTypes = WorldType.supportedFrom(serverConfig.worldTypes)
        db.request(
            request = { connection ->
                GameDbResult.Ok(worldTypes.flatMap { select(connection, world, it) })
            },
            response = { result ->
                when {
                    result.isOk() -> onLoaded(result.value)
                    result == GameDbResult.Err.InternalShutdownError -> Unit
                    else -> {
                        logger.error { "Could not load the Grand Exchange offers: $result" }
                        load(onLoaded)
                    }
                }
            },
        )
    }

    fun save(player: Player, changed: Set<OfferAccount>) {
        val world = serverConfig.world
        val online = playerList.mapTo(HashSet()) { OfferOwner(it.worldType, it.characterId) }
        val records =
            changed.associate { account ->
                val schema = account.owner.worldType.key
                val offers =
                    account.slots.map { slot ->
                        slot?.offer?.let { if (account.owner in online) it.told() else it }
                    }
                account.owner.characterId to
                    CharacterDataStage.Save { connection, characterId ->
                        replace(connection, schema, world, characterId, offers)
                    }
            }
        accountManager.saveExchange(player, records)
    }

    private fun select(
        connection: DatabaseConnection,
        world: Int,
        worldType: WorldType,
    ): List<StoredOffer> {
        val table = "${worldType.key}.ge_offers"
        connection.prepareStatement("CREATE TABLE IF NOT EXISTS $table $COLUMNS").use {
            it.executeUpdate()
        }
        return connection.prepareStatement("SELECT * FROM $table WHERE world = ?").use { statement ->
            statement.setInt(1, world)
            statement.executeQuery().use { rows ->
                buildList {
                    while (rows.next()) {
                        val owner = OfferOwner(worldType, rows.getInt("character_id"))
                        add(StoredOffer(owner, rows.getInt("slot"), rows.toOffer(owner)))
                    }
                }
            }
        }
    }

    private fun ResultSet.toOffer(owner: OfferOwner): Offer? {
        val obj = getString("obj")
        val type = RSCM.getRSCMOrNull(obj, RSCMType.OBJ)?.let(ServerCacheManager::getItem)
        if (type == null) {
            logger.error { "The Grand Exchange stays shut for $owner, who has an offer of unknown obj $obj" }
            return null
        }
        return Offer(
            type = type,
            sell = getBoolean("sell"),
            price = getLong("price"),
            count = getInt("count"),
            sequence = getLong("sequence"),
            done = getInt("done"),
            gold = getLong("gold"),
            fee = getLong("fee"),
            items = getInt("items"),
            coins = getLong("coins"),
            aborted = getBoolean("aborted"),
            toldDone = getInt("told_done"),
            toldGold = getLong("told_gold"),
        )
    }

    private fun replace(
        connection: DatabaseConnection,
        schema: String,
        world: Int,
        characterId: Int,
        offers: List<Offer?>,
    ) {
        val delete = "DELETE FROM $schema.ge_offers WHERE world = ? AND character_id = ?"
        connection.prepareStatement(delete).use {
            it.setInt(1, world)
            it.setInt(2, characterId)
            it.executeUpdate()
        }
        val insert = "INSERT INTO $schema.ge_offers VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
        connection.prepareStatement(insert).use {
            for ((slot, offer) in offers.withIndex()) {
                if (offer == null) continue
                it.setInt(1, world)
                it.setInt(2, characterId)
                it.setInt(3, slot)
                it.setString(4, offer.obj)
                it.setBoolean(5, offer.sell)
                it.setLong(6, offer.price)
                it.setInt(7, offer.count)
                it.setLong(8, offer.sequence)
                it.setInt(9, offer.done)
                it.setLong(10, offer.gold)
                it.setLong(11, offer.fee)
                it.setInt(12, offer.items)
                it.setLong(13, offer.coins)
                it.setBoolean(14, offer.aborted)
                it.setInt(15, offer.toldDone)
                it.setLong(16, offer.toldGold)
                it.executeUpdate()
            }
        }
    }

    private companion object {
        private const val COLUMNS =
            "(world INT NOT NULL, " +
                "character_id INT NOT NULL, " +
                "slot INT NOT NULL, " +
                "obj TEXT NOT NULL, " +
                "sell BOOLEAN NOT NULL, " +
                "price BIGINT NOT NULL, " +
                "count INT NOT NULL, " +
                "sequence BIGINT NOT NULL, " +
                "done INT NOT NULL, " +
                "gold BIGINT NOT NULL, " +
                "fee BIGINT NOT NULL, " +
                "items INT NOT NULL, " +
                "coins BIGINT NOT NULL, " +
                "aborted BOOLEAN NOT NULL, " +
                "told_done INT NOT NULL, " +
                "told_gold BIGINT NOT NULL, " +
                "PRIMARY KEY (world, character_id, slot))"
    }
}
