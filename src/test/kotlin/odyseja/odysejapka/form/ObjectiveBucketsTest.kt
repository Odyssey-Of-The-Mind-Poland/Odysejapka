package odyseja.odysejapka.form

import odyseja.odysejapka.form.definition.ObjectiveBuckets
import odyseja.odysejapka.form.definition.toBucketsResponse
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class ObjectiveBucketsTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource(
        delimiter = '|',
        textBlock = """
        ZERO_THREE            | 0, 3
        ZERO_FOUR             | 0, 4
        ZERO_FIVE             | 0, 5
        ZERO_FIVE_TEN         | 0, 5, 10
        ZERO_TEN              | 0, 10
        ZERO_TEN_TWENTY       | 0, 10, 20
        ZERO_FIVE_TEN_FIFTEEN | 0, 5, 10, 15"""
    )
    fun `bucket exposes its allowed scores`(bucket: ObjectiveBuckets, scores: String) {
        val dto = bucket.toBucketsResponse()

        assertThat(dto.name).isEqualTo(bucket.name)
        assertThat(dto.displayName).isEqualTo(scores)
        assertThat(dto.bucketsDisplay).isEqualTo(scores)
        assertThat(dto.buckets).isEqualTo(scores.split(", ").map { it.toInt() })
    }
}
