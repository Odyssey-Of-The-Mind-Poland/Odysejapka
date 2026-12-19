package odyseja.odysejapka.form.definition

enum class ObjectiveBuckets(
    val displayName: String,
    val buckets: List<Int>
) {
    ZERO_THREE(
        "0, 3",
        listOf(0, 3)
    ),
    ZERO_FOUR(
        "0, 4",
        listOf(0, 4)
    ),
    ZERO_FIVE(
        "0, 5",
        listOf(0, 5)
    ),
    ZERO_FIVE_TEN(
        "0, 5, 10",
        listOf(0, 5, 10)
    ),
    ZERO_TEN(
        "0, 10",
        listOf(0, 10)
    ),
    ZERO_TEN_TWENTY(
        "0, 10, 20",
        listOf(0, 10, 20)
    ),
    ZERO_FIVE_TEN_FIFTEEN(
        "0, 5, 10, 15",
        listOf(0, 5, 10, 15)
    ),
}

fun ObjectiveBuckets.toBucketsResponse(): ObjectiveBucketDto {
    return ObjectiveBucketDto(
        name = this.name,
        displayName = this.displayName,
        bucketsDisplay = buckets.joinToString(", "),
        buckets = buckets
    )
}

data class ObjectiveBucketDto(
    val name: String,
    val displayName: String,
    val bucketsDisplay: String,
    val buckets: List<Int>
)

