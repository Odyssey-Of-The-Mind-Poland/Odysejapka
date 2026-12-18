package odyseja.odysejapka.form

data class TeamForm(
    val performanceId: Int,
    val teamName: String,
    val cityName: String,
    val problem: Int,
    val age: Int,
    val isFo: Boolean,
    val performanceAt: String = "",
    val performanceTime: PerformanceTime = PerformanceTime(0, 0),
    val dtEntries: List<DtTeamFormEntry>,
    val styleEntries: List<StyleTeamFormEntry>,
    val penaltyEntries: List<PenaltyTeamFormEntry>,
    val weightHeldEntries: List<WeightHeldTeamFormEntry> = emptyList(),
    val validationErrors: List<ValidationFailure> = emptyList(),
    val anomalies: List<Anomaly> = emptyList(),
    val canPreview: Boolean = false,
    val approved: Boolean = false,
    val judgeCount: JudgeCount = JudgeCount(1, 1, 1),
    val ranatra: Boolean = false
) {
    data class DtTeamFormEntry(
        val entry: LongTermFormEntry,
        val results: Map<JudgeType, Map<Int, Long?>>,
        val noElement: Boolean = false,
        val noElementComment: String? = null,
        val nestedEntries: List<DtTeamFormEntry> = emptyList()
    )

    data class StyleTeamFormEntry(
        val entry: StyleFormEntry,
        val results: Map<JudgeType, Map<Int, Long?>>,
        val styleName: String? = null
    )

    data class PenaltyTeamFormEntry(
        val entry: PenaltyFormEntry,
        val result: Long?,
        val zeroBalsa: Boolean? = null,
        val comment: String? = null
    )

    data class WeightHeldTeamFormEntry(
        val entry: WeightHeldFormEntry,
        val weights: List<Double> = emptyList()
    )

    data class PerformanceTime(
        val minutes: Int,
        val seconds: Int
    ) {
        fun toSeconds(): Int = minutes * 60 + seconds
        fun toTimeString(): String = minutes.toString() + ":" + seconds.toString().padStart(2, '0')
        fun isAbove(n: Int): Boolean = this.toSeconds() > n
        fun isZero(): Boolean = this.toSeconds() == 0
        fun hasInvalidSeconds(): Boolean = seconds !in 0..59
    }
}
