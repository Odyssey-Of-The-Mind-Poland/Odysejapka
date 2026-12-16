package odyseja.odysejapka.form

import jakarta.persistence.EntityNotFoundException
import odyseja.odysejapka.change.ChangeService
import odyseja.odysejapka.problem.ProblemService
import odyseja.odysejapka.problem.ProblemType
import odyseja.odysejapka.timetable.PerformanceService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import kotlin.math.ceil

@Service
class TeamResultService(
    private val teamResultRepository: TeamResultRepository,
    private val changeService: ChangeService,
    private val problemFormService: ProblemFormService,
    private val performanceService: PerformanceService,
    private val problemService: ProblemService
) {

    fun getTeamResult(performanceId: Int): TeamResultEntity {
        return teamResultRepository.findByPerformanceId(performanceId)
            ?: throw EntityNotFoundException(
                "Nie ma wyników dla przedstawienia o ID $performanceId lub takie przedstawienie nie istnieje"
            )
    }

    fun getTeamResults(performanceIds: List<Int>): List<TeamResultEntity> {
        return teamResultRepository.findAllByPerformanceIdIn(performanceIds)
    }

    @Transactional
    fun setTeamResult(performanceId: Int, request: PerformanceResultsRequest) {
        val entity = try {
            getTeamResult(performanceId)
        } catch (_: EntityNotFoundException) {
            TeamResultEntity().apply { this.performanceId = performanceId }
        }

        val problem = performanceService.getPerformance(performanceId).problem
        val requestWithOvertimePenalty = setOvertimePenalty(request, problem)

        entity.results = requestWithOvertimePenalty
        entity.performanceAt = request.performanceAt.ifBlank { null }
        entity.performanceTime = request.performanceTime?.toTimeString()

        entity.approved = false
        teamResultRepository.save(entity)
        changeService.updateVersion()
    }

    @Transactional
    fun deleteTeamResult(performanceId: Int) {
        teamResultRepository.deleteByPerformanceId(performanceId)
        changeService.updateVersion()
    }

    @Transactional
    fun deleteTeamResults(performanceIds: List<Int>) {
        if (performanceIds.isEmpty()) {
            return
        }
        teamResultRepository.deleteAllByPerformanceIdIn(performanceIds)
        changeService.updateVersion()
    }

    @Transactional
    fun approveTeamResult(performanceId: Int) {
        val entity = getTeamResult(performanceId)
        entity.approved = true
        entity.formState = FormState.APPROVED
        teamResultRepository.save(entity)
    }

    @Transactional
    fun updateFormState(performanceId: Int, state: FormState) {
        val entity = getTeamResult(performanceId)
        entity.formState = state
        teamResultRepository.save(entity)
    }

    @Transactional
    fun updateRawScores(performanceId: Int, rawDt: Double, rawStyle: Double, rawPenalty: Double, rawWeight: Double?, rawTotal: Double) {
        val entity = getTeamResult(performanceId)
        entity.rawDt = rawDt
        entity.rawStyle = rawStyle
        entity.rawPenalty = rawPenalty
        entity.rawWeight = rawWeight
        entity.rawTotal = rawTotal
        teamResultRepository.save(entity)
    }

    @Transactional
    fun toggleRanatra(performanceId: Int): Boolean {
        val entity = try {
            getTeamResult(performanceId)
        } catch (_: EntityNotFoundException) {
            TeamResultEntity().apply { this.performanceId = performanceId }
        }
        entity.ranatra = !entity.ranatra
        teamResultRepository.save(entity)
        return entity.ranatra
    }

    private fun calculateOvertimePenalty(performanceTime: Int, overtimeData: PenaltyFormEntry.OvertimeData): Long {
        val maxDurationInSeconds = 480
        if (performanceTime > maxDurationInSeconds) {
            val penalty = overtimeData.points * ceil(((performanceTime - maxDurationInSeconds) / overtimeData.seconds))
            return penalty.toLong()
        } else return 0
    }

    private fun setOvertimePenalty(request: PerformanceResultsRequest, problem: Int): PerformanceResultsRequest {
        val problemType = problemService.getProblemType(problem)
        val problemForm = problemFormService.findByProblem(problem)

        if (problemType !== ProblemType.ARTISTIC) return request


        val overtimePenaltyEntry = problemForm.form?.penaltyEntries?.find {
                it.penaltyType == PenaltyFormEntry.PenaltyType.OVERTIME
            } ?: throw IllegalStateException("Brak informacji o punktach karnych za przekroczenie czasu")
        val overtimePenaltyValue = calculateOvertimePenalty(
                request.performanceTime?.toSeconds() ?: 0,
                overtimePenaltyEntry.penaltyOvertime ?: PenaltyFormEntry.OvertimeData()
            )

        val overtimePenaltyResult = request.results.find {
                it.entryId == overtimePenaltyEntry.id
            } ?: PerformanceResultsRequest.PerformanceResult(
                entryId = overtimePenaltyEntry.id ?: throw IllegalStateException("Pola w arkuszu nie mają ID. Zapisz arkusz w edytorze."),
                judgeType = JudgeType.STYLE,
                judge = 1,
                result = overtimePenaltyValue
                )
        val resultsWithOvertimePenalty = request.results.filter {
                it.entryId != overtimePenaltyEntry.id
            } + overtimePenaltyResult.copy(
                result = overtimePenaltyValue
            )

        return request.copy(
                results = resultsWithOvertimePenalty
            )
    }
}
