package odyseja.odysejapka.form

import odyseja.odysejapka.form.definition.DtEntry
import odyseja.odysejapka.form.definition.JudgeCount
import odyseja.odysejapka.form.definition.JudgesType
import odyseja.odysejapka.form.definition.ObjectiveBuckets
import odyseja.odysejapka.form.definition.OvertimeRule
import odyseja.odysejapka.form.definition.PenaltyEntry
import odyseja.odysejapka.form.definition.ProblemForm
import odyseja.odysejapka.form.definition.ProblemRange
import odyseja.odysejapka.form.definition.ScoringRule
import odyseja.odysejapka.form.definition.ScoringType
import odyseja.odysejapka.form.definition.StyleEntry
import odyseja.odysejapka.form.definition.SubjectiveRanges
import odyseja.odysejapka.form.sheet.DtSheetEntry
import odyseja.odysejapka.form.sheet.Issue
import odyseja.odysejapka.form.sheet.PenaltySheetEntry
import odyseja.odysejapka.form.sheet.PerformanceInfo
import odyseja.odysejapka.form.sheet.PerformanceTime
import odyseja.odysejapka.form.sheet.StyleSheetEntry
import odyseja.odysejapka.form.sheet.TeamSheet
import odyseja.odysejapka.form.sheet.TeamSheetView
import odyseja.odysejapka.form.sheet.WeightHeld
import odyseja.odysejapka.form.submission.SubmissionRequest

@DslMarker
annotation class FormDslMarker

// ---------------------------------------------------------------------------
// Form definition
// ---------------------------------------------------------------------------

fun formDefinition(block: FormDefinitionBuilder.() -> Unit): ProblemForm =
    FormDefinitionBuilder().apply(block).build()

@FormDslMarker
open class DtEntriesBuilder {
    protected val dtEntries = mutableListOf<DtEntry>()

    fun subjective(
        name: String,
        range: SubjectiveRanges = SubjectiveRanges.ONE_TO_TEN,
        judges: JudgesType = JudgesType.A,
        noElement: Boolean = false,
        translation: String? = null,
        id: Long? = null
    ) = scoring(name, ScoringRule(ScoringType.SUBJECTIVE, noElement, judges, subjectiveRange = range), translation, id)

    fun objective(
        name: String,
        bucket: ObjectiveBuckets = ObjectiveBuckets.ZERO_FIVE,
        judges: JudgesType = JudgesType.A,
        noElement: Boolean = false,
        translation: String? = null,
        id: Long? = null
    ) = scoring(name, ScoringRule(ScoringType.OBJECTIVE, noElement, judges, objectiveBucket = bucket), translation, id)

    fun section(name: String, translation: String? = null, id: Long? = null, block: DtEntriesBuilder.() -> Unit) {
        dtEntries += DtEntry.Section(
            id,
            name,
            translation,
            dtEntries.size,
            DtEntriesBuilder().apply(block).buildDtEntries()
        )
    }

    fun group(name: String, translation: String? = null, id: Long? = null, block: DtEntriesBuilder.() -> Unit) {
        dtEntries += DtEntry.Group(
            id,
            name,
            translation,
            dtEntries.size,
            DtEntriesBuilder().apply(block).buildDtEntries()
        ).update()
    }

    internal fun buildDtEntries(): List<DtEntry> = dtEntries.toList()

    private fun scoring(name: String, scoring: ScoringRule, translation: String?, id: Long?) {
        dtEntries += DtEntry.Scoring(id, name, translation, dtEntries.size, scoring)
    }
}

class FormDefinitionBuilder : DtEntriesBuilder() {
    private val styleEntries = mutableListOf<StyleEntry>()
    private val penaltyEntries = mutableListOf<PenaltyEntry>()

    fun style(name: String, translation: String? = null, id: Long? = null) {
        styleEntries += StyleEntry(id, name, translation, StyleEntry.StyleType.PREDEFINED, styleEntries.size)
    }

    fun freeStyle(name: String, translation: String? = null, id: Long? = null) {
        styleEntries += StyleEntry(id, name, translation, StyleEntry.StyleType.FREE_TEAM_CHOICE, styleEntries.size)
    }

