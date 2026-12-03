package app.budgetbook.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class RulesTest {
    @Test
    fun parseList() {
        assertEquals(listOf("승인", "취소"), Rules.parseList(" 승인, 취소 ,,"))
        assertEquals(emptyList<String>(), Rules.parseList(""))
    }

    @Test
    fun matches() {
        assertTrue(Rules.matches("[Web발신]\n삼성1234승인 5,600원", listOf("승인", "취소")))
        assertFalse(Rules.matches("인증번호 [123456]", listOf("승인", "취소")))
        assertTrue(Rules.matches("아무 문자", emptyList()))
    }

    @Test
    fun format() {
        val at = 1_764_806_400_000L // 2025-12-04 00:00 UTC
        assertEquals("삼성카드\n승인 5,600원\n(수신 2025-12-04 09:00)", Rules.format("삼성카드", "승인 5,600원", at, ZoneId.of("Asia/Seoul")))
    }

    @Test
    fun rememberDedupesWithinADay() {
        val seen = mutableMapOf<String, Long>()
        assertTrue(Rules.remember(seen, "a", 0))
        assertFalse(Rules.remember(seen, "a", 1000))
        assertTrue(Rules.remember(seen, "b", 1000))
        assertTrue(Rules.remember(seen, "a", 24 * 60 * 60 * 1000L + 1)) // expired entry is pruned
    }

    @Test
    fun done() {
        assertTrue(Rules.done(200))
        assertTrue(Rules.done(400))
        assertFalse(Rules.done(404))
        assertFalse(Rules.done(500))
        assertFalse(Rules.done(-1))
    }
}
