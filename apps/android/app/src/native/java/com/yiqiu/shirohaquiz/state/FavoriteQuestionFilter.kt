package com.yiqiu.shirohaquiz.state

import com.yiqiu.shirohaquiz.importer.model.QuestionType

/**
 * 收藏夹的题型筛选逻辑。
 *
 * 独立成纯函数，便于单元测试，也保证 UI 与练习入口使用同一套筛选结果：
 * 收藏夹页面展示的题目、计数以及「练习当前 N 题」的练习范围都由这里决定。
 */
object FavoriteQuestionFilter {

    /** 当前收藏范围内真实存在的题型，按枚举声明顺序返回，避免出现计数为 0 的筛选项。 */
    fun availableTypes(entries: List<FavoriteQuestionEntry>): List<QuestionType> {
        return QuestionType.entries.filter { type -> entries.any { it.question.type == type } }
    }

    /** 按选中的题型过滤收藏题；[selectedTypes] 为空时返回空列表，与页面「全部取消选中」的表现一致。 */
    fun filterByTypes(
        entries: List<FavoriteQuestionEntry>,
        selectedTypes: Set<QuestionType>
    ): List<FavoriteQuestionEntry> {
        return entries.filter { it.question.type in selectedTypes }
    }

    /** 每种题型在给定范围内的收藏题数量，用于筛选按钮上的计数徽标。 */
    fun countByType(entries: List<FavoriteQuestionEntry>): Map<QuestionType, Int> {
        return entries.groupingBy { it.question.type }.eachCount()
    }

    /** 「全部题型」按钮是否应处于选中态：范围内题型非空且全部被选中。 */
    fun isAllTypesSelected(
        availableTypes: List<QuestionType>,
        selectedTypes: Set<QuestionType>
    ): Boolean {
        return availableTypes.isNotEmpty() && availableTypes.all { it in selectedTypes }
    }
}
