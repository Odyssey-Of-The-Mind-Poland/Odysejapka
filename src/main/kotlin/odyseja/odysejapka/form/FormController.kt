package odyseja.odysejapka.form

import odyseja.odysejapka.dashboard.PerformanceAccessService
import odyseja.odysejapka.dashboard.UserAccessService
import odyseja.odysejapka.form.definition.JudgeCount
import odyseja.odysejapka.form.definition.JudgeTeam
import odyseja.odysejapka.form.definition.JudgeTeamService
import odyseja.odysejapka.form.definition.ObjectiveBucketDto
import odyseja.odysejapka.form.definition.ObjectiveBuckets
import odyseja.odysejapka.form.definition.ProblemForm
import odyseja.odysejapka.form.definition.ProblemFormService
import odyseja.odysejapka.form.definition.SubjectiveRangeDto
import odyseja.odysejapka.form.definition.SubjectiveRanges
import odyseja.odysejapka.form.definition.toBucketsResponse
import odyseja.odysejapka.form.definition.toRangesResponse
import odyseja.odysejapka.form.pdf.TeamSheetPdfService
import odyseja.odysejapka.form.sheet.TeamSheetService
import odyseja.odysejapka.form.sheet.TeamSheetView
import odyseja.odysejapka.form.submission.SubmissionRequest
import odyseja.odysejapka.timetable.PerformanceService
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/v1/form")
class FormController(
    private val problemFormService: ProblemFormService,
    private val judgeTeamService: JudgeTeamService,
    private val teamSheetService: TeamSheetService,
    private val teamSheetPdfService: TeamSheetPdfService,
    private val performanceAccessService: PerformanceAccessService,
    private val userAccessService: UserAccessService,
    private val performanceService: PerformanceService
) {

    @PreAuthorize("hasAuthority('ROLE_ADMINISTRATOR')")
    @PutMapping("/{problem}")
    fun setFormData(@PathVariable problem: Int, @RequestBody form: ProblemForm) {
        problemFormService.setForm(problem, form)
    }

    @PreAuthorize("hasAuthority('ROLE_ADMINISTRATOR')")
    @GetMapping("/{problem}")
    fun getFormData(@PathVariable problem: Int): ProblemForm {
        return problemFormService.getForm(problem)
    }

    @GetMapping("/{problem}/judge-count")
    fun getJudgeCount(@PathVariable problem: Int, @RequestParam cityId: Int): JudgeCount {
        return judgeTeamService.getJudgeCountByProblemAndCity(problem, cityId)
    }

    @PreAuthorize("hasAuthority('ROLE_ADMINISTRATOR')")
    @PutMapping("/{problem}/judge-teams")
    fun setJudgeTeams(@PathVariable problem: Int, @RequestBody judgeTeams: List<JudgeTeam>) {
        judgeTeamService.setJudgeTeamsForProblem(problem, judgeTeams)
    }

    @PreAuthorize("hasAuthority('ROLE_ADMINISTRATOR')")
    @GetMapping("/{problem}/judge-teams")
    fun getJudgeTeams(@PathVariable problem: Int): List<JudgeTeam> {
        return judgeTeamService.getJudgeTeamsByProblem(problem)
    }

    @PutMapping("/{performanceId}/result")
    fun setTeamResults(
        @PathVariable performanceId: Int,
        @RequestBody request: SubmissionRequest,
        @AuthenticationPrincipal principal: Any?
    ) {
        performanceAccessService.checkAccessByPrincipal(performanceId, principal)
        teamSheetService.submit(performanceId, request)
    }

    @GetMapping("/{performanceId}/result")
    fun getTeamResults(
        @PathVariable performanceId: Int,
        @AuthenticationPrincipal principal: Any?
    ): TeamSheetView {
        performanceAccessService.checkAccessByPrincipal(performanceId, principal)
        return teamSheetService.get(performanceId)
    }

    @GetMapping("/subjective-ranges")
    fun getSubjectiveRanges(): List<SubjectiveRangeDto> {
        return SubjectiveRanges.entries.map { it.toRangesResponse() }
    }

    @GetMapping("/objective-buckets")
    fun getObjectiveBuckets(): List<ObjectiveBucketDto> {
        return ObjectiveBuckets.entries.map { it.toBucketsResponse() }
    }

    @PutMapping("/{performanceId}/approve")
    fun approveForm(
        @PathVariable performanceId: Int,
        @AuthenticationPrincipal principal: Any?
    ) {
        checkCanApprove(performanceId, principal)
        teamSheetService.approve(performanceId)
    }

    @PutMapping("/{performanceId}/ranatra")
    fun toggleRanatra(
        @PathVariable performanceId: Int,
        @AuthenticationPrincipal principal: Any?
    ): Map<String, Boolean> {
        checkCanApprove(performanceId, principal)
        val newValue = teamSheetService.toggleRanatra(performanceId)
        return mapOf("ranatra" to newValue)
    }

    @GetMapping("/{performanceId}/preview/pdf")
    fun getTeamFormPdf(
        @PathVariable performanceId: Int,
        @AuthenticationPrincipal principal: Any?
    ): ResponseEntity<ByteArray> = pdf(performanceId, principal, english = false, disposition = "inline")

    @GetMapping("/{performanceId}/preview/pdf/english")
    fun getTeamFormPdfEnglish(
        @PathVariable performanceId: Int,
        @AuthenticationPrincipal principal: Any?
    ): ResponseEntity<ByteArray> = pdf(performanceId, principal, english = true, disposition = "inline")

    @GetMapping("/{performanceId}/preview/pdf/download")
    fun downloadTeamFormPdf(
        @PathVariable performanceId: Int,
        @AuthenticationPrincipal principal: Any?
    ): ResponseEntity<ByteArray> = pdf(performanceId, principal, english = false, disposition = "attachment")

    private fun checkCanApprove(performanceId: Int, principal: Any?) {
        performanceAccessService.checkAccessByPrincipal(performanceId, principal)
        val problem = performanceService.getPerformanceEntity(performanceId).problemEntity.id
        if (!userAccessService.isAdmin() && !userAccessService.isKapitanForProblem(problem)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN)
        }
    }

    private fun pdf(performanceId: Int, principal: Any?, english: Boolean, disposition: String): ResponseEntity<ByteArray> {
        performanceAccessService.checkAccessByPrincipal(performanceId, principal)
        val view = teamSheetService.get(performanceId)
        if (!view.approved) throw ResponseStatusException(HttpStatus.CONFLICT, "Form not approved")
        val pdfBytes = teamSheetPdfService.generatePdf(view.sheet, english)
        val fileName = if (english) "team-form-$performanceId-en.pdf" else "team-form-$performanceId.pdf"
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "$disposition; filename=\"$fileName\"")
            .contentType(MediaType.APPLICATION_PDF)
            .body(pdfBytes)
    }
}
