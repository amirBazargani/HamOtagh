package ir.dormitory.server

import ir.dormitory.app.domain.*
import org.json.JSONArray
import org.json.JSONObject
import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet

internal class Problem(val status: Int) : Exception()

/** A single connection keeps the prototype's writes serialized. No network I/O inside this lock. */
class Database(file: String, val students: List<Student>) : AutoCloseable {
    private val db: Connection = DriverManager.getConnection("jdbc:sqlite:$file")
    private val directory = students.associateBy(Student::studentId)

    init {
        require(directory.size == students.size && students.all { GroupRules.isNumber(it.studentId) })
        db.createStatement().use { sql ->
            sql.execute("PRAGMA foreign_keys=ON")
            sql.execute("PRAGMA busy_timeout=5000")
            sql.execute("CREATE TABLE IF NOT EXISTS student (id TEXT PRIMARY KEY, name TEXT NOT NULL)")
            sql.execute("""CREATE TABLE IF NOT EXISTS request (
                id INTEGER PRIMARY KEY AUTOINCREMENT, owner TEXT NOT NULL REFERENCES student(id),
                created INTEGER NOT NULL, form TEXT NOT NULL, UNIQUE(owner, form))""")
            sql.execute("""CREATE TABLE IF NOT EXISTS invitation (
                request INTEGER NOT NULL REFERENCES request(id), guest TEXT NOT NULL REFERENCES student(id),
                reply TEXT NOT NULL DEFAULT 'PENDING' CHECK(reply IN ('PENDING','ACCEPTED','REJECTED')),
                answered INTEGER, PRIMARY KEY(request, guest))""")
            sql.execute("CREATE INDEX IF NOT EXISTS inbox ON invitation(guest)")
        }
        students.forEach { update("INSERT OR IGNORE INTO student VALUES (?,?)", it.studentId, it.name) }
    }

    private fun update(sql: String, vararg args: Any) = db.prepareStatement(sql).use { stmt ->
        args.forEachIndexed { index, arg -> stmt.setObject(index + 1, arg) }
        stmt.executeUpdate()
    }

    private fun <T> query(sql: String, vararg args: Any, row: (ResultSet) -> T): List<T> =
        db.prepareStatement(sql).use { stmt ->
            args.forEachIndexed { index, arg -> stmt.setObject(index + 1, arg) }
            stmt.executeQuery().use { rs -> buildList { while (rs.next()) add(row(rs)) } }
        }

    @Synchronized
    fun create(me: String, form: String, guests: List<String>): Long {
        if (me !in directory || form.isBlank() || form.length > 128) throw Problem(400)
        val valid = GroupRules.validate(me, guests, students)
        if (!valid.valid) throw Problem(422)
        db.autoCommit = false
        try {
            val existing = query("SELECT id FROM request WHERE owner=? AND form=?", me, form) {
                it.getLong(1)
            }.singleOrNull()
            if (existing != null) {
                val prior = query("SELECT guest FROM invitation WHERE request=? ORDER BY guest", existing) {
                    it.getString(1)
                }
                if (prior != valid.ids.sorted()) throw Problem(409)
                db.commit()
                return existing
            }
            update("INSERT INTO request(owner,created,form) VALUES(?,?,?)", me, System.currentTimeMillis(), form)
            val id = query("SELECT last_insert_rowid()") { it.getLong(1) }.single()
            valid.ids.forEach { update("INSERT INTO invitation(request,guest) VALUES(?,?)", id, it) }
            db.commit()
            return id
        } catch (error: Exception) {
            db.rollback()
            throw error
        } finally {
            db.autoCommit = true
        }
    }

    @Synchronized
    fun respond(me: String, id: Long, decision: Reply) {
        if (!GroupRules.decisionAllowed(decision)) throw Problem(422)
        val n = update("""UPDATE invitation SET reply=?, answered=?
            WHERE request=? AND guest=? AND reply='PENDING'""",
            decision.name, System.currentTimeMillis(), id, me)
        if (n != 1) throw Problem(409)
    }

    @Synchronized
    fun inbox(me: String) = JSONArray(query("""
        SELECT r.*, s.name, i.reply, i.answered,
               (SELECT count(*) FROM invitation c WHERE c.request=r.id) AS guests
          FROM request r JOIN invitation i ON r.id=i.request JOIN student s ON s.id=r.owner
         WHERE i.guest=? ORDER BY r.created DESC, r.id DESC
    """, me) { rs ->
        rs.request().put("owner", rs.getString("owner")).put("name", rs.getString("name"))
            .put("guests", rs.getInt("guests")).reply(rs)
    })

    @Synchronized
    fun mine(me: String) = JSONArray(query("""
        SELECT r.id, r.created, count(*) guests, sum(i.reply!='PENDING') replied,
               sum(i.reply='ACCEPTED') accepted
          FROM request r JOIN invitation i ON r.id=i.request WHERE owner=?
         GROUP BY r.id ORDER BY r.created DESC, r.id DESC
    """, me) { rs ->
        rs.request().put("guests", rs.getInt("guests")).put("answered", rs.getInt("replied"))
            .put("accepted", rs.getInt("accepted"))
    })

    @Synchronized
    fun details(me: String, id: Long): JSONObject {
        val request = query("SELECT id, created FROM request WHERE id=? AND owner=?", id, me) {
            it.request()
        }.singleOrNull() ?: throw Problem(404)
        val members = query("""
            SELECT i.guest, s.name, i.reply, i.answered FROM invitation i
            JOIN student s ON s.id=i.guest WHERE request=? ORDER BY i.rowid
        """, id) { rs ->
            JSONObject().put("studentId", rs.getString("guest")).put("name", rs.getString("name")).reply(rs)
        }
        if (members.isEmpty()) throw Problem(404)
        return request.put("members", JSONArray(members))
    }

    private fun ResultSet.request() = JSONObject().put("id", getLong("id")).put("createdAt", getLong("created"))
    private fun JSONObject.reply(rs: ResultSet) = put("reply", rs.getString("reply"))
        .put("answeredAt", rs.getObject("answered") ?: JSONObject.NULL)

    override fun close() = db.close()
}
