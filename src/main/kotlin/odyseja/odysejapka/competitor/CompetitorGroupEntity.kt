package odyseja.odysejapka.competitor

import jakarta.persistence.*
import odyseja.odysejapka.city.CityEntity
import odyseja.odysejapka.form.definition.JudgeCount
import odyseja.odysejapka.spontan.GroupId
import org.hibernate.annotations.OnDelete
import org.hibernate.annotations.OnDeleteAction

/** Jeden globalny obiekt identyfikujący drużyny konkurujące ze sobą w mieście. */
@Entity
@Table(
    name = "competitor_group",
    uniqueConstraints = [UniqueConstraint(columnNames = ["city_id", "problem", "age", "league"])]
)
class CompetitorGroupEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "city_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    var city: CityEntity? = null,

    @Column(nullable = true)
    var problem: Int? = 0,

    @Column(nullable = true)
    var age: Int? = 0,

    @Column(nullable = true)
    var league: String? = "",

    @Column(nullable = false)
    var isGuest: Boolean = false,

    @Column(nullable = false)
    var stage: Int,

    @Column(name = "judge_count_dt_a", nullable = false)
    var judgeCountDtA: Int = 1,

    @Column(name = "judge_count_dt_b", nullable = false)
    var judgeCountDtB: Int = 1,

    @Column(name = "judge_count_style", nullable = false)
    var judgeCountStyle: Int = 1,
    ) {
    fun toGroupId() = GroupId(problem, age, league, stage)

    fun judgeCount() = JudgeCount(judgeCountDtA, judgeCountDtB, judgeCountStyle)

    fun toCompetitorGroup() = CompetitorGroup(
        id = id,
        cityId = city?.id ?: 0,
        label = getLabel(),
        groupId = toGroupId(),
        stage = stage,
        guest = isGuest,
        judgeCount = judgeCount(),
    )

    fun getLabel(): String {
        GroupId(problem, age, league, stage).validate(isGuest)

        if (isGuest) return "Goście · Scena $stage"
        var label = "Problem $problem · Grupa wiekowa $age"
        if (league!!.isNotBlank()) label += " · Liga $league"
        return label
    }
}