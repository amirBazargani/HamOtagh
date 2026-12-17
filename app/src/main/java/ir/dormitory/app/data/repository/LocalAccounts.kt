package ir.dormitory.app.data.repository

import androidx.room.withTransaction
import ir.dormitory.app.data.local.*
import ir.dormitory.app.domain.*
import kotlinx.coroutines.flow.map

class LocalAccounts(
    private val db: DormDatabase,
    private val now: () -> Long = System::currentTimeMillis,
) : AccountStore {
    override suspend fun login(rawId: String): DormRepository? {
        val id = GroupRules.normalize(rawId)
        if (!GroupRules.isNumber(id)) return null
        val directory = db.withTransaction {
            db.dorm().seed(demoStudents.map { StudentRecord(it.studentId, it.name) })
            db.dorm().directory().map(StudentRecord::student)
        }
        val owner = directory.find { it.studentId == id } ?: return null
        return LocalSession(owner, directory, db, now)
    }
}

private class LocalSession(
    user: Student, directory: List<Student>, private val db: DormDatabase, private val now: () -> Long,
) : SessionRepository(user, directory) {
    private val dao = db.dorm()
    private val me = user.studentId

    override suspend fun create(ids: List<String>, submissionKey: String): CreateResult =
        guarded(CreateResult.Failed) {
            db.withTransaction {
                check(active && submissionKey.isNotBlank())
                val people = dao.directory().map(StudentRecord::student)
                check(people.any { it.studentId == me })
                val check = GroupRules.validate(me, ids, people)
                if (!check.valid) return@withTransaction CreateResult.Invalid(check)

                // Retrying the same submission is safe, even if its first result was lost.
                val previous = dao.previous(me, submissionKey)
                if (previous != null) {
                    check(dao.guestIds(previous) == check.ids.sorted())
                    return@withTransaction CreateResult.Saved(previous)
                }
                val id = dao.insertRequest(DormRequest(ownerId = me, createdAt = now(), submissionKey = submissionKey))
                dao.insertInvites(check.ids.map { Invitation(id, it) })
                check(active)
                CreateResult.Saved(id)
            }
        }

    override fun inbox() = scoped(dao.inbox(me).map { rows -> rows.map(InvitationView::model) })
    override fun mine() = scoped(dao.mine(me).map { rows -> rows.map(RequestView::model) })
    override fun details(requestId: Long) = scoped(dao.members(me, requestId).map { rows ->
        if (rows.isEmpty()) DetailsResult.Unavailable
        else DetailsResult.Found(RequestDetails(requestId, rows.first().createdAt, rows.map {
            Member(it.guest.student(), it.reply, it.answeredAt)
        }))
    })

    override suspend fun respond(id: Long, reply: Reply): ReplyResult = guarded(ReplyResult.FAILED) {
        if (!GroupRules.decisionAllowed(reply)) return@guarded ReplyResult.UNAVAILABLE
        db.withTransaction {
            check(active)
            val changed = dao.decide(me, id, reply, now())
            check(active)
            if (changed == 1) ReplyResult.SAVED else ReplyResult.UNAVAILABLE
        }
    }
}
