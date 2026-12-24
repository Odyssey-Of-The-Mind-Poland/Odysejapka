package odyseja.odysejapka.competitor

import org.springframework.data.repository.CrudRepository

interface CompetitorGroupRepository : CrudRepository<CompetitorGroupEntity, Long> {
    fun findByCityId(cityId: Int): List<CompetitorGroupEntity>
    fun findByCityIdAndProblemAndAgeAndLeagueAndStage(cityId: Int, problem: Int?, age: Int?, league: String?, stage: Int): CompetitorGroupEntity?
    fun findFirstByCityIdAndProblemAndAgeAndLeague(cityId: Int, problem: Int, age: Int, league: String?): CompetitorGroupEntity?
    fun deleteByCityId(cityId: Int)
}
