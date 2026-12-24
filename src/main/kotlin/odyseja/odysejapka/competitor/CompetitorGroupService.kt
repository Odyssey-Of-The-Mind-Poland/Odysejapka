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
        GroupId(
            performance.problemEntity.id,
            performance.ageEntity.id,
            performance.league ?: "",
            performance.stageEntity.number
        ).validate(performance.isForeignTeam())

    /** Grupy występujące w harmonogramie miasta, z zapisanymi ustawieniami (lub domyślnymi) i sceną. */
    @Transactional
    fun getGroups(cityId: Int): List<CompetitorGroup> {
        cityService.getCity(cityId)
        val stages = performanceService.getPerformanceEntitiesByCity(cityId)
            .filter { it.problemEntity.id != 0 }
            .groupBy { groupIdOf(it) }
            .mapValues { (_, performances) -> performances.map { it.stageEntity.number }.groupingBy { it }.eachCount().maxBy { it.value }.key }

        return stages.map { (groupId) ->
            getOrCreate(cityId, groupId, isGuest = groupId.problem == null).toCompetitorGroup()
        }.sortedWith(compareBy({ it.stage }, { it.groupId.problem }, { it.groupId.age }, { it.groupId.league }))
    }

    fun getJudgeCount(cityId: Int, groupId: GroupId): JudgeCount =
        repository.findByCityIdAndProblemAndAgeAndLeagueAndStage(cityId, groupId.problem, groupId.age, groupId.league, groupId.stage)
            ?.judgeCount() ?: JudgeCount()

    fun getJudgeCount(performance: PerformanceEntity): JudgeCount =
        getJudgeCount(performance.cityEntity.id, groupIdOf(performance))

    @Transactional
    fun getOrCreate(cityId: Int, groupId: GroupId, isGuest: Boolean = false): CompetitorGroupEntity {
        return repository.findByCityIdAndProblemAndAgeAndLeagueAndStage(
            cityId,
            groupId.problem,
            groupId.age,
            groupId.league,
            groupId.stage
        )
            ?: repository.save(
                CompetitorGroupEntity(
                    city = cityService.getCity(cityId),
                    problem = groupId.problem,
                    age = groupId.age,
                    league = groupId.league,
                    stage = groupId.stage,
                    isGuest = isGuest
                )
            )
    }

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

    /**Tymczasowa funkcja na pobranie konkurencji ignorująca gości. Goście nie potrzebują przydziału spontana. */
    fun getIgnoringStage(cityId: Int, groupId: GroupId): CompetitorGroupEntity? {
        val validated = groupId.validate()
        return repository.findFirstByCityIdAndProblemAndAgeAndLeague(cityId, validated.problem!!, validated.age!!, groupId.league)
    }

    @Transactional
    fun deleteByCity(cityId: Int) {
        repository.deleteByCityId(cityId)
    }
}
