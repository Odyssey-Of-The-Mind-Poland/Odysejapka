package odyseja.odysejapka.form.definition

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes

/**
 * Ogólny arkusz problemowy z kategoriami punktacji i liczbą sędziów w każdym regionie,
 * ale jeszcze nieprzydzielony do konkretnej drużyny.
 */

@Entity
@Table(name = "problem_form")
class ProblemFormEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0

    @Column(unique = true, nullable = false)
    var problem: Int = 0

    @Column(name = "form_data", columnDefinition = "jsonb", nullable = true)
    @JdbcTypeCode(SqlTypes.JSON)
    @Convert(converter = ProblemFormConverter::class)
    var form: ProblemForm? = null

    /** Next id handed to a new entry. Never decreases, so ids of removed entries are not reused. */
    @Column(name = "next_entry_id")
    var nextEntryId: Long? = null
}

@Converter(autoApply = false)
class ProblemFormConverter : AttributeConverter<ProblemForm, String> {
    private val objectMapper = jacksonObjectMapper()

    override fun convertToDatabaseColumn(attribute: ProblemForm?): String? =
        attribute?.let { objectMapper.writeValueAsString(it) }

    override fun convertToEntityAttribute(dbData: String?): ProblemForm? =
        dbData?.takeIf { it.isNotBlank() }?.let { objectMapper.readValue(it) }
}
