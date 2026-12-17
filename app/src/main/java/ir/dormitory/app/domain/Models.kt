package ir.dormitory.app.domain

data class Student(val studentId: String, val name: String) {
    init { require(name.isNotBlank()) }
}

enum class Reply { PENDING, ACCEPTED, REJECTED }
enum class Summary { WAITING, ALL_ACCEPTED, HAS_REJECTION }

data class Member(val student: Student, val reply: Reply, val answeredAt: Long? = null)
data class InviteRow(
    val requestId: Long,
    val owner: Student,
    val guests: Int,
    val reply: Reply,
    val createdAt: Long,
    val answeredAt: Long?,
)
data class Counts(val guests: Int, val answered: Int, val accepted: Int, val summary: Summary)
data class RequestRow(val id: Long, val createdAt: Long, val counts: Counts)
data class RequestDetails(val id: Long, val createdAt: Long, val members: List<Member>) {
    val counts = GroupRules.summarize(members.map { it.reply })
}

enum class Issue { EMPTY, NOT_NUMERIC, UNKNOWN, SELF, DUPLICATE, TOO_FEW, TOO_MANY }
data class Validation(val ids: List<String>, val errors: Map<Int, Issue>, val groupError: Issue?) {
    val valid get() = errors.isEmpty() && groupError == null
}
sealed interface CreateResult {
    data class Saved(val id: Long) : CreateResult
    data class Invalid(val problems: Validation) : CreateResult
    data object Failed : CreateResult
}
sealed interface DetailsResult {
    data class Found(val details: RequestDetails) : DetailsResult
    data object Unavailable : DetailsResult
}
enum class ReplyResult { SAVED, UNAVAILABLE, FAILED }
