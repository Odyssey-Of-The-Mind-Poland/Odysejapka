package odyseja.odysejapka.spontan

import org.springframework.data.repository.CrudRepository

interface SpontanGroupAssignmentRepository : CrudRepository<SpontanGroupAssignmentEntity, Long> {
    fun findFirstById(assignmentId: Long): SpontanGroupAssignmentEntity?
    fun findByCompetitorGroupCityId(cityId: Int): List<SpontanGroupAssignmentEntity>
    fun findByCompetitorGroupCityIdAndCompetitorGroupProblemAndCompetitorGroupAgeAndCompetitorGroupLeague(cityId: Int, problem: Int, age: Int, league: String): SpontanGroupAssignmentEntity?
    fun findByCompetitorGroupCityIdAndSpontanUserId(cityId: Int, spontanUserId: Long): List<SpontanGroupAssignmentEntity>
    fun findBySpontanDefinitionId(spontanDefinitionId: Long): List<SpontanGroupAssignmentEntity>
    fun deleteByCompetitorGroupCityId(cityId: Int)
}
