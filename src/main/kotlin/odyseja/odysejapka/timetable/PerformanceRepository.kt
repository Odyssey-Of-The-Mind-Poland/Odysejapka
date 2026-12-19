package odyseja.odysejapka.timetable

import odyseja.odysejapka.city.CityEntity
import org.springframework.data.repository.CrudRepository
import org.springframework.transaction.annotation.Transactional


interface PerformanceRepository : CrudRepository<PerformanceEntity?, Int?> {
    @Transactional
    fun deleteByCityEntity(cityEntity: CityEntity)
    fun findFirstById(id: Int): PerformanceEntity?
    fun findAllByCityEntityId(cityId: Int): List<PerformanceEntity>
    fun findAllByCityEntityIdAndCityEntityDeletedFalse(cityId: Int): List<PerformanceEntity>
    fun findFirstByIdAndCityEntityDeletedFalse(id: Int): PerformanceEntity?
    fun findAllByIdInAndCityEntityDeletedFalse(ids: Collection<Int>): List<PerformanceEntity>
    fun findAllByCityEntityDeletedFalse(): List<PerformanceEntity>
}