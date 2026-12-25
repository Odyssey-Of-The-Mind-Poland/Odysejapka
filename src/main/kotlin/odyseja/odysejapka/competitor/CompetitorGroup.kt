package odyseja.odysejapka.competitor

import odyseja.odysejapka.form.definition.JudgeCount
import odyseja.odysejapka.spontan.GroupId

/**
 * Drużyny konkurujące ze sobą: miasto + problem + grupa wiekowa + liga. Dana konkurencja zawsze występuje na tej samej scenie.
 * @property[id] Jest puste, dopóki grupa nie ma jeszcze zapisanych ustawień
 * @property[groupId] Identyfikator grupy na podstawie problemu, grupy wiekowej, ligi i sceny
 */
data class CompetitorGroup(
    val id: Long? = null,
    val cityId: Int,
    val label: String = "",
    val groupId: GroupId,
    val stage: Int? = null,
    val guest: Boolean = false,
    val judgeCount: JudgeCount = JudgeCount(),
)

data class SetJudgeCountsRequest(val groups: List<GroupJudgeCount>)

data class GroupJudgeCount(val groupId: GroupId, val judgeCount: JudgeCount)
