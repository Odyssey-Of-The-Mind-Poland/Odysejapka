package odyseja.odysejapka.form.definition

/**
 * Możliwe minimalne i maksymalne wartości punktowe w kategoriach subiektywnych.
 * @param[problemRange] Wartości zdefiniowane w problemie. Oficjalne minimum i maksimum, które zna drużyna.
 * @param[foRanges] Wartości możliwe na Finale Ogólnopolskim. Sufit jak w problemie, podłoga ciut zawyżona.
 * @param[frValues] Wartości możliwe na Finałach Regionalnych. Zamiast całej gamy punktów sędziowie mogą przyznać tylko jedną z kilku opcji.
 */
enum class SubjectiveRanges(
    val problemRange: ProblemRange,
    val foRanges: FoRanges,
    val frValues: FrValues
) {
    ONE_TO_FIVE(
        ProblemRange(1, 5),
        FoRanges(2, 5),
        FrValues(listOf(2, 3, 4, 5))
    ),
    ONE_TO_SEVEN(
        ProblemRange(1, 7),
        FoRanges(2, 7),
        FrValues(listOf(2, 3, 5, 6))
    ),
    ONE_TO_EIGHT(
        ProblemRange(1, 8),
        FoRanges(2, 8),
        FrValues(listOf(2, 3, 5, 7))
    ),
    ONE_TO_TEN(
        ProblemRange(1, 10),
        FoRanges(3, 10),
        FrValues(listOf(3, 5, 7, 9))
    ),
    ONE_TO_FIFTEEN(
        ProblemRange(1, 15),
        FoRanges(4, 15),
        FrValues(listOf(4, 7, 10, 13))
    ),
    ONE_TO_TWENTY(
        ProblemRange(1, 20),
        FoRanges(5, 20),
        FrValues(listOf(6, 10, 14, 18))
    ),
    ONE_TO_TWENTY_THREE(
        ProblemRange(1, 23),
        FoRanges(8, 23),
        FrValues(listOf(9, 13, 17, 21))
    ),
    ONE_TO_TWENTY_FIVE(
        ProblemRange(1, 25),
        FoRanges(6, 25),
        FrValues(listOf(8, 13, 18, 23))
    )
}

data class ProblemRange(
    val min: Int,
    val max: Int
)

data class FoRanges(
    val min: Int,
    val max: Int
)

data class FrValues(
    val values: List<Int>
)

fun SubjectiveRanges.toRangesResponse(): SubjectiveRangeDto {
    return SubjectiveRangeDto(
        name = this.name,
        displayName = "${problemRange.min}-${problemRange.max}",
        foDisplay = "${foRanges.min}-${foRanges.max}",
        frDisplay = frValues.values.joinToString(", "),
        foRanges = foRanges,
        frValues = frValues
    )
}

data class SubjectiveRangeDto(
    val name: String,
    val displayName: String,
    val foDisplay: String,
    val frDisplay: String,
    val foRanges: FoRanges,
    val frValues: FrValues
)