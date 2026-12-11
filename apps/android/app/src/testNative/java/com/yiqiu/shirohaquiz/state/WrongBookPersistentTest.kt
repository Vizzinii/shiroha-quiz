package com.yiqiu.shirohaquiz.state

import com.yiqiu.shirohaquiz.importer.model.Option
import com.yiqiu.shirohaquiz.importer.model.Question
import com.yiqiu.shirohaquiz.importer.model.QuestionType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 错题本「永久保留」改造的回归测试。
 *
 * 历史行为：同一题连续答对 2 次会被自动标记为「已掌握」，随后被错题本、今日复习、
 * 手动复习等入口过滤掉，表现为错题被自动踢出错题本。
 * 改造后的约定：错题一经收录即永久保留，只有用户手动删除或手动标记掌握才会离开复习队列。
 */
class WrongBookPersistentTest {

    @After
    fun tearDown() {
        QuizRepository.resetForTesting()
    }

    @Test
    fun `wrong question stays in wrong book after answering correctly many times`() {
        seedBank()

        // 第一次答错，进入错题本
        QuizRepository.startPracticeSession(
            questionCount = 1,
            allowedTypes = setOf(QuestionType.SINGLE),
            randomize = false
        )
        QuizRepository.toggleAnswer("B", multiple = false)
        QuizRepository.submitPracticeQuestion()

        assertEquals(1, QuizRepository.wrongBook.size)
        assertEquals(1, QuizRepository.wrongBook.single().wrongCount)

        // 连续答对 5 次，远超历史阈值 2 次
        repeat(5) {
            QuizRepository.startWrongBookPractice()
            QuizRepository.toggleAnswer("A", multiple = false)
            QuizRepository.submitPracticeQuestion()
        }

        // 仍在错题本中，且从未被标记为已掌握（答对后状态变为「复习中」属正常，关键是不能变成「已掌握」）
        assertEquals(1, QuizRepository.wrongBook.size)
        val entry = QuizRepository.wrongBook.single()
        assertNotEquals(WrongStatus.MASTERED.label, entry.status)
        assertTrue("答对次数应照常累计", entry.rightCount >= 5)
        assertTrue("掌握度统计应继续累加", entry.streakCorrectCount >= 2)
    }

    @Test
    fun `wrong book entries are all reachable for review`() {
        seedBank()
        addWrongByPractice("B")

        repeat(3) {
            QuizRepository.startWrongBookPractice()
            QuizRepository.toggleAnswer("A", multiple = false)
            QuizRepository.submitPracticeQuestion()
        }

        // reviewDueWrongEntries 不再按掌握状态裁剪
        val due = QuizRepository.reviewDueWrongEntries()
        assertEquals(1, due.size)
        assertEquals(1, QuizRepository.wrongBookActiveCount())
    }

    @Test
    fun `startWrongBookPractice includes mastered entries by default`() {
        seedBank()
        addWrongByPractice("B")

        val entry = QuizRepository.wrongBook.single()
        QuizRepository.markWrongQuestionMastered(entry, mastered = true)
        assertEquals(WrongStatus.MASTERED.label, QuizRepository.wrongBook.single().status)

        // 手动掌握后依然可被复习队列纳入（默认 includeMastered = true）
        val started = QuizRepository.startWrongBookPractice()
        assertTrue("已掌握错题也应能再次复习", started)
        assertEquals(1, QuizRepository.practiceQuestions.size)
    }

    @Test
    fun `manual mastered entry remains visible in review queue`() {
        seedBank()
        addWrongByPractice("B")

        QuizRepository.markWrongQuestionMastered(QuizRepository.wrongBook.single(), mastered = true)

        assertEquals(1, QuizRepository.reviewDueWrongEntries().size)
    }

    @Test
    fun `manual removal is the only way an entry leaves the wrong book`() {
        seedBank()
        addWrongByPractice("B")

        QuizRepository.removeWrongQuestion(QuizRepository.wrongBook.single())

        assertTrue(QuizRepository.wrongBook.isEmpty())
        assertTrue(QuizRepository.reviewDueWrongEntries().isEmpty())
    }

    @Test
    fun `answering wrong again resets streak but keeps entry`() {
        seedBank()
        addWrongByPractice("B")

        repeat(2) {
            QuizRepository.startWrongBookPractice()
            QuizRepository.toggleAnswer("A", multiple = false)
            QuizRepository.submitPracticeQuestion()
        }
        assertTrue(QuizRepository.wrongBook.single().streakCorrectCount >= 2)

        // 再次答错
        QuizRepository.startWrongBookPractice()
        QuizRepository.toggleAnswer("B", multiple = false)
        QuizRepository.submitPracticeQuestion()

        val entry = QuizRepository.wrongBook.single()
        assertEquals(2, entry.wrongCount)
        assertEquals(0, entry.streakCorrectCount)
        assertEquals(WrongStatus.NOT_MASTERED.label, entry.status)
    }

    @Test
    fun `sanitizing a mastered entry no longer derives mastered from streak count`() {
        seedBank()
        addWrongByPractice("B")

        // 模拟历史数据：status 为未掌握但 streak 已到 2，旧逻辑会在读取时强制派生为已掌握
        val entry = QuizRepository.wrongBook.single()
        QuizRepository.wrongBook[0] = entry.copy(
            status = WrongStatus.NOT_MASTERED.label,
            streakCorrectCount = 2,
            reviewRightCount = 2
        )

        // 触发一次读取/清洗路径
        val due = QuizRepository.reviewDueWrongEntries()
        assertEquals(1, due.size)
        assertTrue(QuizRepository.startWrongBookPractice())
    }

    private fun addWrongByPractice(wrongKey: String) {
        QuizRepository.startPracticeSession(
            questionCount = 1,
            allowedTypes = setOf(QuestionType.SINGLE),
            randomize = false
        )
        QuizRepository.toggleAnswer(wrongKey, multiple = false)
        val result = QuizRepository.submitPracticeQuestion()
        assertNotNull(result)
        assertFalse(result!!.correct)
    }

    private fun seedBank() {
        QuizRepository.banks.clear()
        QuizRepository.wrongBook.clear()
        QuizRepository.favoriteQuestions.clear()
        QuizRepository.studyRecords.clear()
        QuizRepository.banks += QuizBank(
            id = "bank-1",
            name = "测试题库",
            questions = listOf(
                Question(
                    id = "q1",
                    number = "1",
                    type = QuestionType.SINGLE,
                    question = "安全帽的主要作用是（ ）",
                    options = listOf(
                        Option("A", "保护头部"),
                        Option("B", "装饰作用")
                    ),
                    answer = listOf("A"),
                    analysis = "安全帽用于保护头部。"
                )
            )
        )
        QuizRepository.activeBankId = "bank-1"
        QuizRepository.practiceIndex = 0
        QuizRepository.selectedAnswer = emptyList()
        QuizRepository.resetExam()
    }
}
