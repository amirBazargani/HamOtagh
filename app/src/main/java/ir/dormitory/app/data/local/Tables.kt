package ir.dormitory.app.data.local

import androidx.room.*
import ir.dormitory.app.domain.*

@Entity(tableName = "Student")
data class StudentRecord(@PrimaryKey val studentId: String, val name: String) {
    fun student() = Student(studentId, name)
}

@Entity(
    foreignKeys = [ForeignKey(StudentRecord::class, ["studentId"], ["ownerId"])],
    indices = [Index("ownerId", "createdAt"), Index("ownerId", "submissionKey", unique = true)]
)
data class DormRequest(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: String,
    val createdAt: Long,
    val submissionKey: String,
)

@Entity(
    primaryKeys = ["requestId", "inviteeId"],
    foreignKeys = [
        ForeignKey(DormRequest::class, ["id"], ["requestId"]),
        ForeignKey(StudentRecord::class, ["studentId"], ["inviteeId"]),
    ],
    indices = [Index("inviteeId")],
)
data class Invitation(
    val requestId: Long,
    val inviteeId: String,
    @ColumnInfo(defaultValue = "'PENDING'") val reply: Reply = Reply.PENDING,
    val answeredAt: Long? = null,
)

data class InvitationView(
    val requestId: Long, @Embedded val owner: StudentRecord, val guests: Int,
    val reply: Reply, val createdAt: Long, val answeredAt: Long?,
) {
    fun model() = InviteRow(requestId, owner.student(), guests, reply, createdAt, answeredAt)
}

data class RequestView(
    val id: Long, val createdAt: Long, val guests: Int, val answered: Int, val accepted: Int,
) {
    fun model() = RequestRow(id, createdAt, GroupRules.counts(guests, answered, accepted))
}

data class MemberView(
    val createdAt: Long, @Embedded val guest: StudentRecord, val reply: Reply, val answeredAt: Long?,
)
