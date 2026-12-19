package odyseja.odysejapka.form

import odyseja.odysejapka.form.definition.FoRanges
import odyseja.odysejapka.form.definition.SubjectiveRanges
import odyseja.odysejapka.form.definition.toRangesResponse
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class SubjectiveRangesTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource(
        delimiter = '|',
        textBlock = """
        ONE_TO_FIVE         | 1-5  | 2 | 5  | 2, 3, 4, 5
        ONE_TO_SEVEN        | 1-7  | 2 | 7  | 2, 3, 5, 6
        ONE_TO_EIGHT        | 1-8  | 2 | 8  | 2, 3, 5, 7
        ONE_TO_TEN          | 1-10 | 3 | 10 | 3, 5, 7, 9
        ONE_TO_FIFTEEN      | 1-15 | 4 | 15 | 4, 7, 10, 13
        ONE_TO_TWENTY       | 1-20 | 5 | 20 | 6, 10, 14, 18
        ONE_TO_TWENTY_THREE | 1-23 | 8 | 23 | 9, 13, 17, 21
        ONE_TO_TWENTY_FIVE  | 1-25 | 6 | 25 | 8, 13, 18, 23"""
    )
    fun `range exposes FO range and FR values`(range: SubjectiveRanges, display: String, foMin: Int, foMax: Int, fr: String) {
        val dto = range.toRangesResponse()

        assertThat(dto.name).isEqualTo(range.name)
        assertThat(dto.displayName).isEqualTo(display)
        assertThat(dto.foRanges).isEqualTo(FoRanges(foMin, foMax))
        assertThat(dto.foDisplay).isEqualTo("$foMin-$foMax")
        assertThat(dto.frValues.values).isEqualTo(fr.split(", ").map { it.toInt() })
        assertThat(dto.frDisplay).isEqualTo(fr)
    }
}
