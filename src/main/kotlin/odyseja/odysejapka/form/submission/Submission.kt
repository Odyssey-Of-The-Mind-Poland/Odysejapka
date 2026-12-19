package odyseja.odysejapka.form.submission

import odyseja.odysejapka.form.sheet.PerformanceTime
import java.util.UUID

/**
 * What the judges entered for one performance, keyed by form entry id. Stored as jsonb in `team_results`,
 * so it is decoupled from the API request ([SubmissionRequest]) on purpose.
 * Only filled-in values are kept: a judge missing from a map has not scored yet.
 */
data class Submission(
    val dt: Map<Long, DtInput> = emptyMap(),
    val style: Map<Long, StyleInput> = emptyMap(),
    val penalties: Map<Long, List<PenaltyInput>> = emptyMap(),
    val weightsHeld: List<Double> = emptyList(),
) {
    data class DtInput(
        val a: Map<Int, Long> = emptyMap(),
        val b: Map<Int, Long> = emptyMap(),
        val noElement: Boolean = false,
        val comment: String? = null,
    )

    data class StyleInput(
        val scores: Map<Int, Long> = emptyMap(),
        val styleName: String? = null,
    )

    /** One given penalty; a penalty type can be given several times, [id] tells them apart. */
    data class PenaltyInput(
        val id: String = UUID.randomUUID().toString(),
        val points: Long? = null,
        val zeroBalsa: Boolean = false,
        val comment: String? = null,
    )

    companion object {
        val EMPTY = Submission()
    }
}

data class SubmissionRequest(
    val performanceAt: String = "",
    val performanceTime: PerformanceTime? = null,
    val dt: List<DtResult> = emptyList(),
    val style: List<StyleResult> = emptyList(),
    val penalties: List<PenaltyResult> = emptyList(),
    val weightsHeld: List<Double> = emptyList(),
) {
    data class DtResult(
        val entryId: Long,
        val a: Map<Int, Long?> = emptyMap(),
        val b: Map<Int, Long?> = emptyMap(),
        val noElement: Boolean = false,
        val comment: String? = null,
    )

    data class StyleResult(
        val entryId: Long,
        val scores: Map<Int, Long?> = emptyMap(),
        val styleName: String? = null,
    )

    data class PenaltyResult(
        val entryId: Long,
        /** Set by the client to keep the penalty's identity across saves; a new one is generated when missing. */
        val id: String? = null,
        val points: Long? = null,
        val zeroBalsa: Boolean = false,
        val comment: String? = null,
    )

    fun toSubmission() = Submission(
        dt = dt.associate {
            it.entryId to Submission.DtInput(
                it.a.filled(),
                it.b.filled(),
                it.noElement,
                it.comment.orNull()
            )
        },
        style = style.associate { it.entryId to Submission.StyleInput(it.scores.filled(), it.styleName.orNull()) },
        penalties = penalties.groupBy { it.entryId }
            .mapValues { it.value.map { s -> Submission.PenaltyInput(s.id ?: UUID.randomUUID().toString(), s.points, s.zeroBalsa, s.comment.orNull()) } },
        weightsHeld = weightsHeld,
    )

    private fun Map<Int, Long?>.filled(): Map<Int, Long> =
        entries.mapNotNull { (judge, score) -> score?.let { judge to it } }.toMap()

    private fun String?.orNull() = this?.takeIf { it.isNotBlank() }
}
