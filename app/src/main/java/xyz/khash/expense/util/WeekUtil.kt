package xyz.khash.expense.util

import xyz.khash.expense.model.ExpenseEntity
import xyz.khash.expense.model.WeekEntity
import kotlin.collections.ArrayList

object WeekUtil {


    fun getAllWeeksAscending(): ArrayList<WeekEntity>? {
        val expenses = RealmUtil.getAllExpensesAscending()
        if (CommonUtil.isEmptyList(expenses)) return null
        //ArrayList<WeekEntity> weeks = convertEntitiesToWeeks();
        val weeks = convertEntitiesToWeeks(expenses)
        weeks.reverse()
        return weeks
    }

    private fun convertEntitiesToWeeks(expenseEntitiesAscending: ArrayList<ExpenseEntity>): ArrayList<WeekEntity> {
        val weeks = ArrayList<WeekEntity>()
        if (expenseEntitiesAscending.isEmpty()) return weeks

        val tempExpense = ArrayList<ExpenseEntity>()
        tempExpense.add(expenseEntitiesAscending[0])
        var weekCurrent = expenseEntitiesAscending[0].weekOfTheYear
        var mondayStrCurrent = expenseEntitiesAscending[0].mondayDateTimeStr

        if (expenseEntitiesAscending.size == 1) {
            weeks.add(WeekEntity(arrayListOf(expenseEntitiesAscending[0]), weekCurrent, mondayStrCurrent))
            return weeks
        }

        for (i in expenseEntitiesAscending.indices) {
            if (i == 0) continue

            val expenseCurrent = expenseEntitiesAscending[i]
            if (expenseCurrent.weekOfTheYear == weekCurrent) {
                tempExpense.add(expenseCurrent)
            } else {
                //get week
                val weekEntity = WeekEntity(tempExpense, weekCurrent, mondayStrCurrent)
                weeks.add(weekEntity)

                //reset temp list
                tempExpense.clear()
                tempExpense.add(expenseCurrent)

                weekCurrent = expenseCurrent.weekOfTheYear
                mondayStrCurrent = expenseCurrent.mondayDateTimeStr
            }

            if (i == expenseEntitiesAscending.size - 1) {
                val weekEntity = WeekEntity(tempExpense, weekCurrent, mondayStrCurrent)
                weeks.add(weekEntity)
            }
        }
        return weeks
    }

    private fun convertEntitiesToWeeks(): ArrayList<WeekEntity> {
        val firstWeek = RealmUtil.getFirstWeekCountInt()
        val lastWeek = RealmUtil.getLastWeekCountInt()
        val expensesArrayList = ArrayList<ArrayList<ExpenseEntity>>()
        //if we only have one week, the result of first - last would be zero, we just simply add one
        for (i in firstWeek until lastWeek + 1) {
            val weekExpense = RealmUtil.getWeekExpensesAll(i)
            expensesArrayList.add(weekExpense)
        }
        val weeks = ArrayList<WeekEntity>()
        for (expenseEntities1 in expensesArrayList) {
            val week = expenseEntities1[0].weekOfTheYear
            val mondayStr = expenseEntities1[0].mondayDateTimeStr
            val weekEntity = WeekEntity(expenseEntities1, week, mondayStr)
            weeks.add(weekEntity)
        }
        return weeks
    }
}