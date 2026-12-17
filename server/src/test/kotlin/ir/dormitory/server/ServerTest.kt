package ir.dormitory.server

import ir.dormitory.app.data.remote.RemoteAccounts
import ir.dormitory.app.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*
import java.net.URI
import java.time.Instant
import java.util.UUID

class ServerTest {
    private val people = listOf(Student("1001","سارا"), Student("1002","نیما"), Student("1003","رها"))
    private val identities = people.associateBy { UUID.randomUUID().toString() }

    @Test fun separateClientsShareOneRequestOnlyThroughTheServer() = runBlocking {
        val service = DormService(Database(":memory:", people), { key -> identities[key]?.studentId }, 0)
        val address = "http://127.0.0.1:" + service.port
        try {
            val clients = identities.keys.map { RemoteAccounts(address).connect(it) }
            val (owner, guest, stranger) = clients
            assertTrue(runCatching { RemoteAccounts(address).connect("1001") }.isFailure)
            val sent = owner.create(listOf("۱۰۰۲"), "form-1") as CreateResult.Saved
            assertEquals(sent, owner.create(listOf("1002"), "form-1"))
            assertEquals(CreateResult.Failed, owner.create(listOf("1003"), "form-1"))
            assertEquals(1, owner.mine().first().size)
            assertEquals(Reply.PENDING, guest.inbox().first().single().reply)
            assertEquals(DetailsResult.Unavailable, guest.details(sent.id).first())
            assertTrue(stranger.inbox().first().isEmpty())
            assertEquals(ReplyResult.UNAVAILABLE, stranger.respond(sent.id, Reply.ACCEPTED))
            assertEquals(ReplyResult.SAVED, guest.respond(sent.id, Reply.ACCEPTED))
            assertEquals(ReplyResult.UNAVAILABLE, guest.respond(sent.id, Reply.REJECTED))
            assertEquals(Reply.ACCEPTED, guest.inbox().first().single().reply)
            val result = owner.details(sent.id).first() as DetailsResult.Found
            assertEquals(Summary.ALL_ACCEPTED, result.details.counts.summary)
            assertTrue(result.details.members.single().answeredAt != null)
            clients.forEach { it.logout() }
        } finally {
            service.close()
        }
        assertTrue(runCatching { RemoteAccounts(address).connect(identities.keys.first()) }.isFailure)
    }

    @Test fun issuerAudienceExpiryScopeAndSubjectAreMandatory() {
        val auth = University(URI("https://example.invalid/introspection"), "api", "campus",
            mapOf("subject" to people.first()), UUID.randomUUID().toString())
        fun claims() = JSONObject().put("iss","campus").put("aud","api").put("scope","profile dorm")
            .put("sub","subject").put("active",true).put("exp", Instant.now().epochSecond + 120)
        assertEquals("1001", auth.resolve(claims()))
        for (field in listOf("iss","aud","scope","sub","active","exp")) {
            assertNull(auth.resolve(claims().apply { remove(field) }))
        }
        assertNull(auth.resolve(claims().put("exp", 1)))
        assertNull(auth.resolve(claims().put("active", false)))
        assertNull(auth.resolve(claims().put("sub", "1001")))
    }

    @Test fun rejectInvalidGroupsBeforeInsertion() {
        Database(":memory:", people).use { db ->
            for (bad in listOf(emptyList(), listOf("1001"), listOf("1002","۱۰۰۲"), listOf("9999"))) {
                assertThrows(Problem::class.java) { db.create("1001", "invalid", bad) }
            }
            assertEquals(0, db.mine("1001").length())
        }
    }
}
