package odyseja.odysejapka.form

import jakarta.transaction.Transactional
import odyseja.odysejapka.change.ChangeService
import odyseja.odysejapka.problem.ProblemService
import odyseja.odysejapka.problem.ProblemType
import org.springframework.stereotype.Service

@Service
class ProblemFormService(
    private val problemFormRepository: ProblemFormRepository,
    private val changeService: ChangeService,
    private val problemService: ProblemService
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

    @Transactional
    fun saveProblemForm(formProblem: ProblemFormEntity) {
        problemFormRepository.save(formProblem)
        changeService.updateVersion()
    }

    /**
     * Zwraca kopię formularza ([form]) z polem na punkty karne za przekroczenie czasu, jeśli takiego pola brakuje.
     * Nie zapisuje go jednak w bazie danych!
     *
     * Tylko dla problemów humanistycznych (3 i 5).
     */
    fun ensureOvertimePenaltyEntryExists(form: FormData, problem: Int): FormData {
        val overtimeEntry = form.penaltyEntries.filter {
            it.penaltyType == PenaltyFormEntry.PenaltyType.OVERTIME
        }
        val problemType = problemService.getProblemType(problem)
        if (problemType !== ProblemType.ARTISTIC || overtimeEntry.isNotEmpty()) return form

        val newPenaltyEntries = form.penaltyEntries + PenaltyFormEntry(
            id = null,
            name = "Przekroczenie regulaminowego czasu",
            type = PenaltyFormEntry.EntryType.PENALTY,
            translation = "Over time limit",
            penaltyType = PenaltyFormEntry.PenaltyType.OVERTIME,
            penaltyOvertime = PenaltyFormEntry.OvertimeData()
        )
        val newForm = form.copy(
            penaltyEntries = newPenaltyEntries
        )

        return newForm
    }
}