package odyseja.odysejapka.form

import odyseja.odysejapka.form.LongTermFormEntry.EntryType
import odyseja.odysejapka.form.LongTermFormEntry.JudgesType
import odyseja.odysejapka.form.LongTermFormEntry.ScoringData
import odyseja.odysejapka.form.LongTermFormEntry.ScoringType
import odyseja.odysejapka.form.PerformanceResultsRequest.PerformanceResult

@DslMarker
annotation class FormDslMarker

// ---------------------------------------------------------------------------
// Form definition
// ---------------------------------------------------------------------------

fun formDefinition(block: FormDefinitionBuilder.() -> Unit): FormData =
    FormDefinitionBuilder().apply(block).build()

@FormDslMarker
open class LongTermEntriesBuilder {
    protected val dtEntries = mutableListOf<LongTermFormEntry>()

    fun subjective(
        name: String,
        range: SubjectiveRanges = SubjectiveRanges.ONE_TO_TEN,
        judges: JudgesType = JudgesType.A,
        noElement: Boolean = false,
        translation: String? = null,
        id: Long? = null
    ) = scoring(name, ScoringData(ScoringType.SUBJECTIVE, noElement, judges, subjectiveRange = range), translation, id)

    fun objective(
        name: String,
        bucket: ObjectiveBuckets = ObjectiveBuckets.ZERO_FIVE,
        judges: JudgesType = JudgesType.A,
        noElement: Boolean = false,
        translation: String? = null,
        id: Long? = null
    ) = scoring(name, ScoringData(ScoringType.OBJECTIVE, noElement, judges, objectiveBucket = bucket), translation, id)

    fun section(name: String, translation: String? = null, id: Long? = null, block: LongTermEntriesBuilder.() -> Unit) =
        nested(name, EntryType.SECTION, translation, id, block)

    fun group(name: String, translation: String? = null, id: Long? = null, block: LongTermEntriesBuilder.() -> Unit) =
        nested(name, EntryType.SCORING_GROUP, translation, id, block)

    internal fun buildDtEntries(): List<LongTermFormEntry> = dtEntries.toList()

    private fun scoring(name: String, scoring: ScoringData, translation: String?, id: Long?) {
        dtEntries += LongTermFormEntry(
            id = id, name = name, type = EntryType.SCORING, translation = translation,
            scoring = scoring, sortIndex = dtEntries.size
        )
    }

    private fun nested(name: String, type: EntryType, translation: String?, id: Long?, block: LongTermEntriesBuilder.() -> Unit) {
        dtEntries += LongTermFormEntry(
            id = id, name = name, type = type, translation = translation,
            entries = LongTermEntriesBuilder().apply(block).buildDtEntries(), sortIndex = dtEntries.size
        )
    }
}

class FormDefinitionBuilder : LongTermEntriesBuilder() {
    private val styleEntries = mutableListOf<StyleFormEntry>()
    private val penaltyEntries = mutableListOf<PenaltyFormEntry>()

    fun style(name: String, translation: String? = null, id: Long? = null) =
        addStyle(name, StyleFormEntry.StyleType.PREDEFINED, translation, id)

    fun freeStyle(name: String, translation: String? = null, id: Long? = null) =
        addStyle(name, StyleFormEntry.StyleType.FREE_TEAM_CHOICE, translation, id)

    fun penalty(name: String, min: Double = 0.0, max: Double = 10.0, translation: String? = null, id: Long? = null) =
        addPenalty(name, translation, id) {
            copy(penaltyType = PenaltyFormEntry.PenaltyType.RANGE, penaltyRange = PenaltyFormEntry.RangeData(min, max))
        }

    fun discretePenalty(name: String, vararg values: Double, id: Long? = null) =
        addPenalty(name, null, id) {
            copy(
                penaltyType = PenaltyFormEntry.PenaltyType.DISCRETE, penaltyRange = null,
                penaltyDiscrete = PenaltyFormEntry.DiscreteData(values.toList())
            )
        }

    fun singlePenalty(name: String, value: Double, id: Long? = null) =
        addPenalty(name, null, id) {
            copy(
                penaltyType = PenaltyFormEntry.PenaltyType.SINGLE, penaltyRange = null,
                penaltySingle = PenaltyFormEntry.SingleData(value)
            )
        }

    fun zeroBalsa(name: String, id: Long? = null) =
        addPenalty(name, null, id) { copy(penaltyType = PenaltyFormEntry.PenaltyType.ZERO_BALSA, penaltyRange = null) }

    fun build() = FormData(buildDtEntries(), styleEntries.toList(), penaltyEntries.toList())

    private fun addStyle(name: String, type: StyleFormEntry.StyleType, translation: String?, id: Long?) {
        styleEntries += StyleFormEntry(id, name, translation, type, sortIndex = styleEntries.size)
    }