    fun penalty(name: String, min: Double = 0.0, max: Double = 10.0, translation: String? = null, id: Long? = null) {
        penaltyEntries += PenaltyEntry.Range(
            id,
            name,
            translation,
            penaltyEntries.size,
            PenaltyEntry.RangeData(min, max)
        )
    }

    fun discretePenalty(name: String, vararg values: Double, id: Long? = null) {
        penaltyEntries += PenaltyEntry.Discrete(
            id,
            name,
            null,
            penaltyEntries.size,
            PenaltyEntry.DiscreteData(values.toList())
        )
    }

    fun singlePenalty(name: String, value: Double, id: Long? = null) {
        penaltyEntries += PenaltyEntry.Single(id, name, null, penaltyEntries.size, PenaltyEntry.SingleData(value))
    }

    fun zeroBalsa(name: String, id: Long? = null) {
        penaltyEntries += PenaltyEntry.ZeroBalsa(id, name, null, penaltyEntries.size)
    }

    /** The overtime penalty row, placed among the other penalties where it is called. */
    fun overtime(points: Int = 1, seconds: Double = 2.0, id: Long? = null) {
        penaltyEntries += PenaltyEntry.Overtime(id, sortIndex = penaltyEntries.size, penaltyOvertime = OvertimeRule(points, seconds))
    }

    fun build() = ProblemForm(buildDtEntries(), styleEntries.toList(), penaltyEntries.toList())
}

fun ProblemForm.idOf(name: String): Long {
    val matches = allDtEntries().filter { it.name == name }.map { it.id } +
            styleEntries.filter { it.name == name }.map { it.id } +
            penaltyEntries.filter { it.name == name }.map { it.id }
    require(matches.size == 1) { "Expected exactly one form entry named '$name', found ${matches.size}" }
    return requireNotNull(matches.single()) { "Form entry '$name' has no id" }
}

fun ProblemForm.dt(name: String): DtEntry = allDtEntries().single { it.name == name }
fun ProblemForm.scoring(name: String): ScoringRule = (dt(name) as DtEntry.Scoring).scoring
fun ProblemForm.style(name: String): StyleEntry = styleEntries.single { it.name == name }
fun ProblemForm.penalty(name: String): PenaltyEntry = penaltyEntries.single { it.name == name }

val DtEntry.children: List<DtEntry>
    get() = when (this) {
        is DtEntry.Scoring -> emptyList()
        is DtEntry.Section -> entries
        is DtEntry.Group -> entries
    }

// ---------------------------------------------------------------------------
// Judges' results submitted for a performance
// ---------------------------------------------------------------------------

@FormDslMarker
class ResultsBuilder(private val form: ProblemForm) {
    var performanceAt: String = "10:00"
    var performanceTime: PerformanceTime? = PerformanceTime(8, 0)

    private val dt = linkedMapOf<Long, SubmissionRequest.DtResult>()
    private val style = linkedMapOf<Long, SubmissionRequest.StyleResult>()
    private val penalties = linkedMapOf<Long, List<SubmissionRequest.PenaltyResult>>()
    private var weightsHeld = emptyList<Double>()

    // Every call replaces what was set earlier for the same entry, so a test can start from a
    // complete set of results and override just the part it is about.

    /** Scores of DT A judges, in judge order. `null` leaves that judge empty. */
    fun dtA(entry: String, vararg scores: Long?) = updateDt(entry) { it.copy(a = scores.toList().toJudgeMap()) }

    /** Scores of DT B judges, in judge order. `null` leaves that judge empty. */
    fun dtB(entry: String, vararg scores: Long?) = updateDt(entry) { it.copy(b = scores.toList().toJudgeMap()) }

    fun noElement(entry: String, comment: String? = null) =
        updateDt(entry) { it.copy(noElement = true, comment = comment) }

    fun style(entry: String, vararg scores: Long?, styleName: String? = null) {
        val id = form.idOf(entry)
        style[id] = SubmissionRequest.StyleResult(id, scores.toList().toJudgeMap(), styleName)
    }

