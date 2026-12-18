package odyseja.odysejapka.form.definition

import org.springframework.data.repository.CrudRepository

interface ProblemFormRepository : CrudRepository<ProblemFormEntity, Long> {
    fun findByProblem(problem: Int): ProblemFormEntity?
}

