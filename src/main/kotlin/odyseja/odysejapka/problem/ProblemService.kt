package odyseja.odysejapka.problem

import jakarta.transaction.Transactional
import odyseja.odysejapka.change.ChangeService
import org.springframework.stereotype.Service
import kotlin.jvm.optionals.getOrElse

@Service
class ProblemService(
    private val problemRepository: ProblemRepository,
    private val changeService: ChangeService
) {

    fun getProblemsWithNewLines(): List<ProblemEntity?> {
        // Lappka need \n to split problem names
        return problemRepository.findAll().sortedBy { it.id }.map { problem ->
            problem?.let { ProblemEntity(it.id, it.name.replace("\\n", "\n"), it.icon, it.color) }
        }
    }

    fun getProblems(): List<ProblemEntity?> {
        return problemRepository.findAll().sortedBy { it.id }.map { problem ->
            problem?.let { ProblemEntity(it.id, it.name
                .replace("\\n", "")
                .replace("\n", ""), it.icon, it.color) }
        }
    }

    @Transactional
    fun saveProblem(problem: ProblemEntity): ProblemEntity {
        return problemRepository.save(problem).also {
            changeService.updateVersion()
        }
    }

    @Transactional
    fun getProblem(problemId: Int): ProblemEntity {
        return problemRepository.findFirstById(problemId)
            ?: saveProblem(ProblemEntity(problemId, "Problem $problemId"))
    }

    @Transactional
    fun updateProblems(problemEntities: List<ProblemEntity>) {
        for (problem in problemEntities) {
            val toEdit: ProblemEntity = problemRepository.findById(problem.id)
                .getOrElse { ProblemEntity(problem.id, problem.name) }
            toEdit.apply{
                name = problem.name
                icon = problem.icon
                color = problem.color
                validate()
            }
            problemRepository.save(toEdit)
        }
        changeService.updateVersion()
    }

    @Transactional
    fun deleteProblem(problemId: Int) {
        problemRepository.deleteById(problemId)
        changeService.updateVersion()
    }

    fun getProblemType(problemId: Int): ProblemType {
        if (problemId in arrayOf(1, 2, 4)) return ProblemType.TECHNICAL
        if (problemId == 0) return ProblemType.PRIMARY
        return ProblemType.ARTISTIC
    }
}