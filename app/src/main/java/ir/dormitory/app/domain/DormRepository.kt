package ir.dormitory.app.domain

import kotlinx.coroutines.flow.Flow

// A successful login issues a new repository bound to one principal.
// A closed repository is never reused, even after logging in with the same ID.
interface DormRepository {
    val user: Student
    val directory: List<Student>
    fun lookup(rawId: String): Student?
    suspend fun create(ids: List<String>, submissionKey: String): CreateResult
    fun inbox(): Flow<List<InviteRow>>
    fun mine(): Flow<List<RequestRow>>
    fun details(requestId: Long): Flow<DetailsResult>
    suspend fun respond(id: Long, reply: Reply): ReplyResult
    fun logout()
}

fun interface AccountStore {
    suspend fun login(rawId: String): DormRepository?
}
