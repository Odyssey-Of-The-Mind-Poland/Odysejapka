package odyseja.odysejapka.competitor

import odyseja.odysejapka.change.ChangeService
import odyseja.odysejapka.city.CityService
import odyseja.odysejapka.form.definition.JudgeCount
import odyseja.odysejapka.spontan.GroupId
import odyseja.odysejapka.timetable.PerformanceEntity
import odyseja.odysejapka.timetable.PerformanceService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CompetitorGroupService(
    private val repository: CompetitorGroupRepository,
    private val cityService: CityService,
    private val performanceService: PerformanceService,
    private val changeService: ChangeService,
) {

    fun groupIdOf(performance: PerformanceEntity) =
        GroupId(performance.problemEntity.id, performance.ageEntity.id, performance.league ?: "")

    /** Grupy występujące w harmonogramie miasta, z zapisanymi ustawieniami (lub domyślnymi) i sceną. */
    fun getGroups(cityId: Int): List<CompetitorGroup> {
        cityService.getCity(cityId)
        val stored = repository.findByCityId(cityId).associateBy { it.toGroupId() }
        val stages = performanceService.getPerformanceEntitiesByCity(cityId)
            .filter { !it.isExcludedFromScoring() }
            .groupBy { groupIdOf(it) }
            .mapValues { (_, performances) -> performances.map { it.stageEntity.number }.groupingBy { it }.eachCount().maxBy { it.value }.key }

        return stages.map { (groupId, stage) ->
            stored[groupId]?.toCompetitorGroup(stage) ?: CompetitorGroup(cityId = cityId, groupId = groupId, stage = stage)
        }.sortedWith(compareBy({ it.stage }, { it.groupId.problem }, { it.groupId.age }, { it.groupId.league }))
    }

    fun getJudgeCount(cityId: Int, groupId: GroupId): JudgeCount =
        repository.findByCityIdAndProblemAndAgeAndLeague(cityId, groupId.problem, groupId.age, groupId.league)
            ?.judgeCount() ?: JudgeCount()

    fun getJudgeCount(performance: PerformanceEntity): JudgeCount =
        getJudgeCount(performance.cityEntity.id, groupIdOf(performance))

    fun getOrCreate(cityId: Int, groupId: GroupId): CompetitorGroupEntity =
        repository.findByCityIdAndProblemAndAgeAndLeague(cityId, groupId.problem, groupId.age, groupId.league)
            ?: repository.save(CompetitorGroupEntity().apply {
                city = cityService.getCity(cityId)
                problem = groupId.problem
                age = groupId.age
                league = groupId.league
            })

    @Transactional
    fun setJudgeCounts(cityId: Int, counts: List<GroupJudgeCount>) {
        counts.forEach { (groupId, judgeCount) ->
            require(judgeCount.dtA >= 0 && judgeCount.dtB >= 0 && judgeCount.style >= 0) { "Liczba sędziów nie może być ujemna" }
            repository.save(getOrCreate(cityId, groupId).apply {
                judgeCountDtA = judgeCount.dtA
                judgeCountDtB = judgeCount.dtB
                judgeCountStyle = judgeCount.style
            })
        }
        changeService.updateVersion()
    }

    @Transactional
    fun deleteByCity(cityId: Int) {
        repository.deleteByCityId(cityId)
    }
}
