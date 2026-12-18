package odyseja.odysejapka.form.definition

import jakarta.transaction.Transactional
import odyseja.odysejapka.change.ChangeService
import odyseja.odysejapka.problem.ProblemType
import org.springframework.stereotype.Service

@Service
class ProblemFormService(
    private val problemFormRepository: ProblemFormRepository,
    private val changeService: ChangeService,
) {
    @Transactional
    fun findByProblem(problem: Int): ProblemFormEntity {
        val problemForm = problemFormRepository.findByProblem(problem)
            ?: ProblemFormEntity().also {
                it.problem = problem
                problemFormRepository.save(it)
            }

        return problemForm
    }

    /** Artistic problems always have an overtime penalty (the default one until set), other problems never. */
    fun getForm(problem: Int): ProblemForm {
        val form = findByProblem(problem).form ?: ProblemForm.EMPTY
        val overtime = if (ProblemType.of(problem) == ProblemType.ARTISTIC) form.overtime ?: OvertimeRule() else null
        return form.copy(overtime = overtime)
    }

    @Transactional
    fun setForm(problem: Int, form: ProblemForm) {
        val entity = findByProblem(problem)
        val ids = EntryIds(entity.nextEntryId ?: firstFreeId(entity.form, form))
        entity.form = ids.assign(form)
        entity.nextEntryId = ids.next
        problemFormRepository.save(entity)
        changeService.updateVersion()
    }

    // Forms saved before the id counter existed: continue after the highest id in use.
    private fun firstFreeId(vararg forms: ProblemForm?): Long =
        (forms.filterNotNull().flatMap { it.allIds() }.maxOrNull() ?: 0L) + 1
}

/** Gives every entry without an id the next free one; existing ids are kept. */
private class EntryIds(var next: Long) {

    fun assign(form: ProblemForm): ProblemForm = form.copy(
        dtEntries = form.dtEntries.map(::assign),
        styleEntries = form.styleEntries.map { it.copy(id = it.id ?: take()) },
        penaltyEntries = form.penaltyEntries.map(::assign),
    )

    private fun assign(entry: DtEntry): DtEntry = when (entry) {
        is DtEntry.Scoring -> entry.copy(id = entry.id ?: take())
        is DtEntry.Section -> entry.copy(id = entry.id ?: take(), entries = entry.entries.map(::assign))
        is DtEntry.Group -> entry.copy(id = entry.id ?: take(), entries = entry.entries.map(::assign))
    }

    private fun assign(entry: PenaltyEntry): PenaltyEntry = when (entry) {
        is PenaltyEntry.Range -> entry.copy(id = entry.id ?: take())
        is PenaltyEntry.Discrete -> entry.copy(id = entry.id ?: take())
        is PenaltyEntry.Single -> entry.copy(id = entry.id ?: take())
        is PenaltyEntry.ZeroBalsa -> entry.copy(id = entry.id ?: take())
    }

    private fun take() = next++
}