    fun penalty(entry: String, points: Long, comment: String? = null) {
        val id = form.idOf(entry)
        addPenalty(id, SubmissionRequest.PenaltyResult(id, points = points, comment = comment))
    }

    fun zeroBalsa(entry: String, comment: String? = null) {
        val id = form.idOf(entry)
        addPenalty(id, SubmissionRequest.PenaltyResult(id, zeroBalsa = true, comment = comment))
    }

    fun addPenalty(id: Long, result: SubmissionRequest.PenaltyResult) {
        penalties[id] = penalties[id]?.plus(result) ?: listOf(result)
    }

    fun weightsHeld(vararg kg: Double) {
        weightsHeld = kg.toList()
    }

    fun build() = SubmissionRequest(
        performanceAt = performanceAt,
        performanceTime = performanceTime,
        dt = dt.values.toList(),
        style = style.values.toList(),
        penalties = penalties.values.toList().flatten(),
        weightsHeld = weightsHeld,
    )

    private fun updateDt(entry: String, update: (SubmissionRequest.DtResult) -> SubmissionRequest.DtResult) {
        val id = form.idOf(entry)
        dt[id] = update(dt[id] ?: SubmissionRequest.DtResult(id))
    }
}

// ---------------------------------------------------------------------------
// Reading a team sheet returned by the API
// ---------------------------------------------------------------------------

fun TeamSheet.dtNames(): List<String> = allDtEntries().map { it.name }
fun TeamSheet.dtEntry(name: String): DtSheetEntry = allDtEntries().single { it.name == name }
fun TeamSheet.dt(name: String): DtSheetEntry.Scoring = dtEntry(name) as DtSheetEntry.Scoring
fun TeamSheet.style(name: String): StyleSheetEntry = styleEntries.single { it.entry.name == name }
fun TeamSheet.penalty(name: String): PenaltySheetEntry = penaltyEntries.single { it.entry.name == name }
fun TeamSheet.penalties(name: String): List<PenaltySheetEntry> = penaltyEntries.filter { it.entry.name == name }
fun TeamSheet.scoringEntries(): List<DtSheetEntry.Scoring> = allDtEntries().filterIsInstance<DtSheetEntry.Scoring>()

/** Errors as `entry name to rule` (a penalty's type name for penalties); issues outside the entries use their field, e.g. `PERFORMANCE_AT`. */
fun TeamSheetView.errors(): List<Pair<String, String>> = issues(Issue.Severity.ERROR)

fun TeamSheetView.missing(): List<Pair<String, String>> = issues(Issue.Severity.MISSING)

fun TeamSheetView.anomalies(): List<Pair<String, String>> = issues(Issue.Severity.ANOMALY)

private fun TeamSheetView.issues(severity: Issue.Severity): List<Pair<String, String>> {
    val names = sheet.allDtEntries().associate { it.id to it.name } +
            sheet.styleEntries.associate { it.entry.id to it.entry.name }
    val penaltyNames = sheet.penaltyEntries.associate { it.id to it.entry.name }
    return issues.filter { it.severity == severity }
        .map {
            when (it.field) {
                Issue.Field.ENTRY -> names.getValue(it.entryId)
                Issue.Field.PENALTY -> penaltyNames.getValue(it.penaltyId!!)
                else -> it.field.name
            } to it.rule
        }
}

// ---------------------------------------------------------------------------
// Team sheet built in memory, for unit tests that don't need the API
// ---------------------------------------------------------------------------

fun teamSheet(block: TeamSheetBuilder.() -> Unit): TeamSheet = TeamSheetBuilder(IdSequence()).apply(block).build()

class IdSequence {
    private var next = 1L
    fun next() = next++
}

@FormDslMarker
open class DtSheetEntriesBuilder(protected val ids: IdSequence) {
    protected val dtEntries = mutableListOf<DtSheetEntry>()

    fun dt(
        name: String,
        a: List<Long?> = emptyList(),
        b: List<Long?> = emptyList(),
        noElement: Boolean = false,
        translation: String? = null
    ) {
        dtEntries += DtSheetEntry.Scoring(
            id = ids.next(), name = name, translation = translation, sortIndex = dtEntries.size,
            scoring = ScoringRule(ScoringType.SUBJECTIVE, noElementEnabled = noElement, judges = JudgesType.A_PLUS_B),
            a = a.toJudgeMap(), b = b.toJudgeMap(), noElement = noElement
        )
    }

