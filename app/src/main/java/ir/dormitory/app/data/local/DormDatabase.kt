package ir.dormitory.app.data.local

import androidx.room.*
import ir.dormitory.app.domain.Reply
import kotlinx.coroutines.flow.Flow

@Database(entities = [StudentRecord::class, DormRequest::class, Invitation::class], version = 1)
abstract class DormDatabase : RoomDatabase() {
    abstract fun dorm(): DormDao
}

@Dao
interface DormDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun seed(students: List<StudentRecord>)

    @Query("SELECT * FROM Student ORDER BY studentId")
    suspend fun directory(): List<StudentRecord>

    @Insert suspend fun insertRequest(request: DormRequest): Long
    @Insert suspend fun insertInvites(rows: List<Invitation>)

    @Query("SELECT id FROM DormRequest WHERE ownerId = :owner AND submissionKey = :key")
    suspend fun previous(owner: String, key: String): Long?

    @Query("SELECT inviteeId FROM Invitation WHERE requestId = :id ORDER BY inviteeId")
    suspend fun guestIds(id: Long): List<String>

    @Query("""
        SELECT i.requestId, s.studentId, s.name, r.createdAt, i.reply, i.answeredAt,
               (SELECT COUNT(*) FROM Invitation x WHERE x.requestId = r.id) AS guests
          FROM Invitation i JOIN DormRequest r ON i.requestId = r.id
          JOIN Student s ON r.ownerId = s.studentId
         WHERE i.inviteeId = :me ORDER BY r.createdAt DESC, r.id DESC
    """)
    fun inbox(me: String): Flow<List<InvitationView>>

    @Query("""
        SELECT r.id, r.createdAt, COUNT(*) AS guests,
               SUM(i.reply != 'PENDING') AS answered, SUM(i.reply = 'ACCEPTED') AS accepted
          FROM DormRequest r JOIN Invitation i ON i.requestId = r.id
         WHERE r.ownerId = :me GROUP BY r.id ORDER BY r.createdAt DESC, r.id DESC
    """)
    fun mine(me: String): Flow<List<RequestView>>

    @Query("""
        SELECT r.createdAt, s.studentId, s.name, i.reply, i.answeredAt
          FROM DormRequest r JOIN Invitation i ON i.requestId = r.id
          JOIN Student s ON s.studentId = i.inviteeId
         WHERE r.id = :id AND r.ownerId = :me ORDER BY i.rowid
    """)
    fun members(me: String, id: Long): Flow<List<MemberView>>

    @Query("""
        UPDATE Invitation SET reply = :decision, answeredAt = :now
         WHERE requestId = :id AND inviteeId = :me AND reply = 'PENDING'
           AND :decision IN ('ACCEPTED', 'REJECTED')
    """)
    suspend fun decide(me: String, id: Long, decision: Reply, now: Long): Int
}
