package com.yiqiu.shirohaquiz.state

import com.yiqiu.shirohaquiz.importer.model.Option
import com.yiqiu.shirohaquiz.importer.model.Question
import com.yiqiu.shirohaquiz.importer.model.QuestionType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

/** 错题次数查询接口的回归测试：练习/考试界面据此提示「这题错过几次」。 */
class WrongCountLookupTest {

    @After
    fun tearDown() {
        QuizRepository.resetForTesting()
    }

    @Test
    fun `wrong count is zero for a question never answered wrong`() {
        seedBank()
        val question = QuizRepository.banks.single().questions.first()

        assertEquals(0, QuizRepository.wrongCountFor("bank-1", question))
    }

    @Test
    fun `wrong count increments on every wrong answer`() {
        seedBank()
        val question = QuizRepository.banks.single().questions.first()

        repeat(3) {
            QuizRepository.startPracticeSession(
                questionCount = 1,
                allowedTypes = setOf(QuestionType.SINGLE),
                randomize = false
            )
            QuizRepository.toggleAnswer("B", multiple = false)
            QuizRepository.submitPracticeQuestion()
        }

        assertEquals(3, QuizRepository.wrongCountFor("bank-1", question))
    }

    @Test
    fun `wrong count keeps growing after answering correctly`() {
        seedBank()
        val question = QuizRepository.banks.single().questions.first()

        // 先错两次
        repeat(2) {
            QuizRepository.startPracticeSession(
                questionCount = 1,
                allowedTypes = setOf(QuestionType.SINGLE),
                randomize = false
            )
            QuizRepository.toggleAnswer("B", multiple = false)
            QuizRepository.submitPracticeQuestion()
        }
        assertEquals(2, QuizRepository.wrongCountFor("bank-1", question))

        // 再连续答对多次，错误次数保持不变（统计只增不减）
        repeat(3) {
            QuizRepository.startWrongBookPractice()
            QuizRepository.toggleAnswer("A", multiple = false)
            QuizRepository.submitPracticeQuestion()
        }

        assertEquals(2, QuizRepository.wrongCountFor("bank-1", question))
    }

    @Test
    fun `current practice question wrong count reflects the active question`() {
        seedBank()
        val question = QuizRepository.banks.single().questions.first()

        QuizRepository.startPracticeSession(
            questionCount = 1,
            allowedTypes = setOf(QuestionType.SINGLE),
            randomize = false
        )
        assertEquals(0, QuizRepository.currentPracticeQuestionWrongCount())

        QuizRepository.toggleAnswer("B", multiple = false)
        QuizRepository.submitPracticeQuestion()

        assertEquals(1, QuizRepository.currentPracticeQuestionWrongCount())
        assertEquals(1, QuizRepository.wrongCountFor("bank-1", question))
    }

    @Test
    fun `wrong count returns zero after manually removing the entry`() {
        seedBank()
        val question = QuizRepository.banks.single().questions.first()

        QuizRepository.startPracticeSession(
            questionCount = 1,
            allowedTypes = setOf(QuestionType.SINGLE),
            randomize = false
        )
        QuizRepository.toggleAnswer("B", multiple = false)
        QuizRepository.submitPracticeQuestion()
        assertEquals(1, QuizRepository.wrongCountFor("bank-1", question))

        QuizRepository.removeWrongQuestion(QuizRepository.wrongBook.single())

        assertEquals(0, QuizRepository.wrongCountFor("bank-1", question))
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
