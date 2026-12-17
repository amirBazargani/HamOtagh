package ir.dormitory.app

import androidx.room.Room
import ir.dormitory.app.data.local.*
import ir.dormitory.app.data.repository.LocalAccounts
import ir.dormitory.app.domain.*
import ir.dormitory.app.domain.Reply.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LocalAccountsTest {
    private lateinit var db: DormDatabase
    private val context get() = RuntimeEnvironment.getApplication()
    private val store get() = LocalAccounts(db) { 123456L }

    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(context, DormDatabase::class.java).build()
    }
    @After fun close() { db.close() }

    private suspend fun login(number: String) = requireNotNull(store.login(number))
    private suspend fun DormRepository.send(vararg ids: String) =
        (create(ids.toList(), UUID.randomUUID().toString()) as CreateResult.Saved).id
    private suspend fun DormRepository.read(id: Long) =
        (details(id).first() as DetailsResult.Found).details

    @Test fun t01to04OwnerAndTwoIndependentGuests() = runBlocking {
        login("۱۰۰۱").logout()
        val sara = login("۱۰۰۱")
        assertEquals(Student("1001", "سارا"), sara.user)
        val id = sara.send("1002", "1003")
        assertEquals(Counts(2, 0, 0, Summary.WAITING), sara.read(id).counts)
        assertTrue(sara.read(id).members.all { it.answeredAt == null })
        sara.logout()
        val nima = login("1002")
        assertEquals(PENDING, nima.inbox().first().single().reply)
        assertEquals(ReplyResult.SAVED, nima.respond(id, ACCEPTED))
        assertEquals(ACCEPTED, nima.inbox().first().single().reply)
        assertEquals(Counts(2, 1, 1, Summary.WAITING), login("1001").read(id).counts)
        nima.logout()
        assertEquals(ReplyResult.SAVED, login("1003").respond(id, REJECTED))
        val result = login("1001").read(id)
        assertEquals(listOf(ACCEPTED, REJECTED), result.members.map { it.reply })
        assertTrue(result.members.all { it.answeredAt == 123456L })
        assertEquals(Counts(2, 2, 1, Summary.HAS_REJECTION), result.counts)
    }

    @Test fun t06and07RejectionDoesNotBlockAnotherGuest() = runBlocking {
        val owner = login("1001")
        val nima = login("1002")
        val first = owner.send("1002")
        val second = owner.send("1002", "1003")
        nima.respond(first, ACCEPTED)
        nima.respond(second, REJECTED)
        assertEquals(ReplyResult.SAVED, login("1003").respond(second, ACCEPTED))
        assertEquals(Summary.ALL_ACCEPTED, owner.read(first).counts.summary)
        assertEquals(Summary.HAS_REJECTION, owner.read(second).counts.summary)
        assertEquals(listOf(second, first), owner.mine().first().map { it.id })
        assertEquals(listOf(second, first), nima.inbox().first().map { it.requestId })
    }

    @Test fun t08to10ValidateAtStorageBoundary() = runBlocking {
        listOf("", "12x", "9999").forEach { assertNull(store.login(it)) }
        val ava = login(" ٠۱۰۶ ")
        assertEquals(Student("0106", "آوا"), ava.user)
        listOf(emptyList(), listOf("0106"), listOf("9999"), listOf("1002", "۱۰۰۲")).forEach {
            assertTrue(ava.create(it, "x") is CreateResult.Invalid)
        }
        assertTrue(ava.mine().first().isEmpty())
    }

    @Test fun t11ProtectReadsAndWrites() = runBlocking {
        val id = login("1001").send("1002")
        val stranger = login("1004")
        assertEquals(DetailsResult.Unavailable, stranger.details(id).first())
        assertEquals(DetailsResult.Unavailable, stranger.details(-42).first())
        assertEquals(ReplyResult.UNAVAILABLE, stranger.respond(id, ACCEPTED))
        val guest = login("1002")
        assertEquals(ReplyResult.UNAVAILABLE, guest.respond(id, PENDING))
        assertEquals(PENDING, guest.inbox().first().single().reply)
        assertTrue(stranger.inbox().first().isEmpty())
        assertTrue(stranger.mine().first().isEmpty())
        assertEquals(DetailsResult.Unavailable, guest.details(id).first())
    }

    @Test fun t12ConcurrentSendAndOppositeReplies() = runBlocking {
        val owner = login("1001")
        val ids = List(2) { async(Dispatchers.IO) { owner.create(listOf("1002"), "same-form") } }.awaitAll()
        val id = owner.mine().first().single().id
        assertTrue(ids.all { it == CreateResult.Saved(id) })
        assertEquals(CreateResult.Failed, owner.create(listOf("1003"), "same-form"))
        val guest = login("1002")
        val attempts = listOf(ACCEPTED, REJECTED).map { reply ->
            async(Dispatchers.IO) { reply to guest.respond(id, reply) }
        }.awaitAll()
        val winner = attempts.single { it.second == ReplyResult.SAVED }.first
        assertEquals(1, attempts.count { it.second == ReplyResult.UNAVAILABLE })
        assertEquals(winner, owner.read(id).members.single().reply)
    }

    @Test fun t13FailureOnSecondInsertRollsEverythingBack() = runBlocking {
        val owner = login("1001")
        withContext(Dispatchers.IO) {
            db.openHelper.writableDatabase.execSQL("""
                CREATE TRIGGER break_second BEFORE INSERT ON Invitation WHEN NEW.inviteeId = '1003'
                BEGIN SELECT RAISE(ABORT, 'test only'); END
            """)
        }
        assertEquals(CreateResult.Failed, owner.create(listOf("1002", "1003"), "retry"))
        assertNull(db.dorm().previous("1001", "retry"))
        assertTrue(login("1002").inbox().first().isEmpty())
        withContext(Dispatchers.IO) { db.openHelper.writableDatabase.execSQL("DROP TRIGGER break_second") }
        assertTrue(owner.create(listOf("1002", "1003"), "retry") is CreateResult.Saved)
    }

    @Test fun t14LogoutTerminatesExistingFlowsAndSession() = runBlocking {
        val owner = login("1001")
        val started = CompletableDeferred<Unit>()
        val observer = async { owner.mine().onEach { started.complete(Unit) }.toList() }
        started.await()
        owner.logout()
        assertEquals(1, withTimeout(3000) { observer.await() }.size)
        assertNull(owner.lookup("1002"))
        assertEquals(CreateResult.Failed, owner.create(listOf("1002"), "late"))
        assertNull(owner.mine().firstOrNull())
    }

    @Test fun t05ReopenDiskWithoutReseedingOverExistingData() = runBlocking {
        db.close()
        val path = "persistence-" + UUID.randomUUID() + ".db"
        fun open() = Room.databaseBuilder(context, DormDatabase::class.java, path).build()
        try {
            db = open()
            val id = login("1001").send("1002", "1003")
            login("1002").respond(id, ACCEPTED)
            login("1003").respond(id, REJECTED)
            db.close()
            db = open()
            val result = login("1001").read(id)
            assertEquals(id, result.id)
            assertEquals(listOf(ACCEPTED, REJECTED), result.members.map { it.reply })
            assertEquals(6, db.dorm().directory().size)
        } finally {
            db.close()
            context.deleteDatabase(path)
        }
    }
}
