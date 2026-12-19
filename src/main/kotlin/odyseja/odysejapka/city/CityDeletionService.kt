package odyseja.odysejapka.city

import odyseja.odysejapka.change.ChangeService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * Soft delete: a city is only marked as deleted. Its timetable, stages, info, sponsors, spontan and results stay in
 * the database; they are hidden because every lookup goes through the city (or filters on `city.deleted`).
 */
@Service
class CityDeletionService(
    private val cityService: CityService,
    private val cityRepository: CityRepository,
    private val changeService: ChangeService
) {
    @Transactional
    fun deleteCity(cityId: Int) {
        val city = cityService.getCity(cityId)
        city.deleted = true
        cityRepository.save(city)
        changeService.updateVersion()
    }

    @Transactional
    fun clearCities() {
        cityService.getCities().forEach { cityRepository.save(it!!.also { c -> c.deleted = true }) }
        changeService.updateVersion()
    }
}
