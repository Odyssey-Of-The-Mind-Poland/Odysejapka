package odyseja.odysejapka.spontan

import odyseja.odysejapka.timetable.PerformanceGroup

/**ID, po którym są identyfikowane konkurencje. Kombinacja [problem], [age], [league].
 *
 * W przypadku gości powyższe wartości są `null`. Goście są grupowani tylko po scenie i ze sobą nie konkurują.
 *
 * O ile [stage] nie definiuje konkurencji, dana konkurencja występuje zawsze na tej samej scenie.
 */
data class GroupId(
    val problem: Int?,
    val age: Int?,
    val league: String?,
    val stage: Int
) {
    fun validate(isGuest: Boolean = false): GroupId {
        if (isGuest) {
            return GroupId(problem = null, age = null, league = null, stage)
        }
        else {
            require(problem != null) {"Drużyna konkursowa musi mieć przydzielony problem"}
            require(age != null) {"Drużyna konkursowa musi mieć przydzieloną grupę wiekową"}
            require(league != null) {"Liga drużyny konkursowej nie może być null; może być pusta"}
            return GroupId(problem, age, league, stage)
        }
    }
}

fun PerformanceGroup.Group.toGroupId() = GroupId(
    problem = problem,
    age = age,
    league = league ?: "",
    stage = stage
).validate(guest)
