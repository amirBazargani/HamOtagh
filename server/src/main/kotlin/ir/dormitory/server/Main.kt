package ir.dormitory.server

import com.sun.net.httpserver.*
import ir.dormitory.app.domain.*
import org.json.*
import java.io.File
import java.net.*
import java.net.http.*
import java.time.*
import java.util.Base64
import java.util.concurrent.Executors

fun interface IdentityProvider {
    fun studentId(token: String): String?
}

// OAuth 2.0 token introspection (RFC 7662). Only an active university token can select a student.
class University(
    private val endpoint: URI, private val audience: String, private val issuer: String,
    private val subjects: Map<String, Student>, credentials: String,
) : IdentityProvider {
    private val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()
    private val basic = Base64.getEncoder().encodeToString(credentials.toByteArray())

    init { require(endpoint.scheme == "https" && endpoint.host != null) }

    override fun studentId(token: String): String? {
        val form = "token=" + URLEncoder.encode(token, Charsets.UTF_8)
        val request = HttpRequest.newBuilder(endpoint).timeout(Duration.ofSeconds(8))
            .header("Authorization", "Basic $basic")
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(form)).build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() != 200) throw Problem(503)
        return resolve(JSONObject(response.body()))
    }

    internal fun resolve(claims: JSONObject): String? {
        if (!claims.optBoolean("active") || claims.optString("iss") != issuer) return null
        if (claims.optLong("exp") <= Instant.now().epochSecond) return null
        val audiences = claims.optJSONArray("aud")?.toList() ?: listOf(claims.optString("aud"))
        if (audience !in audiences || "dorm" !in claims.optString("scope").split(" ")) return null
        return subjects[claims.optString("sub")]?.studentId
    }
}

class DormService(private val db: Database, private val identity: IdentityProvider, port: Int) : AutoCloseable {
    private val workers = Executors.newFixedThreadPool(6)
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", port), 32).apply {
        executor = workers
        createContext("/") { exchange ->
            val (code, json) = try {
                200 to route(exchange)
            } catch (error: Problem) {
                error.status to JSONObject()
            } catch (_: JSONException) {
                400 to JSONObject()
            } catch (_: Exception) {
                503 to JSONObject()
            }
            exchange.use {
                val bytes = json.toString().toByteArray()
                it.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
                it.responseHeaders.add("Cache-Control", "no-store")
                it.sendResponseHeaders(code, bytes.size.toLong())
                it.responseBody.write(bytes)
            }
        }
        start()
    }
    val port: Int get() = server.address.port

    private fun route(exchange: HttpExchange): JSONObject {
        val auth = exchange.requestHeaders.getFirst("Authorization") ?: throw Problem(401)
        if (!auth.startsWith("Bearer ") || auth.length <= 7) throw Problem(401)
        val me = identity.studentId(auth.substring(7)) ?: throw Problem(401)
        if (db.students.none { it.studentId == me }) throw Problem(401)
        val path = exchange.requestURI.path
        val match = Regex("/requests/([0-9]+)(/reply)?").matchEntire(path)
        val id = match?.groupValues?.get(1)?.toLongOrNull()
        val json = JSONObject()
        if (exchange.requestMethod == "GET") return when {
            path == "/me" -> json.put("studentId", me).put("directory", JSONArray(db.students.map {
                JSONObject().put("studentId", it.studentId).put("name", it.name)
            }))
            path == "/me/invitations" -> json.put("items", db.inbox(me))
            path == "/me/requests" -> json.put("items", db.mine(me))
            id != null && !path.endsWith("/reply") -> db.details(me, id)
            else -> throw Problem(404)
        }
        if (exchange.requestMethod != "POST") throw Problem(405)
        val bytes = exchange.requestBody.readNBytes(65537)
        if (bytes.size > 65536) throw Problem(413)
        val body = JSONObject(String(bytes, Charsets.UTF_8))
        return when {
            path == "/requests" -> {
                val key = exchange.requestHeaders.getFirst("Idempotency-Key") ?: throw Problem(400)
                val guests = body.getJSONArray("ids")
                json.put("id", db.create(me, key, List(guests.length()) { guests.getString(it) }))
            }
            id != null && path.endsWith("/reply") -> {
                val reply = Reply.entries.find { it.name == body.getString("reply") } ?: throw Problem(422)
                db.respond(me, id, reply)
                json.put("ok", true)
            }
            else -> throw Problem(404)
        }
    }

    override fun close() {
        server.stop(0)
        workers.shutdownNow()
        db.close()
    }
}

fun main() {
    fun env(key: String) = requireNotNull(System.getenv(key)?.takeIf { it.isNotBlank() }) { "Missing $key" }
    val mapping = JSONObject(File(env("DORM_ROSTER")).readText())
    val people = mapping.keySet().associateWith { sub ->
        val person = mapping.getJSONObject(sub)
        Student(person.getString("studentId"), person.getString("name"))
    }
    val identity = University(URI(env("DORM_INTROSPECTION")), env("DORM_AUDIENCE"),
        env("DORM_ISSUER"), people, env("DORM_CREDENTIALS"))
    val service = DormService(Database(env("DORM_DB"), people.values.toList()), identity, 9090)
    Runtime.getRuntime().addShutdownHook(Thread { service.close() })
    println("Dormitory listening on loopback port 9090. Use a TLS reverse proxy.")
}
