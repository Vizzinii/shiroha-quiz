package com.yiqiu.shirohaquiz.state

import com.yiqiu.shirohaquiz.importer.model.Option
import com.yiqiu.shirohaquiz.importer.model.Question
import com.yiqiu.shirohaquiz.importer.model.QuestionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 收藏夹题型筛选逻辑的回归测试。 */
class FavoriteQuestionFilterTest {

    @Test
    fun `available types only contain types present in favorites`() {
        val entries = listOf(
            favorite("q1", QuestionType.SINGLE),
            favorite("q2", QuestionType.SINGLE),
            favorite("q3", QuestionType.MULTIPLE)
        )

        val available = FavoriteQuestionFilter.availableTypes(entries)

        assertEquals(listOf(QuestionType.SINGLE, QuestionType.MULTIPLE), available)
        assertFalse(QuestionType.JUDGE in available)
    }

    @Test
    fun `available types keep enum declaration order`() {
        val entries = listOf(
            favorite("q1", QuestionType.SHORT),
            favorite("q2", QuestionType.SINGLE),
            favorite("q3", QuestionType.JUDGE)
        )

        assertEquals(
            listOf(QuestionType.SINGLE, QuestionType.JUDGE, QuestionType.SHORT),
            FavoriteQuestionFilter.availableTypes(entries)
        )
    }

    @Test
    fun `filter by single type returns only that type`() {
        val entries = listOf(
            favorite("q1", QuestionType.SINGLE),
            favorite("q2", QuestionType.MULTIPLE),
            favorite("q3", QuestionType.SINGLE)
        )

        val result = FavoriteQuestionFilter.filterByTypes(entries, setOf(QuestionType.SINGLE))

        assertEquals(listOf("q1", "q3"), result.map { it.question.id })
    }

    @Test
    fun `filter by multiple types unions them`() {
        val entries = listOf(
            favorite("q1", QuestionType.SINGLE),
            favorite("q2", QuestionType.MULTIPLE),
            favorite("q3", QuestionType.JUDGE)
        )

        val result = FavoriteQuestionFilter.filterByTypes(
            entries,
            setOf(QuestionType.SINGLE, QuestionType.JUDGE)
        )

        assertEquals(listOf("q1", "q3"), result.map { it.question.id })
    }

    @Test
    fun `empty selection yields empty result`() {
        val entries = listOf(favorite("q1", QuestionType.SINGLE))

        assertTrue(FavoriteQuestionFilter.filterByTypes(entries, emptySet()).isEmpty())
    }

    @Test
    fun `count by type matches per type totals`() {
        val entries = listOf(
            favorite("q1", QuestionType.SINGLE),
            favorite("q2", QuestionType.SINGLE),
            favorite("q3", QuestionType.CLOZE)
        )

        val counts = FavoriteQuestionFilter.countByType(entries)

        assertEquals(2, counts[QuestionType.SINGLE])
        assertEquals(1, counts[QuestionType.CLOZE])
        assertEquals(null, counts[QuestionType.BLANK])
    }

    @Test
    fun `all types selected only when every available type is chosen`() {
        val available = listOf(QuestionType.SINGLE, QuestionType.MULTIPLE)

        assertTrue(
            FavoriteQuestionFilter.isAllTypesSelected(
                available,
                setOf(QuestionType.SINGLE, QuestionType.MULTIPLE)
            )
        )
        assertTrue(
            FavoriteQuestionFilter.isAllTypesSelected(
                available,
                QuestionType.entries.toSet()
            )
        )
        assertFalse(
            FavoriteQuestionFilter.isAllTypesSelected(available, setOf(QuestionType.SINGLE))
        )
        assertFalse(
            FavoriteQuestionFilter.isAllTypesSelected(emptyList(), QuestionType.entries.toSet())
        )
    }

    private fun favorite(id: String, type: QuestionType): FavoriteQuestionEntry {
        return FavoriteQuestionEntry(
            bankId = "bank-1",
            bankName = "测试题库",
            question = Question(
                id = id,
                number = id,
                type = type,
                question = "题目 $id",
                options = listOf(Option("A", "选项 A"), Option("B", "选项 B")),
                answer = listOf("A"),
                analysis = ""
            ),
            favoritedAt = 1L
        )
    }
}
