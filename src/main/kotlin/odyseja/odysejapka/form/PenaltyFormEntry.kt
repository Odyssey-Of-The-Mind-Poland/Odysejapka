package odyseja.odysejapka.form

data class PenaltyFormEntry(
    val id: Long?,
    val name: String,
    val type: EntryType,
    val translation: String? = null,
    val penaltyType: PenaltyType? = null,
    val penaltyRange: RangeData? = null,
    val penaltyDiscrete: DiscreteData? = null,
    val penaltySingle: SingleData? = null,
    val penaltyOvertime: OvertimeData? = null,
    val entries: List<PenaltyFormEntry> = emptyList(),
    val sortIndex: Int = 0
) {
    init {
        when (type) {
            EntryType.PENALTY -> {
                val typesSet = listOfNotNull(penaltyRange, penaltyDiscrete, penaltySingle, penaltyOvertime).size
                require(typesSet <= 1) { "Only one penalty type can be set at a time" }
                if (penaltyType != null) {
                    when (penaltyType) {
                        PenaltyType.RANGE -> require(penaltyRange != null) { "Range data must be set for RANGE type" }
                        PenaltyType.DISCRETE -> require(penaltyDiscrete != null) { "Discrete data must be set for DISCRETE type" }
                        PenaltyType.SINGLE -> require(penaltySingle != null) { "Single data must be set for SINGLE type" }
                        PenaltyType.ZERO_BALSA -> {
                            require(penaltyRange == null && penaltyDiscrete == null && penaltySingle == null && penaltyOvertime == null) {
                                "No penalty data should be set for ZERO_BALSA type"
                            }
                        }
                        PenaltyType.OVERTIME -> require(penaltyOvertime != null) { "Overtime data must be set for OVERTIME type" }
                    }
                }
            }
            else -> {
                throw IllegalArgumentException("PenaltyFormEntry only supports PENALTY type, got: $type")
            }
        }
    }

    enum class EntryType {
        PENALTY
    }

    enum class PenaltyType {
        RANGE, DISCRETE, SINGLE, ZERO_BALSA, OVERTIME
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

    /**
     * Karne za przekroczenie czasu. Drużyna traci określoną liczbę punktów za każdą rozpoczętą liczbę sekund.
     *
     * Na przykład dla [points] = 1 i [seconds] = 2, przekroczenie występu o 27 sekund skutkuje 14 punktami karnymi.
     */
    data class OvertimeData(
        val points: Int = 1,
        val seconds: Double = 2.0,
    ) {
        init {
            require(seconds > 0) { "Nie można dzielić przez 0" }
        }
    }
}

