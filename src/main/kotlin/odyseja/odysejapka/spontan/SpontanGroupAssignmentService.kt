package odyseja.odysejapka.spontan

import jakarta.persistence.EntityNotFoundException
import odyseja.odysejapka.competitor.CompetitorGroupService
import odyseja.odysejapka.timetable.PerformanceService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class SpontanGroupAssignmentService(
    private val spontanGroupAssignmentRepository: SpontanGroupAssignmentRepository,
    private val competitorGroupService: CompetitorGroupService,
    private val performanceService: PerformanceService
) {
    fun getAssignmentEntity(cityId: Int, groupId: GroupId): SpontanGroupAssignmentEntity {
        val competitorGroup = competitorGroupService.getOrCreate(cityId, groupId)
        return spontanGroupAssignmentRepository.findByCompetitorGroup(competitorGroup)
            ?: throw EntityNotFoundException("Problem ${competitorGroup.problem}, Grupa ${competitorGroup.age}, Liga ${competitorGroup.league} nie ma przypisanego spontana")
    }

    fun getAssignmentEntityById(assignmentId: Long): SpontanGroupAssignmentEntity {
        return spontanGroupAssignmentRepository.findFirstById(assignmentId)
            ?: throw EntityNotFoundException("Nie znaleziono przypisania spontana o ID $assignmentId")
    }

    fun getAssignmentEntityFromPerformance(performanceId: Int): SpontanGroupAssignmentEntity {
        val performance = performanceService.getPerformanceEntity(performanceId)

        val cityId = performance.cityEntity.id
        val groupId = competitorGroupService.groupIdOf(performance)

        return getAssignmentEntity(cityId, groupId)

    }

    fun getAssignmentEntityIgnoringStage(cityId: Int, groupId: GroupId): SpontanGroupAssignmentEntity {
        val competitorGroup = competitorGroupService.getIgnoringStage(cityId, groupId) ?: throw EntityNotFoundException("Nie ma takiej grupy konkurującej")
        return spontanGroupAssignmentRepository.findByCompetitorGroup(competitorGroup)
            ?: SpontanGroupAssignmentEntity().apply {
                this.competitorGroup = competitorGroup
            }
    }

    fun getAssignmentEntitiesByCity(cityId: Int): List<SpontanGroupAssignmentEntity> {
        return spontanGroupAssignmentRepository.findByCompetitorGroupCityId(cityId)
    }

    fun getAssignmentEntitiesByUser(cityId: Int, spontanUserId: Long): List<SpontanGroupAssignmentEntity> {
        return spontanGroupAssignmentRepository.findByCompetitorGroupCityIdAndSpontanUserId(cityId, spontanUserId)
    }

    fun getAssignmentEntitiesByDefinition(spontanDefinitionId: Long): List<SpontanGroupAssignmentEntity> {
        return spontanGroupAssignmentRepository.findBySpontanDefinitionId(spontanDefinitionId)
    }

    @Transactional
    fun deleteAssignmentEntitiesByCity(cityId: Int) {
        spontanGroupAssignmentRepository.deleteByCompetitorGroupCityId(cityId)
    }

    @Transactional
    fun addAssignmentEntity(entity: SpontanGroupAssignmentEntity) {
        spontanGroupAssignmentRepository.save(entity)
    }

    fun getOrCreateAssignment(cityId: Int, groupId: GroupId): SpontanGroupAssignmentEntity {
        val competitorGroup = competitorGroupService.getOrCreate(cityId, groupId)
        return spontanGroupAssignmentRepository.findByCompetitorGroup(competitorGroup)
            ?: SpontanGroupAssignmentEntity().apply {
                this.competitorGroup = competitorGroupService.getOrCreate(cityId, groupId)
            }
    }
}