    private fun addPenalty(name: String, translation: String?, id: Long?, configure: PenaltyFormEntry.() -> PenaltyFormEntry) {
        val base = PenaltyFormEntry(id, name, translation, sortIndex = penaltyEntries.size, penaltyRange = PenaltyFormEntry.RangeData(0.0, 10.0))
        penaltyEntries += base.configure()
    }
}

fun FormData.allDtEntries(): List<LongTermFormEntry> {
    fun flatten(entries: List<LongTermFormEntry>): List<LongTermFormEntry> = entries.flatMap { listOf(it) + flatten(it.entries) }
    return flatten(dtEntries)
}

fun FormData.idOf(name: String): Long {
    val matches = allDtEntries().filter { it.name == name }.map { it.id } +
            styleEntries.filter { it.name == name }.map { it.id } +
            penaltyEntries.filter { it.name == name }.map { it.id }
    require(matches.size == 1) { "Expected exactly one form entry named '$name', found ${matches.size}" }
    return requireNotNull(matches.single()) { "Form entry '$name' has no id" }
}

fun FormData.dt(name: String): LongTermFormEntry = allDtEntries().single { it.name == name }
fun FormData.style(name: String): StyleFormEntry = styleEntries.single { it.name == name }
fun FormData.penalty(name: String): PenaltyFormEntry = penaltyEntries.single { it.name == name }

// ---------------------------------------------------------------------------
// Judges' results submitted for a performance
// ---------------------------------------------------------------------------

@FormDslMarker
class ResultsBuilder(private val form: FormData) {
    var performanceAt: String = "10:00"
    var performanceTime: String = "8:00"

    private val results = mutableListOf<PerformanceResult>()
    private val noElementComments = mutableMapOf<Long, String?>()
    private val weightHeld = mutableMapOf<Long, List<Double>>()

    // Every call replaces what was set earlier for the same entry, so a test can start from a
    // complete set of results and override just the part it is about.

    /** Scores of DT A judges, in judge order. `null` leaves that judge empty. */
    fun dtA(entry: String, vararg scores: Long?) = judges(entry, JudgeType.DT_A, scores.toList())

    /** Scores of DT B judges, in judge order. `null` leaves that judge empty. */
    fun dtB(entry: String, vararg scores: Long?) = judges(entry, JudgeType.DT_B, scores.toList())

    fun style(entry: String, vararg scores: Long?, styleName: String? = null) =
        judges(entry, JudgeType.STYLE, scores.toList(), styleName)

    fun noElement(entry: String, comment: String? = null) {
        noElementComments[form.idOf(entry)] = comment
    }

    // Penalties are sent the same way the forms-ui does: a single STYLE judge result.
    fun penalty(entry: String, points: Long, comment: String? = null) {
        val id = form.idOf(entry)
        results.removeAll { it.entryId == id }
        results += PerformanceResult(id, JudgeType.STYLE, 1, points, comment = comment)
    }

    fun zeroBalsa(entry: String, comment: String? = null) {
        val id = form.idOf(entry)
        results.removeAll { it.entryId == id }
        results += PerformanceResult(id, JudgeType.STYLE, 1, 0, zeroBalsa = true, comment = comment)
    }

    fun weightsHeld(vararg kg: Double) {
        weightHeld[WeightHeldFormEntry.PROBLEM_4_ENTRY_ID] = kg.toList()
    }

    fun build(): PerformanceResultsRequest {
        val noElementWithoutScores = noElementComments.keys
            .filter { id -> results.none { it.entryId == id } }
            .map { id -> PerformanceResult(id, JudgeType.DT_A, 1, 0) }
        val flagged = (results + noElementWithoutScores).map { result ->
            if (result.entryId in noElementComments) {
                result.copy(noElement = true, comment = noElementComments[result.entryId])
            } else result
        }
        return PerformanceResultsRequest(
            results = flagged,
            weightHeldResults = weightHeld.takeIf { it.isNotEmpty() },
            performanceAt = performanceAt,
            performanceTime = performanceTime
        )
    }

    private fun judges(entry: String, type: JudgeType, scores: List<Long?>, styleName: String? = null) {
        val id = form.idOf(entry)
        results.removeAll { it.entryId == id && it.judgeType == type }
        scores.forEachIndexed { index, score ->
            if (score != null) results += PerformanceResult(id, type, index + 1, score, styleName = styleName)
        }
    }
}

// ---------------------------------------------------------------------------
// Reading a team form returned by the API
// ---------------------------------------------------------------------------

fun TeamForm.allDtEntries(): List<TeamForm.DtTeamFormEntry> {
    fun flatten(entries: List<TeamForm.DtTeamFormEntry>): List<TeamForm.DtTeamFormEntry> =
        entries.flatMap { listOf(it) + flatten(it.nestedEntries) }
    return flatten(dtEntries)
}

fun TeamForm.dt(name: String) = allDtEntries().single { it.entry.name == name }
fun TeamForm.style(name: String) = styleEntries.single { it.entry.name == name }
fun TeamForm.penalty(name: String) = penaltyEntries.single { it.entry.name == name }

