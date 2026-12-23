package odyseja.odysejapka.form.sheet

import odyseja.odysejapka.city.KonkursLevel
import odyseja.odysejapka.form.definition.JudgeCount
import odyseja.odysejapka.spontan.GroupId
import odyseja.odysejapka.competitor.CompetitorGroupService
import odyseja.odysejapka.form.definition.ProblemForm
import odyseja.odysejapka.form.definition.ProblemFormService
import odyseja.odysejapka.form.submission.FormState
import odyseja.odysejapka.form.submission.Submission
import odyseja.odysejapka.form.submission.SubmissionRequest
import odyseja.odysejapka.form.submission.TeamResultEntity
import odyseja.odysejapka.form.submission.TeamResultService
import odyseja.odysejapka.timetable.PerformanceEntity
import odyseja.odysejapka.timetable.PerformanceService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Team sheet as returned by the API: the sheet plus its issues and approval status. */
data class TeamSheetView(
    val sheet: TeamSheet,
    val issues: List<Issue>,
    val state: FormState,
    val approved: Boolean,
    val ranatra: Boolean,
) {
    /** Approval and the PDF need a complete sheet without errors. */
    val canPreview: Boolean get() = issues.none { it.severity != Issue.Severity.ANOMALY }
}

/** Current scores and state of a team sheet. [scores] is `null` while nothing has been entered. */
data class SheetSummary(
    val scores: SheetScores?,
    val state: FormState,
    val stateLabel: String = state.label,
)

/**
 * Scores are never stored: they are always computed from what the judges entered, so the sheet,
 * the PDF, the dashboard and the results (RAK) cannot disagree.
 */
@Service
class TeamSheetService(
    private val teamResultService: TeamResultService,
    private val problemFormService: ProblemFormService,
    private val competitorGroupService: CompetitorGroupService,
    private val performanceService: PerformanceService,
) {

    fun get(performanceId: Int): TeamSheetView {
        val result = teamResultService.findOrNew(performanceId)
        val sheet = sheet(result)
        val issues = SheetRules.check(sheet)
        return TeamSheetView(sheet, issues, SheetRules.stateOf(sheet, issues, result.approved), result.approved, result.ranatra)
    }

    /** Summaries of many sheets at once; each problem's form and each competitor group are loaded only once. */
    @Transactional
    fun summaries(performanceIds: List<Int>): Map<Int, SheetSummary> {
        if (performanceIds.isEmpty()) return emptyMap()
        val results = teamResultService.getTeamResults(performanceIds).associateBy { it.performanceId }
        val forms = mutableMapOf<Int, ProblemForm>()
        val judges = mutableMapOf<Pair<Int, GroupId>, JudgeCount>()
        return performanceService.getPerformanceEntities(performanceIds).associate { performance ->
            val problem = performance.problemEntity.id
            val result = results[performance.id] ?: TeamResultEntity().apply { performanceId = performance.id }
            val sheet = assemble(
                result, performance,
                forms.getOrPut(problem) { problemFormService.getForm(problem) },
                judges.getOrPut(performance.cityEntity.id to competitorGroupService.groupIdOf(performance)) { competitorGroupService.getJudgeCount(performance) },
            )
            val issues = SheetRules.check(sheet)
            val state = SheetRules.stateOf(sheet, issues, result.approved)
            performance.id to SheetSummary(sheet.scores.takeUnless { sheet.isEmpty() }, state, SheetRules.labelOf(state, sheet, issues))
        }
    }

    /** Replaces everything entered so far. Withdraws an earlier approval. */
    @Transactional
    fun submit(performanceId: Int, request: SubmissionRequest) {
        val result = teamResultService.findOrNew(performanceId).apply {
            submission = request.toSubmission()
            performanceAt = request.performanceAt.ifBlank { null }
            performanceTime = request.performanceTime?.takeUnless { it.isZero() }
            approved = false
        }
        teamResultService.save(result)
    }

    @Transactional
    fun approve(performanceId: Int) {
        val result = teamResultService.getTeamResult(performanceId)
        result.approved = true
        teamResultService.save(result)
    }

    @Transactional
    fun toggleRanatra(performanceId: Int): Boolean {
        val result = teamResultService.findOrNew(performanceId)
        result.ranatra = !result.ranatra
        teamResultService.save(result)
        return result.ranatra
    }

    private fun sheet(result: TeamResultEntity): TeamSheet {
        val performance = performanceService.getPerformanceEntity(result.performanceId)
        val problem = performance.problemEntity.id
        return assemble(
            result, performance,
            problemFormService.getForm(problem),
            competitorGroupService.getJudgeCount(performance),
        )
    }

    private fun assemble(result: TeamResultEntity, performance: PerformanceEntity, form: ProblemForm, judges: JudgeCount): TeamSheet {
        val city = performance.cityEntity
        return TeamSheetAssembler.assemble(
            performance = PerformanceInfo(
                performanceId = performance.id,
                teamName = performance.team,
                cityName = city.name,
                problem = performance.problemEntity.id,
                age = performance.ageEntity.id,
                isFo = city.level == KonkursLevel.FINAL,
            ),
            form = form,
            submission = result.submission ?: Submission.EMPTY,
            judges = judges,
            performanceAt = result.performanceAt.orEmpty(),
            performanceTime = result.performanceTime ?: PerformanceTime.ZERO,
        )
    }
}
