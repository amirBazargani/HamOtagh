package ir.dormitory.app.data.remote

import ir.dormitory.app.data.repository.SessionRepository
import ir.dormitory.app.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.json.*
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

private class ApiFailure(val code: Int) : IOException()

private class Api(private val url: String, private val token: String) {
    suspend fun call(path: String, body: JSONObject? = null, key: String? = null) =
        withContext(Dispatchers.IO) {
            val connection = URL(url.trimEnd('/') + path).openConnection() as HttpURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = 10_000
                connection.readTimeout = 15_000
                connection.useCaches = false
                connection.setRequestProperty("Authorization", "Bearer $token")
                if (key != null) connection.setRequestProperty("Idempotency-Key", key)
                if (body != null) {
                    connection.requestMethod = "POST"
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.outputStream.use { it.write(body.toString().toByteArray()) }
                }
                if (connection.responseCode != 200) throw ApiFailure(connection.responseCode)
                JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            } finally {
                connection.disconnect()
            }
        }
}

// Credentials are held only by this session. Plain HTTP is permitted only for JVM loopback tests.
class RemoteAccounts(private val baseUrl: String) {
    init {
        val url = URL(baseUrl)
        require(url.protocol == "https" || (url.protocol == "http" && url.host == "127.0.0.1"))
        require(url.userInfo == null && url.query == null && url.ref == null)
    }

    suspend fun connect(accessToken: String): DormRepository {
        require(accessToken.isNotBlank())
        val api = Api(baseUrl, accessToken)
        val me = api.call("/me")
        val students = me.getJSONArray("directory").read { it.student() }
        val user = students.single { it.studentId == me.getString("studentId") }
        return RemoteSession(user, students, api)
    }
}

private fun <T> JSONArray.read(block: (JSONObject) -> T) = List(length()) { block(getJSONObject(it)) }
private fun JSONObject.student() = Student(getString("studentId"), getString("name"))
private fun JSONObject.reply() = Reply.valueOf(getString("reply"))
private fun JSONObject.time() = if (isNull("answeredAt")) null else getLong("answeredAt")

private class RemoteSession(user: Student, directory: List<Student>, private val api: Api) :
    SessionRepository(user, directory) {
    private val changes = MutableStateFlow(0)

    override suspend fun create(ids: List<String>, submissionKey: String): CreateResult =
        guarded(CreateResult.Failed) {
            val validation = GroupRules.validate(user.studentId, ids, directory)
            if (!validation.valid) return@guarded CreateResult.Invalid(validation)
            val body = JSONObject().put("ids", JSONArray(validation.ids))
            val saved = api.call("/requests", body, submissionKey)
            changes.update { it + 1 }
            CreateResult.Saved(saved.getLong("id"))
        }

    override fun inbox() = scoped(changes.map {
        api.call("/me/invitations").getJSONArray("items").read { row ->
            InviteRow(
                row.getLong("id"), Student(row.getString("owner"), row.getString("name")),
                row.getInt("guests"), row.reply(), row.getLong("createdAt"), row.time(),
            )
        }
    })

    override fun mine() = scoped(changes.map {
        api.call("/me/requests").getJSONArray("items").read { row ->
            RequestRow(row.getLong("id"), row.getLong("createdAt"), GroupRules.counts(
                row.getInt("guests"), row.getInt("answered"), row.getInt("accepted")
            ))
        }
    })

    override fun details(requestId: Long) = scoped(changes.map {
        try {
            val row = api.call("/requests/$requestId")
            val members = row.getJSONArray("members").read { member ->
                Member(member.student(), member.reply(), member.time())
            }
            DetailsResult.Found(RequestDetails(requestId, row.getLong("createdAt"), members))
        } catch (error: ApiFailure) {
            if (error.code == 404) DetailsResult.Unavailable else throw error
        }
    })

    override suspend fun respond(id: Long, reply: Reply): ReplyResult = guarded(ReplyResult.FAILED) {
        if (!GroupRules.decisionAllowed(reply)) return@guarded ReplyResult.UNAVAILABLE
        try {
            api.call("/requests/$id/reply", JSONObject().put("reply", reply.name))
            changes.update { it + 1 }
            ReplyResult.SAVED
        } catch (error: ApiFailure) {
            if (error.code == 409) ReplyResult.UNAVAILABLE else throw error
        }
    }
}
