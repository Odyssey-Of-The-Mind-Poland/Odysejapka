package odyseja.odysejapka.competitor

import odyseja.odysejapka.form.definition.JudgeCount
import odyseja.odysejapka.spontan.GroupId

/**
 * Drużyny konkurujące ze sobą: miasto + problem + grupa wiekowa + liga.
 * [stage] to scena, na której grupa występuje (z harmonogramu); [id] jest puste, dopóki grupa nie ma jeszcze zapisanych ustawień.
 */
data class CompetitorGroup(
    val id: Long? = null,
    val cityId: Int,
    val groupId: GroupId,
    val stage: Int? = null,
    val judgeCount: JudgeCount = JudgeCount(),
)

data class SetJudgeCountsRequest(val groups: List<GroupJudgeCount>)

data class GroupJudgeCount(val groupId: GroupId, val judgeCount: JudgeCount)
