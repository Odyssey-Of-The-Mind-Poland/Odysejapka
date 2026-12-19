package odyseja.odysejapka.competitor

import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/competitor-group")
class CompetitorGroupController(private val service: CompetitorGroupService) {

    @PreAuthorize("hasAuthority('ROLE_ADMINISTRATOR')")
    @GetMapping("/city/{cityId}")
    fun getGroups(@PathVariable cityId: Int): List<CompetitorGroup> = service.getGroups(cityId)

    @PreAuthorize("hasAuthority('ROLE_ADMINISTRATOR')")
    @PutMapping("/city/{cityId}/judge-counts")
    fun setJudgeCounts(@PathVariable cityId: Int, @RequestBody request: SetJudgeCountsRequest) {
        service.setJudgeCounts(cityId, request.groups)
    }
}
