package odyseja.odysejapka.form.definition

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import kotlin.math.ceil
import kotlin.math.min

/**
 * Scoring sheet of one problem as defined by the administrator: which long-term (DT), style and penalty
 * entries a team is scored on. Not tied to any team – see [odyseja.odysejapka.form.sheet.TeamSheet] for that.
 *
 * Entries without an id are new; [ProblemFormService] assigns ids when the form is saved.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
data class ProblemForm(
    val dtEntries: List<DtEntry> = emptyList(),
    val styleEntries: List<StyleEntry> = emptyList(),
    val penaltyEntries: List<PenaltyEntry> = emptyList(),
) {
    fun allDtEntries(): List<DtEntry> = dtEntries.flatMap { listOf(it) + it.descendants() }

    fun allIds(): List<Long> =
        (allDtEntries().map { it.id } + styleEntries.map { it.id } + penaltyEntries.map { it.id }).filterNotNull()

    companion object {
        val EMPTY = ProblemForm()
    }
}

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes(
    JsonSubTypes.Type(DtEntry.Scoring::class, name = "SCORING"),
    JsonSubTypes.Type(DtEntry.Section::class, name = "SECTION"),
    JsonSubTypes.Type(DtEntry.Group::class, name = "SCORING_GROUP"),
)
sealed interface DtEntry {
    val id: Long?
    val name: String
    val translation: String?
    val sortIndex: Int

    fun descendants(): List<DtEntry> = when (this) {
        is Scoring -> emptyList()
        is Section -> entries.flatMap { listOf(it) + it.descendants() }
        is Group -> entries.flatMap { listOf(it) + it.descendants() }
    }

    /** Kategoria – element punktacji, za który drużyna jest oceniana. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Scoring(
        override val id: Long? = null,
        override val name: String,
        override val translation: String? = null,
        override val sortIndex: Int = 0,
        val scoring: ScoringRule,
    ) : DtEntry

    /** Sekcja – nagłówek w punktacji, który grupuje kategorie, ale sam w sobie nie przechowuje wartości punktowej. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Section(
        override val id: Long? = null,
        override val name: String,
        override val translation: String? = null,
        override val sortIndex: Int = 0,
        val entries: List<DtEntry> = emptyList(),
    ) : DtEntry

    /** Grupa punktowa – element, który w punktacji problemu widnieje jako osobna kategoria, ale w rzeczywistości składa się z kilku.
     * Przechowuje wartości punktowe, które mogą się różnić od sumy jej elementów (np. od 2 do 15, gdy w jej skład wchodzą dwie kategorie od 1 do 7).
     * */
    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Group(
        override val id: Long? = null,
        override val name: String,
        override val translation: String? = null,
        override val sortIndex: Int = 0,
        val entries: List<DtEntry> = emptyList(),
        val scoring: ScoringRule? = null,
        val subjectiveRange: ProblemRange? = null,
        val objectiveBucket: List<Int>? = null,
    ) : DtEntry {
        fun update(): Group {
            val scoringType = determineScoringType()
            val scoring = scoring?.copy(scoringType = scoringType) ?: ScoringRule(scoringType)
            return this.copy(
                scoring = scoring,
                subjectiveRange = if (scoringType == ScoringType.SUBJECTIVE) determineSubjectiveRange() else null,
                objectiveBucket = if (scoringType == ScoringType.OBJECTIVE) determineObjectiveBucket() else null
            )
        }

        fun updateDescendants(): Group {
            if (scoring == null) return this
            val newEntries = mutableListOf<DtEntry>()
            descendants().forEach { descendant ->
                newEntries += when (descendant) {
                    is Section -> descendant
                    is Group -> descendant.updateDescendants()
                    is Scoring -> descendant.copy(scoring = ScoringRule(
                        scoring.scoringType,
                        scoring.noElementEnabled,
                        scoring.judges,
                        descendant.scoring.subjectiveRange,
                        descendant.scoring.objectiveBucket
                    ))
                }
            }
            return this.copy(entries = newEntries)
        }

        private fun determineScoringType(): ScoringType {
            if (descendants().filterIsInstance<Scoring>().any{it.scoring.scoringType == ScoringType.OBJECTIVE}) return ScoringType.OBJECTIVE
            return ScoringType.SUBJECTIVE
        }

        private fun determineSubjectiveRange(): ProblemRange {
            val min = descendants().filterIsInstance<Scoring>().sumOf { it.scoring.subjectiveRange?.problemRange?.min ?: 0 }
            val max = descendants().filterIsInstance<Scoring>().sumOf { it.scoring.subjectiveRange?.problemRange?.max ?: 0 }
            return ProblemRange(min, max)
        }

        private fun determineObjectiveBucket(): List<Int> {
            val buckets = descendants()
                .filterIsInstance<Scoring>()
                .map { it.scoring.objectiveBucket?.buckets ?: emptyList() }
                .toTypedArray()

            return possibleBucketCombinations(*buckets)

        }

        private fun possibleBucketCombinations(vararg lists: List<Int>): List<Int> =
            lists
                .fold(listOf(0)) { acc, bucket ->
                    acc.flatMap { list -> bucket.map { element -> list + element } }
                }.distinct().sorted()
    }
}

