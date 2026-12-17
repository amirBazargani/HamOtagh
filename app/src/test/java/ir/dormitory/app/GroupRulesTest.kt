package ir.dormitory.app

import ir.dormitory.app.data.local.demoStudents
import ir.dormitory.app.domain.*
import ir.dormitory.app.domain.Reply.*
import org.junit.Assert.*
import org.junit.Test

class GroupRulesTest {
    private fun validate(vararg ids: String) = GroupRules.validate("1001", ids.toList(), demoStudents)

    @Test fun digitsKeepLeadingZero() {
        assertEquals("0106", GroupRules.normalize(" ۰١0۶ "))
        assertTrue(validate("٠١٠٦").valid)
    }

    @Test fun rowReasonsAndPositions() {
        assertEquals(
            mapOf(0 to Issue.EMPTY, 1 to Issue.NOT_NUMERIC, 2 to Issue.UNKNOWN, 3 to Issue.SELF),
            validate("  ", "12x", "9999", "١۰۰۱").errors
        )
        assertEquals(mapOf(1 to Issue.DUPLICATE), validate("1002", " ۱۰۰۲ ").errors)
    }

    @Test fun groupSizes() {
        assertEquals(Issue.TOO_FEW, validate().groupError)
        assertTrue(validate("1002").valid)
        assertTrue(validate("1002", "1003", "1004", "1005", "0106").valid)
        assertEquals(Issue.TOO_MANY, validate("1002", "1003", "1004", "1005", "0106", "1002").groupError)
    }

    @Test fun allSummaryCases() {
        assertEquals(Counts(2, 0, 0, Summary.WAITING), GroupRules.summarize(listOf(PENDING, PENDING)))
        assertEquals(Counts(2, 1, 1, Summary.WAITING), GroupRules.summarize(listOf(ACCEPTED, PENDING)))
        assertEquals(Summary.ALL_ACCEPTED, GroupRules.summarize(listOf(ACCEPTED)).summary)
        assertEquals(Summary.HAS_REJECTION, GroupRules.summarize(listOf(REJECTED, PENDING)).summary)
        assertEquals(Counts(2, 2, 1, Summary.HAS_REJECTION), GroupRules.summarize(listOf(REJECTED, ACCEPTED)))
        assertThrows(IllegalArgumentException::class.java) { GroupRules.summarize(emptyList()) }
        assertFalse(GroupRules.decisionAllowed(PENDING))
    }
}
