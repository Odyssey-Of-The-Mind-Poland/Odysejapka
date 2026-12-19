package odyseja.odysejapka.spontan

import jakarta.persistence.*
import odyseja.odysejapka.competitor.CompetitorGroupEntity
import org.hibernate.annotations.OnDelete
import org.hibernate.annotations.OnDeleteAction

@Entity
@Table(name = "spontan_group_assignment")
class SpontanGroupAssignmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "competitor_group_id", nullable = false, unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    var competitorGroup: CompetitorGroupEntity? = null

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "spontan_definition_id")
    var spontanDefinition: SpontanDefinitionEntity? = null

    @Column(name = "judge_count", nullable = false)
    var judgeCount: Int = 3

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "spontan_user_id")
    var spontanUser: SpontanUserEntity? = null

    fun toGroupId() = competitorGroup!!.toGroupId()

    fun toSpontanGroupAssignment(spontanUserName: String? = null) = SpontanGroupAssignment(
        id = id,
        cityId = competitorGroup?.city?.id ?: 0,
        groupId = toGroupId(),
        spontanDefinitionId = spontanDefinition?.id,
        spontanDefinitionName = spontanDefinition?.name,
        spontanType = spontanDefinition?.type,
        judgeCount = judgeCount,
        spontanUserId = spontanUser?.id,
        spontanUserName = spontanUserName
    )
}