val TeamForm.DtTeamFormEntry.a: Map<Int, Long?> get() = results[JudgeType.DT_A].orEmpty()
val TeamForm.DtTeamFormEntry.b: Map<Int, Long?> get() = results[JudgeType.DT_B].orEmpty()
val TeamForm.StyleTeamFormEntry.scores: Map<Int, Long?> get() = results[JudgeType.STYLE].orEmpty()

/** Validation errors as `entry name to rule`; entries without a name (e.g. performance fields) use their id. */
fun TeamForm.errors(): List<Pair<String, String>> = validationErrors.map { entryLabel(it.entryId) to it.rule }

fun TeamForm.anomalies(): List<Pair<String, String>> = anomalies.map { entryLabel(it.entryId) to it.rule }

val TeamForm.errorRules: List<String> get() = validationErrors.map { it.rule }

private fun TeamForm.entryLabel(id: Long): String {
    val names = allDtEntries().associate { it.entry.id to it.entry.name } +
            styleEntries.associate { it.entry.id to it.entry.name } +
            penaltyEntries.associate { it.entry.id to it.entry.name }
    return names[id] ?: id.toString()
}

// ---------------------------------------------------------------------------
// Team form built in memory, for unit tests that don't need the API
// ---------------------------------------------------------------------------

fun teamForm(block: TeamFormBuilder.() -> Unit): TeamForm = TeamFormBuilder(IdSequence()).apply(block).build()

class IdSequence {
    private var next = 1L
    fun next() = next++
}

@FormDslMarker
open class DtTeamFormEntriesBuilder(protected val ids: IdSequence) {
    protected val dtEntries = mutableListOf<TeamForm.DtTeamFormEntry>()

    fun dt(
        name: String,
        a: List<Long?> = emptyList(),
        b: List<Long?> = emptyList(),
        noElement: Boolean = false,
        translation: String? = null
    ) {
        val entry = LongTermFormEntry(
            id = ids.next(), name = name, type = EntryType.SCORING, translation = translation,
            scoring = ScoringData(ScoringType.SUBJECTIVE, noElementEnabled = noElement), sortIndex = dtEntries.size
        )
        dtEntries += TeamForm.DtTeamFormEntry(
            entry = entry,
            results = mapOf(JudgeType.DT_A to a.toJudgeMap(), JudgeType.DT_B to b.toJudgeMap()),
            noElement = noElement
        )
    }

    fun section(name: String, translation: String? = null, block: DtTeamFormEntriesBuilder.() -> Unit) =
        nested(name, EntryType.SECTION, translation, block)

    fun group(name: String, translation: String? = null, block: DtTeamFormEntriesBuilder.() -> Unit) =
        nested(name, EntryType.SCORING_GROUP, translation, block)

    internal fun buildDtEntries() = dtEntries.toList()

    private fun nested(name: String, type: EntryType, translation: String?, block: DtTeamFormEntriesBuilder.() -> Unit) {
        val entry = LongTermFormEntry(id = ids.next(), name = name, type = type, translation = translation, sortIndex = dtEntries.size)
        dtEntries += TeamForm.DtTeamFormEntry(
            entry = entry,
            results = emptyMap(),
            nestedEntries = DtTeamFormEntriesBuilder(ids).apply(block).buildDtEntries()
        )
    }
}

class TeamFormBuilder(ids: IdSequence) : DtTeamFormEntriesBuilder(ids) {
    var teamName = "Team A"
    var cityName = "City 1"
    var problem = 1
    var age = 1
    var performanceAt = "10:00"
    var performanceTime = "8:00"

    private val styleEntries = mutableListOf<TeamForm.StyleTeamFormEntry>()
    private val penaltyEntries = mutableListOf<TeamForm.PenaltyTeamFormEntry>()

    fun style(name: String, vararg scores: Long?, translation: String? = null) {
        val entry = StyleFormEntry(ids.next(), name, translation, sortIndex = styleEntries.size)
        styleEntries += TeamForm.StyleTeamFormEntry(entry, mapOf(JudgeType.STYLE to scores.toList().toJudgeMap()))
    }

    fun penalty(name: String, points: Long?, translation: String? = null) {
        val entry = PenaltyFormEntry(ids.next(), name, translation, sortIndex = penaltyEntries.size, penaltyRange = PenaltyFormEntry.RangeData(0.0, 10.0))
        penaltyEntries += TeamForm.PenaltyTeamFormEntry(entry, points)
    }

    fun build() = TeamForm(
        performanceId = 1, teamName = teamName, cityName = cityName, problem = problem, age = age, isFo = false,
        performanceAt = performanceAt, performanceTime = performanceTime,
        dtEntries = buildDtEntries(), styleEntries = styleEntries.toList(), penaltyEntries = penaltyEntries.toList()
    )
}

private fun List<Long?>.toJudgeMap(): Map<Int, Long?> = withIndex().associate { (i, score) -> i + 1 to score }
