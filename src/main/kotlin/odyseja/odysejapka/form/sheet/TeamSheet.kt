package odyseja.odysejapka.form.sheet

import com.fasterxml.jackson.annotation.JsonIgnore
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import jakarta.persistence.Embeddable
import odyseja.odysejapka.form.definition.JudgeCount
import odyseja.odysejapka.form.definition.PenaltyEntry
import odyseja.odysejapka.form.definition.ProblemRange
import odyseja.odysejapka.form.definition.ScoringRule
import odyseja.odysejapka.form.definition.StyleEntry

/**
 * Scoring sheet of one team: the problem's form filled in with what the judges entered.
 * Every entry knows its own score; [scores] sums them up. This is the only place scores are computed –
 * the approval snapshot and the PDF both read them from here.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
data class TeamSheet(
    val performance: PerformanceInfo,
    val judges: JudgeCount,
    val performanceAt: String = "",
    val performanceTime: PerformanceTime = PerformanceTime.ZERO,
    val dtEntries: List<DtSheetEntry> = emptyList(),
    val styleEntries: List<StyleSheetEntry> = emptyList(),
    val availablePenalties: List<PenaltyEntry> = emptyList(),
    /** Given penalties in the order of the form. The overtime penalty is among them once the time was exceeded. */
    val penaltyEntries: List<PenaltySheetEntry> = emptyList(),
    /** Problem 4 only. */
    val weightHeld: WeightHeld? = null,
) {
    val scores: SheetScores
        get() = SheetScores(
            dt = dtEntries.sumOf { it.score },
            style = styleEntries.sumOf { it.score ?: 0.0 },
            penalty = penaltyEntries.sumOf { it.points?.toDouble() ?: 0.0 },
            weight = weightHeld?.weights?.sum(),
        )

    fun allDtEntries(): List<DtSheetEntry> = dtEntries.flatMap { listOf(it) + it.descendants() }

    /** Nothing has been entered yet: the form is not scored rather than incomplete. */
    @JsonIgnore
    fun isEmpty(): Boolean =
        performanceAt.isBlank() && performanceTime.isZero() &&
                allDtEntries().filterIsInstance<DtSheetEntry.Scoring>().none { it.isTouched() } &&
                styleEntries.none { it.scores.values.any { score -> score != null } } &&
                penaltyEntries.none { it.isTouched() } &&
                weightHeld?.weights.isNullOrEmpty()
}

data class PerformanceInfo(
    val performanceId: Int,
    val teamName: String,
    val cityName: String,
    val problem: Int,
    val age: Int,
    /** Final competition (as opposed to a regional one); judges use different subjective ranges there. */
    val isFo: Boolean,
)

/** How long the performance took. */
@Embeddable
data class PerformanceTime(val minutes: Int = 0, val seconds: Int = 0) {
    fun toSeconds(): Int = minutes * 60 + seconds

    @JsonIgnore
    fun isZero(): Boolean = toSeconds() == 0

    override fun toString(): String = "$minutes:${seconds.toString().padStart(2, '0')}"

    companion object {
        val ZERO = PerformanceTime()
    }
}

data class SheetScores(
    val dt: Double,
    val style: Double,
    val penalty: Double,
    /** Kilograms held by a problem 4 structure. Not points: RAK scales it against the group before adding it to DT. */
    val weight: Double?,
) {
    val total: Double get() = dt + style - penalty
}

