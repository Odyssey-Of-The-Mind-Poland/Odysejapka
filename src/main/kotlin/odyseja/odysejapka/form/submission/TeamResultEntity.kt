package odyseja.odysejapka.form.submission

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import jakarta.persistence.*
import odyseja.odysejapka.form.sheet.PerformanceTime
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes

@Entity
@Table(name = "team_results")
class TeamResultEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    @Column(name = "performance_id", unique = true, nullable = false)
    var performanceId: Int = 0

    @Column(name = "results", columnDefinition = "jsonb", nullable = true)
    @JdbcTypeCode(SqlTypes.JSON)
    @Convert(converter = SubmissionConverter::class)
    var submission: Submission? = null

    @Column(nullable = false)
    var approved: Boolean = false

    @Column(name = "performance_at")
    var performanceAt: String? = null

    @Embedded
    @AttributeOverrides(
        AttributeOverride(name = "minutes", column = Column(name = "performance_minutes")),
        AttributeOverride(name = "seconds", column = Column(name = "performance_seconds")),
    )
    var performanceTime: PerformanceTime? = null

    @Column(nullable = false)
    var ranatra: Boolean = false
}

@Converter(autoApply = false)
class SubmissionConverter : AttributeConverter<Submission, String> {
    private val objectMapper = jacksonObjectMapper()

    override fun convertToDatabaseColumn(attribute: Submission?): String? =
        attribute?.let { objectMapper.writeValueAsString(it) }

    override fun convertToEntityAttribute(dbData: String?): Submission? =
        dbData?.takeIf { it.isNotBlank() }?.let { objectMapper.readValue(it) }
}
