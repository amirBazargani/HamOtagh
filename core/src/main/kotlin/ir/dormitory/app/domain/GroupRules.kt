package ir.dormitory.app.domain

object GroupRules {
    const val minGuests = 1

    fun normalize(input: String) = input.trim().map { ch ->
        when (ch) {
            in '۰'..'۹' -> '0' + (ch - '۰')
            in '٠'..'٩' -> '0' + (ch - '٠')
            else -> ch
        }
    }.joinToString("")

    fun isNumber(id: String) = id.isNotEmpty() && id.all { it in '0'..'9' }

    fun capacity(directory: Collection<Student>, owner: String) =
        directory.count { it.studentId != owner }

    fun validate(owner: String, raw: List<String>, directory: Collection<Student>): Validation {
        val known = directory.mapTo(hashSetOf()) { it.studentId }
        val ids = raw.map(::normalize)
        val seen = hashSetOf<String>()
        val errors = mutableMapOf<Int, Issue>()
        ids.forEachIndexed { index, id ->
            val issue = when {
                id.isEmpty() -> Issue.EMPTY
                !isNumber(id) -> Issue.NOT_NUMERIC
                id == owner -> Issue.SELF
                id !in known -> Issue.UNKNOWN
                !seen.add(id) -> Issue.DUPLICATE
                else -> null
            }
            if (issue != null) errors[index] = issue
        }
        val group = when {
            ids.size < minGuests -> Issue.TOO_FEW
            ids.size > capacity(directory, owner) -> Issue.TOO_MANY
            else -> null
        }
        return Validation(ids, errors, group)
    }

    fun decisionAllowed(reply: Reply) = reply == Reply.ACCEPTED || reply == Reply.REJECTED

    fun summarize(replies: List<Reply>): Counts {
        val accepted = replies.count { it == Reply.ACCEPTED }
        val rejected = replies.count { it == Reply.REJECTED }
        return counts(replies.size, accepted + rejected, accepted)
    }

    fun counts(guests: Int, answered: Int, accepted: Int): Counts {
        require(guests > 0 && answered in 0..guests && accepted in 0..answered)
        val summary = when {
            answered > accepted -> Summary.HAS_REJECTION
            accepted == guests -> Summary.ALL_ACCEPTED
            else -> Summary.WAITING
        }
        return Counts(guests, answered, accepted, summary)
    }
}
