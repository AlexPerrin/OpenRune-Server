package org.rsmod.tools.mcp.recordings

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.headersOf
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.runBlocking

class RecordingStoreTest {
    @Test
    fun `caches a recording summary by id`() = runBlocking {
        val dataDir = Files.createTempDirectory("rsprox-cache")
        val root = Files.createTempDirectory("rsprox-root")
        Files.writeString(root.resolve("game.yml"), "revision: 243\n")
        var hits = 0
        val engine =
            MockEngine {
                hits++
                respond(
                    content = """{"recording":{"name":"abcdabcdabcdabcdabcdabcdabcdabcd","revision":243},"citation":"cite"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        HttpClient(engine).use { client ->
            val store = RecordingStore(client, dataDir, root)
            val first = store.get("abcdabcdabcdabcdabcdabcdabcdabcd", from = null, to = null)
            val second = store.get("abcdabcdabcdabcdabcdabcdabcdabcd", from = null, to = null)
            assertContains(first, "abcdabcdabcdabcdabcdabcdabcdabcd")
            assertContains(first, "rev 243")
            assertEquals(first, second)
            assertEquals(1, hits)
            assertEquals(
                true,
                Files.isRegularFile(
                    dataDir.resolve("recordings").resolve("abcdabcdabcdabcdabcdabcdabcdabcd").resolve("summary.json"),
                ),
            )
        }
    }

    @Test
    fun `a refused request is reported and not cached`() = runBlocking {
        val dataDir = Files.createTempDirectory("rsprox-limit")
        val root = Files.createTempDirectory("rsprox-limit-root")
        val id = "abcdabcdabcdabcdabcdabcdabcdabcd"
        val status = ArrayDeque(listOf(HttpStatusCode.TooManyRequests, HttpStatusCode.OK))
        val engine =
            MockEngine {
                respond(
                    content = """{"recording":{"name":"$id","revision":243}}""",
                    status = status.removeFirst(),
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        HttpClient(engine).use { client ->
            val store = RecordingStore(client, dataDir, root)
            val refused = assertFailsWith<IllegalStateException> { store.packets(id, 1, 2) }
            assertContains(refused.message.orEmpty(), "429")
            assertContains(store.packets(id, 1, 2), "rev 243")
        }
    }

    @Test
    fun `search hits include world type and revision`() = runBlocking {
        val dataDir = Files.createTempDirectory("rsprox-search")
        val root = Files.createTempDirectory("rsprox-search-root")
        Files.writeString(root.resolve("game.yml"), "revision: 243\n")
        val id = "abcdabcdabcdabcdabcdabcdabcdabcd"
        val engine =
            MockEngine { request ->
                val path = request.url.encodedPath
                val body =
                    if (path.contains("/search")) {
                        """{"results":[{"recording":"$id","tick":12,"kind":"dialogue",""" +
                            """"text":"Hans: Hello."}],"count_capped":false}"""
                    } else {
                        """{"recording":{"name":"$id","revision":243,""" +
                            """"world_type":"normal","world":301}}"""
                    }
                respond(
                    content = body,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        HttpClient(engine).use { client ->
            val store = RecordingStore(client, dataDir, root)
            val output = store.search("hans", kind = null, page = 1)
            assertContains(output, id)
            assertContains(output, "t12")
            assertContains(output, "dialogue")
            assertContains(output, "Hans: Hello.")
        }
    }

    @Test
    fun `a search without a hit in this revision finds the other revisions and says so`() =
        withSite({ url ->
            if ("revision" in url.parameters) NO_HITS else ATTACK_PLAYERS
        }) { store, requests ->
            val output = store.search("can't attack players", kind = "message", page = 1)
            assertContains(output, "25ee7e2c938049d0ade9f3f30c1a6a88 t7219 message You can't attack")
            assertContains(output, "not of revision 243, which has none, but of other revisions")
            assertContains(output, "kind message alone, 1 of 1 hits, page 1, the last")
            assertEquals(listOf("243", null), requests.map { it.parameters["revision"] })

            val asked = store.search("can't attack players", "message", page = 1, revision = 242)
            assertContains(asked, "No hits on rsprox.com. Searched: revision 242 alone")
            assertEquals("242", requests.last().parameters["revision"])

            val proof = store.searchProof("can't attack players")
            assertContains(proof, "No hits on rsprox.com. Searched: revision 243 alone")
        }

    @Test
    fun `a page past this revision's hits is not taken for no hit`() =
        withSite({ """{"results":[],"count":4,"count_capped":false,"has_next":false}""" }) {
            store,
            requests ->
            val output = store.search("hans", kind = null, page = 2)
            assertContains(output, "revision 243 alone, every kind, 0 of 4 hits, page 2")
            assertEquals(1, requests.size)
        }

    @Test
    fun `a full page names the next one`() =
        withSite({ """{"results":[$ATTACK_HIT],"count":100,"count_capped":true,"has_next":true}""" }) {
            store,
            _ ->
            val output = store.search("attack", kind = null, page = 1)
            assertContains(output, "1 of at least 100 hits, page 1, more on page 2")
        }

    @Test
    fun `an empty answer names what was searched and is asked again`() =
        withSite({ if (it.encodedPath == "/search") NO_HITS else """{"results":[],"total":0}""" }) {
            store,
            requests ->
            val search = store.search("take 28 steel bars", kind = "message", page = 1)
            assertContains(search, "Searched: every revision, kind message alone.")
            assertContains(search, "the text of a box is a mesbox")
            assertContains(search, "never has sequences")
            assertEquals(false, "local files" in search)
            store.search("take 28 steel bars", kind = "message", page = 1)
            assertEquals(4, requests.size)

            val conditions = store.conditions("text", "quack!", 1)
            assertContains(conditions, "Searched: every revision, text quack!.")
            assertContains(conditions, "overhead or interface text")
        }

    @Test
    fun `conditions are of every revision`() =
        withSite({
            """{"results":[{"name":"25ee7e2c938049d0ade9f3f30c1a6a88","revision":241,"world":335,
                "world_type":"normal","matches":2,"first_tick":7219}],"total":3,"has_next":true}"""
        }) { store, requests ->
            val output = store.conditions("message", "can't attack players", 1)
            assertContains(output, "every revision, message can't attack players, 1 of 3 recordings")
            assertContains(output, "more on page 2")
            assertContains(output, "25ee7e2c938049d0ade9f3f30c1a6a88 rev 241")
            assertEquals(null, requests.single().parameters["revision"])
        }

    @Test
    fun `a search that took too long is an error and not an empty answer`() {
        var busy = true
        withSite(
            { if ("revision" in it.parameters) NO_HITS else ATTACK_PLAYERS },
            status = {
                if (busy && "revision" !in it.parameters) {
                    HttpStatusCode.ServiceUnavailable
                } else {
                    HttpStatusCode.OK
                }
            },
        ) { store, _ ->
            val refused =
                assertFailsWith<IllegalStateException> { store.search("attack", null, page = 1) }
            assertContains(refused.message.orEmpty(), "503")
            busy = false
            assertContains(store.search("attack", null, page = 1), "t7219")
        }
    }

    private fun withSite(
        body: (Url) -> String,
        status: (Url) -> HttpStatusCode = { HttpStatusCode.OK },
        test: suspend (RecordingStore, List<Url>) -> Unit,
    ) = runBlocking {
        val root = Files.createTempDirectory("rsprox-site-root")
        Files.writeString(root.resolve("game.yml"), "revision: 243\n")
        val requests = mutableListOf<Url>()
        val engine =
            MockEngine { request ->
                requests += request.url
                respond(content = body(request.url), status = status(request.url))
            }
        HttpClient(engine).use { client ->
            test(RecordingStore(client, Files.createTempDirectory("rsprox-site"), root), requests)
        }
    }

    @Test
    fun `special worlds and other revisions are found but prove nothing`() = runBlocking {
        val dataDir = Files.createTempDirectory("rsprox-proof")
        val root = Files.createTempDirectory("rsprox-proof-root")
        Files.writeString(root.resolve("game.yml"), "revision: 243\n")
        val recordings = dataDir.resolve("recordings")
        writeRecording(recordings, "a", 243, "Hans|Hello.", worldFlags = DEADMAN_WORLD)
        writeRecording(recordings, "b", 242, "Hans|Hello.")
        val engine =
            MockEngine {
                respond(
                    content = """{"results":[]}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        HttpClient(engine).use { client ->
            val store = RecordingStore(client, dataDir, root)
            val all = store.search("hello", kind = null, page = 1)
            assertContains(all, "[2x] b rev 242; a rev 243 deadman, supplementary")
            assertContains(store.searchProof("hello"), RecordingStore.NO_SEARCH_HITS)
            writeRecording(recordings, "c", 243, "Hans|Hello.")
            assertContains(store.searchProof("hello"), "Hans: Hello. [1x] c rev 243")
            assertEquals(true, store.provesNormalWorld("c rev 243 normal"))
            assertEquals(false, store.provesNormalWorld("b rev 242 normal"))
            assertEquals(false, store.provesNormalWorld("a rev 243 deadman supplementary world"))
        }
    }

    @Test
    fun `dialogue extract lists conversation highlights`() = runBlocking {
        val dataDir = Files.createTempDirectory("rsprox-dialogue")
        val root = Files.createTempDirectory("rsprox-dialogue-root")
        Files.writeString(root.resolve("game.yml"), "revision: 243\n")
        val id = "abcdabcdabcdabcdabcdabcdabcdabcd"
        val engine =
            MockEngine {
                respond(
                    content =
                        """{"recording":{"name":"$id","revision":243,"world_type":"normal"},""" +
                            """"citation":"cite","highlights":{"conversations":[""" +
                            """{"from":10,"to":18,"text":"Hans: Hello there."}]}}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        HttpClient(engine).use { client ->
            val store = RecordingStore(client, dataDir, root)
            val output = store.dialogue(id, from = null, to = null)
            assertContains(output, "Hans: Hello there.")
            assertContains(output, "t10-18")
        }
    }

    @Test
    fun `incomplete archive still caches and reuses the recording api`() = runBlocking {
        val dataDir = Files.createTempDirectory("rsprox-partial")
        val root = Files.createTempDirectory("rsprox-partial-root")
        Files.writeString(root.resolve("game.yml"), "revision: 243\n")
        val id = "abcdabcdabcdabcdabcdabcdabcdabcd"
        val recordings = dataDir.resolve("recordings")
        Files.createDirectories(recordings.resolve(id))
        Files.write(
            recordings.resolve(id).resolve("recording.bin"),
            RecordingDecoderTest().sample243(),
        )
        var hits = 0
        val engine =
            MockEngine {
                hits++
                respond(
                    content =
                        """{"recording":{"name":"$id","revision":243,"world_type":"normal"},""" +
                            """"highlights":{"conversations":[""" +
                            """{"from":10,"to":18,"text":"Hans: Hello there."}]}}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        HttpClient(engine).use { client ->
            val store = RecordingStore(client, dataDir, root)
            val first = store.get(id, from = null, to = null)
            val second = store.get(id, from = null, to = null)
            assertContains(first, "Hans: Hello there.")
            assertContains(first, "rsprox.com")
            assertEquals(first, second)
            assertEquals(1, hits)
            assertEquals(true, Files.isRegularFile(recordings.resolve(id).resolve("summary.json")))
        }
    }

    @Test
    fun `incomplete archive caches search and conditions`() = runBlocking {
        val dataDir = Files.createTempDirectory("rsprox-api-cache")
        val root = Files.createTempDirectory("rsprox-api-cache-root")
        Files.writeString(root.resolve("game.yml"), "revision: 243\n")
        val id = "abcdabcdabcdabcdabcdabcdabcdabcd"
        var hits = 0
        val engine =
            MockEngine { request ->
                hits++
                val path = request.url.encodedPath
                val body =
                    if (path.contains("/search")) {
                        """{"results":[{"recording":"$id","tick":12,"kind":"quest_var",""" +
                            """"text":"Hans"}],"count_capped":false}"""
                    } else {
                        """
                        {"results":[{"name":"$id","revision":243,
                        "world":301,"world_type":"normal","duration_ticks":100,"matches":4,
                        "first_tick":12,"auto_description":"Talked to Hans."}],
                        "total":1,"has_next":false}
                        """.trimIndent()
                    }
                respond(
                    content = body,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        HttpClient(engine).use { client ->
            val store = RecordingStore(client, dataDir, root)
            val search = store.search("hans", kind = "quest_var", page = 1)
            val conditions = store.conditions("npc", "hans", 1)
            assertEquals(search, store.search("hans", kind = "quest_var", page = 1))
            assertEquals(conditions, store.conditions("npc", "hans", 1))
            assertEquals(2, hits)
        }
    }

    @Test
    fun `full local archive never asks rsprox`() = runBlocking {
        val dataDir = Files.createTempDirectory("rsprox-local-only")
        val root = Files.createTempDirectory("rsprox-local-only-root")
        Files.writeString(root.resolve("game.yml"), "revision: 243\n")
        val recordings = dataDir.resolve("recordings")
        writeRecording(recordings, "abcdabcdabcdabcdabcdabcdabcdabcd", 243, "Hans|Hello.")
        Files.createDirectories(dataDir)
        Files.writeString(
            dataDir.resolve("recordings-state.json"),
            """{"checkedAt":"2026-01-01T00:00:00Z","downloadedAll":true}""",
        )
        var hits = 0
        val engine =
            MockEngine {
                hits++
                respond(
                    content = """{"results":[]}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        HttpClient(engine).use { client ->
            val store = RecordingStore(client, dataDir, root)
            store.sync(force = true)
            assertContains(store.list(null, null, 1, 25), "local archive")
            assertContains(store.search("hello", kind = null, page = 1), "Hans: Hello.")
            store.conditions("npc", "hans", 1)
            store.downloadAllBins()
            assertEquals(0, hits)
        }
    }

    @Test
    fun `conditions are formatted like a recording list`() = runBlocking {
        val dataDir = Files.createTempDirectory("rsprox-cond")
        val root = Files.createTempDirectory("rsprox-cond-root")
        Files.writeString(root.resolve("game.yml"), "revision: 243\n")
        val engine =
            MockEngine {
                respond(
                    content =
                        """
                        {"results":[{"name":"abcdabcdabcdabcdabcdabcdabcdabcd","revision":243,
                        "world":301,"world_type":"normal","duration_ticks":100,"matches":4,
                        "first_tick":12,"auto_description":"Talked to Hans."}],
                        "total":1,"has_next":false}
                        """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        HttpClient(engine).use { client ->
            val store = RecordingStore(client, dataDir, root)
            val output = store.conditions("npc", "hans", 1)
            assertContains(output, "npc hans")
            assertContains(output, "abcdabcdabcdabcdabcdabcdabcdabcd rev 243")
            assertContains(output, "world 301 normal")
            assertContains(output, "Talked to Hans.")
            assertContains(output, "first t12")
        }
    }

    private companion object {
        private const val NO_HITS =
            """{"results":[],"count":0,"count_capped":false,"has_next":false}"""
        private const val ATTACK_HIT =
            """{"recording":"25ee7e2c938049d0ade9f3f30c1a6a88","tick":7219,"kind":"message",
                "text":"You can't attack players when you're not in the Wilderness."}"""
        private const val ATTACK_PLAYERS =
            """{"results":[$ATTACK_HIT],"count":1,"count_capped":false,"has_next":false}"""
    }
}
