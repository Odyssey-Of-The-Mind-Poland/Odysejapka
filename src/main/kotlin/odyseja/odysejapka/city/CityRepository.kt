package odyseja.odysejapka.city

import org.springframework.data.repository.CrudRepository

interface CityRepository : CrudRepository<CityEntity?, Int?> {

  fun findAllByDeletedFalse(): List<CityEntity>
  fun findFirstByIdAndDeletedFalse(cityId: Int): CityEntity?
  fun findFirstByLevelAndDeletedFalse(level: KonkursLevel): CityEntity?
}
