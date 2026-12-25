package odyseja.odysejapka.spontan

import odyseja.odysejapka.competitor.CompetitorGroupEntity
import org.springframework.data.repository.CrudRepository

interface SpontanGroupAssignmentRepository : CrudRepository<SpontanGroupAssignmentEntity, Long> {
    fun findFirstById(assignmentId: Long): SpontanGroupAssignmentEntity?
    fun findByCompetitorGroup(competitorGroupId: CompetitorGroupEntity): SpontanGroupAssignmentEntity?
    fun findByCompetitorGroupCityId(cityId: Int): List<SpontanGroupAssignmentEntity>
    fun findByCompetitorGroupCityIdAndSpontanUserId(cityId: Int, spontanUserId: Long): List<SpontanGroupAssignmentEntity>
    fun findBySpontanDefinitionId(spontanDefinitionId: Long): List<SpontanGroupAssignmentEntity>
    fun deleteByCompetitorGroupCityId(cityId: Int)
}
