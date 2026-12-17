package odyseja.odysejapka.form

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

@JsonIgnoreProperties(ignoreUnknown = true)
data class PenaltyFormEntry(
    val id: Long?,
    val name: String,
    val translation: String? = null,
    val penaltyType: PenaltyType = PenaltyType.RANGE,
    val penaltyRange: RangeData? = null,
    val penaltyDiscrete: DiscreteData? = null,
    val penaltySingle: SingleData? = null,
    val sortIndex: Int = 0
) {

    constructor(name: String, sortIndex: Int = 0) : this(null, name, sortIndex = sortIndex, penaltyRange = RangeData(0.0, 10.0))

    constructor(id: Long) : this(id, "Penalty", sortIndex = 0, penaltyRange = RangeData(0.0, 10.0))

    init {
        when (penaltyType) {
            PenaltyType.RANGE -> require(penaltyRange != null) { "Range data must be set for RANGE type" }
            PenaltyType.DISCRETE -> require(penaltyDiscrete != null) { "Discrete data must be set for DISCRETE type" }
            PenaltyType.SINGLE -> require(penaltySingle != null) { "Single data must be set for SINGLE type" }
            PenaltyType.ZERO_BALSA -> {
                require(penaltyRange == null && penaltyDiscrete == null && penaltySingle == null) {
                    "No penalty data should be set for ZERO_BALSA type"
                }
            }
        }
    }

    enum class EntryType {
        PENALTY
    }

    enum class PenaltyType {
        RANGE, DISCRETE, SINGLE, ZERO_BALSA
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