    fun section(name: String, translation: String? = null, block: DtSheetEntriesBuilder.() -> Unit) {
        dtEntries += DtSheetEntry.Section(
            ids.next(),
            name,
            translation,
            dtEntries.size,
            DtSheetEntriesBuilder(ids).apply(block).buildDtEntries()
        )
    }

    fun group(name: String, translation: String? = null, subjectiveRanges: ProblemRange? = null, objectiveBuckets: List<Int>? = null,
              block: DtSheetEntriesBuilder.() -> Unit) {

        val entries = DtSheetEntriesBuilder(ids).apply(block).buildDtEntries()
        val scoring = getSheetEntryGroupScoring(entries)

        dtEntries += DtSheetEntry.Group(
            ids.next(),
            name,
            translation,
            dtEntries.size,
            entries,
            scoring,
            subjectiveRanges,
            objectiveBuckets
        )
    }

    private fun getSheetEntryGroupScoring(entries: List<DtSheetEntry>): ScoringRule {
        val scoringType = if (entries.filterIsInstance<DtSheetEntry.Scoring>().any{it.scoring.scoringType == ScoringType.OBJECTIVE})
            ScoringType.OBJECTIVE
        else ScoringType.SUBJECTIVE

        return ScoringRule(
            scoringType = scoringType,
            noElementEnabled = entries.filterIsInstance<DtSheetEntry.Scoring>().groupingBy { it.scoring.noElementEnabled }
                .eachCount().maxBy { it.value }.key,
            judges = entries.filterIsInstance<DtSheetEntry.Scoring>().groupingBy { it.scoring.judges }
                .eachCount().maxBy { it.value }.key
        )
    }

    internal fun buildDtEntries() = dtEntries.toList()
}

class TeamSheetBuilder(ids: IdSequence) : DtSheetEntriesBuilder(ids) {
    var teamName = "Team A"
    var cityName = "City 1"
    var problem = 1
    var age = 1
    var performanceAt = "10:00"
    var performanceTime = PerformanceTime(8, 0)
    var weightsHeld: List<Double>? = null

    private val styleEntries = mutableListOf<StyleSheetEntry>()
    private val penaltyEntries = mutableListOf<PenaltySheetEntry>()
    private val availablePenalties = mutableListOf<PenaltyEntry>()
    /** The problem has an overtime penalty row; [points] are what the time over the limit came to. */
    fun overtime(points: Long?, rule: OvertimeRule = OvertimeRule()) {
        val entry = PenaltyEntry.Overtime(ids.next(), sortIndex = availablePenalties.size, penaltyOvertime = rule)
        availablePenalties += entry
        if (points != null) penaltyEntries += PenaltySheetEntry("overtime-${entry.id}", entry, points)
    }

    fun style(name: String, vararg scores: Long?, translation: String? = null) {
        val entry = StyleEntry(ids.next(), name, translation, sortIndex = styleEntries.size)
        styleEntries += StyleSheetEntry(entry, scores.toList().toJudgeMap())
    }

    fun penalty(name: String, points: Long?, translation: String? = null) {
        val entry = PenaltyEntry.Range(ids.next(), name, translation, penaltyEntries.size)
        availablePenalties += entry
        penaltyEntries += PenaltySheetEntry("penalty-${entry.id}", entry, points)
    }

    fun build() = TeamSheet(
        performance = PerformanceInfo(1, teamName, cityName, problem, age, isFo = false),
        judges = JudgeCount(),
        performanceAt = performanceAt,
        performanceTime = performanceTime,
        dtEntries = buildDtEntries(),
        styleEntries = styleEntries.toList(),
        availablePenalties = availablePenalties.toList(),
        penaltyEntries = penaltyEntries.toList(),
        weightHeld = weightsHeld?.let { WeightHeld(it) },
    )
}

private fun List<Long?>.toJudgeMap(): Map<Int, Long?> = withIndex().associate { (i, score) -> i + 1 to score }