data class ScoringRule(
    val scoringType: ScoringType,
    val noElementEnabled: Boolean = false,
    val judges: JudgesType = JudgesType.A,
    val subjectiveRange: SubjectiveRanges? = null,
    val objectiveBucket: ObjectiveBuckets? = null
)

enum class ScoringType { SUBJECTIVE, OBJECTIVE }

enum class JudgesType(val a: Boolean, val b: Boolean) {
    A(a = true, b = false),
    B(a = false, b = true),
    A_PLUS_B(a = true, b = true),
}

@JsonIgnoreProperties(ignoreUnknown = true)
data class StyleEntry(
    val id: Long? = null,
    val name: String,
    val translation: String? = null,
    val styleType: StyleType = StyleType.PREDEFINED,
    val sortIndex: Int = 0,
) {
    enum class StyleType { PREDEFINED, FREE_TEAM_CHOICE }
}

@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "penaltyType",
    defaultImpl = PenaltyEntry.Range::class
)
@JsonSubTypes(
    JsonSubTypes.Type(PenaltyEntry.Range::class, name = "RANGE"),
    JsonSubTypes.Type(PenaltyEntry.Discrete::class, name = "DISCRETE"),
    JsonSubTypes.Type(PenaltyEntry.Single::class, name = "SINGLE"),
    JsonSubTypes.Type(PenaltyEntry.ZeroBalsa::class, name = "ZERO_BALSA"),
    JsonSubTypes.Type(PenaltyEntry.Overtime::class, name = "OVERTIME"),
)
sealed interface PenaltyEntry {
    val id: Long?
    val name: String
    val translation: String?
    val sortIndex: Int

    /** Any number of points between [RangeData.min] and [RangeData.max]. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Range(
        override val id: Long? = null,
        override val name: String,
        override val translation: String? = null,
        override val sortIndex: Int = 0,
        val penaltyRange: RangeData = RangeData(0.0, 10.0),
    ) : PenaltyEntry

    /** One of the listed point values. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Discrete(
        override val id: Long? = null,
        override val name: String,
        override val translation: String? = null,
        override val sortIndex: Int = 0,
        val penaltyDiscrete: DiscreteData,
    ) : PenaltyEntry

    /** Either nothing or exactly [SingleData.value] points. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Single(
        override val id: Long? = null,
        override val name: String,
        override val translation: String? = null,
        override val sortIndex: Int = 0,
        val penaltySingle: SingleData,
    ) : PenaltyEntry

    /** Problem 4: the balsa structure held no weight. A flag, not points. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    data class ZeroBalsa(
        override val id: Long? = null,
        override val name: String,
        override val translation: String? = null,
        override val sortIndex: Int = 0,
    ) : PenaltyEntry

    /**
     * Exceeding the regular performance time; artistic problems only, at most one per form. Not entered by judges:
     * the points are computed from the performance time by [OvertimeRule.pointsFor]. The entry only says where
     * the row sits among the other penalties and what the rule is.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Overtime(
        override val id: Long? = null,
        override val name: String = DEFAULT_NAME,
        override val translation: String? = DEFAULT_TRANSLATION,
        override val sortIndex: Int = 0,
        val penaltyOvertime: OvertimeRule = OvertimeRule(),
    ) : PenaltyEntry {
        companion object {
            const val DEFAULT_NAME = "Przekroczenie regulaminowego czasu"
            const val DEFAULT_TRANSLATION = "Over time limit"
        }
    }

    data class RangeData(val min: Double, val max: Double) {
        init {
            require(min <= max) { "Range min ($min) must be <= max ($max)" }
        }
    }

    data class DiscreteData(val values: List<Double>) {
        init {
            require(values.isNotEmpty()) { "Discrete values list cannot be empty" }
        }
    }

    data class SingleData(val value: Double)

}

/**
 * [points] for every started [seconds] over the regular time, e.g. 1 point per 2 seconds gives
 * 14 points for 27 seconds over. Not entered by judges: computed from the performance time.
 */
data class OvertimeRule(val points: Int = 1, val seconds: Double = 2.0) {
    init {
        require(seconds > 0) { "Overtime seconds must be positive" }
    }

    /** `null` when the performance fits in the regular time. */
    fun pointsFor(performanceSeconds: Int): Long? {
        val overtime = performanceSeconds - REGULAR_SECONDS
        if (overtime <= 0) return null
        return min(points * ceil(overtime / seconds).toLong(), MAX_POINTS)
    }

    companion object {
        const val REGULAR_SECONDS = 8 * 60
        const val MAX_POINTS = 30L
    }
}

/** A combination of DT A, DT B and style judges, not yet tied to any competition. */
data class JudgeCount(
    val dtA: Int = 1,
    val dtB: Int = 1,
    val style: Int = 1,
)