/**
 * Judge maps hold one slot per judge of the city's judge team (1-based); an empty slot is `null`.
 * Judge types the entry is not scored by have no slots at all.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "kind")
@JsonSubTypes(
    JsonSubTypes.Type(DtSheetEntry.Scoring::class, name = "SCORING"),
    JsonSubTypes.Type(DtSheetEntry.Section::class, name = "SECTION"),
    JsonSubTypes.Type(DtSheetEntry.Group::class, name = "GROUP"),
)
sealed interface DtSheetEntry {
    val id: Long
    val name: String
    val translation: String?
    val sortIndex: Int
    val score: Double

    fun descendants(): List<DtSheetEntry> = when (this) {
        is Scoring -> emptyList()
        is Section -> entries.flatMap { listOf(it) + it.descendants() }
        is Group -> entries.flatMap { listOf(it) + it.descendants() }
    }

    /** Kategoria – element punktacji, za który drużyna jest oceniana. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Scoring(
        override val id: Long,
        override val name: String,
        override val translation: String? = null,
        override val sortIndex: Int = 0,
        val scoring: ScoringRule,
        val a: Map<Int, Long?> = emptyMap(),
        val b: Map<Int, Long?> = emptyMap(),
        val noElement: Boolean = false,
        val noElementComment: String? = null,
    ) : DtSheetEntry {
        @get:JsonIgnore
        val judgeScores: List<Long?> get() = a.values + b.values

        /** Average of the judges' scores; a missing element scores zero. */
        override val score: Double
            get() = if (noElement) 0.0 else judgeScores.filterNotNull().takeIf { it.isNotEmpty() }?.average() ?: 0.0

        @JsonIgnore
        fun isTouched() = noElement || judgeScores.any { it != null }
    }

    /** Sekcja – nagłówek w punktacji, który grupuje kategorie, ale sam w sobie nie przechowuje wartości punktowej. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Section(
        override val id: Long,
        override val name: String,
        override val translation: String? = null,
        override val sortIndex: Int = 0,
        val entries: List<DtSheetEntry> = emptyList(),
    ) : DtSheetEntry {
        override val score: Double get() = entries.sumOf { it.score }
    }

    /** Grupa punktowa – element, który w punktacji problemu widnieje jako osobna kategoria, ale w rzeczywistości składa się z kilku.
     * Przechowuje wartości punktowe, które mogą się różnić od sumy jej elementów (np. od 2 do 15, gdy w jej skład wchodzą dwie kategorie od 1 do 7).
     * */
    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Group(
        override val id: Long,
        override val name: String,
        override val translation: String? = null,
        override val sortIndex: Int = 0,
        val entries: List<DtSheetEntry> = emptyList(),
        val scoring: ScoringRule,
        val subjectiveRange: ProblemRange? = null,
        val objectiveBucket: List<Int>? = null,
    ) : DtSheetEntry {
        override val score: Double get() = entries.sumOf { it.score }
    }
}

@JsonIgnoreProperties(ignoreUnknown = true)
data class StyleSheetEntry(
    val entry: StyleEntry,
    val scores: Map<Int, Long?> = emptyMap(),
    /** Name of the element the team chose itself (free team choice). */
    val styleName: String? = null,
) {
    /** Average of the judges' scores, `null` until any judge scores. */
    val score: Double? get() = scores.values.filterNotNull().takeIf { it.isNotEmpty() }?.average()
}

/** One given penalty of type [entry]; [id] identifies it among other penalties of the same type. */
data class PenaltySheetEntry(
    val id: String,
    val entry: PenaltyEntry,
    val points: Long? = null,
    val zeroBalsa: Boolean = false,
    val comment: String? = null,
) {
    /** Entered by a judge; the overtime penalty is computed from the performance time, so it never is. */
    @JsonIgnore
    fun isTouched() = entry !is PenaltyEntry.Overtime && (points != null || zeroBalsa)

    @JsonIgnore
    fun isGiven() = when (entry) {
        is PenaltyEntry.Overtime -> false
        is PenaltyEntry.ZeroBalsa -> zeroBalsa
        else -> points != null && points != 0L
    }
}

data class WeightHeld(val weights: List<Double> = emptyList()) {
    companion object {
        val ALLOWED_WEIGHTS = listOf(2.5, 5.0, 10.0, 15.0, 20.0, 25.0)
        const val FIRST_WEIGHT = 2.5
    }
}
