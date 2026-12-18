package odyseja.odysejapka.form.submission

import jakarta.persistence.EntityNotFoundException
import odyseja.odysejapka.change.ChangeService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Persistence of what was entered for a performance. Scoring logic lives in the `sheet` package. */
@Service
class TeamResultService(
    private val teamResultRepository: TeamResultRepository,
    private val changeService: ChangeService
) {

    fun getTeamResult(performanceId: Int): TeamResultEntity {
        return teamResultRepository.findByPerformanceId(performanceId)
            ?: throw EntityNotFoundException(
                "Nie ma wyników dla przedstawienia o ID $performanceId lub takie przedstawienie nie istnieje"
            )
    }

    fun findOrNew(performanceId: Int): TeamResultEntity =
        teamResultRepository.findByPerformanceId(performanceId)
            ?: TeamResultEntity().apply { this.performanceId = performanceId }

    fun getTeamResults(performanceIds: List<Int>): List<TeamResultEntity> {
        return teamResultRepository.findAllByPerformanceIdIn(performanceIds)
    }

    @Transactional
    fun save(entity: TeamResultEntity) {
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
}
