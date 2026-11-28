import odyseja.odysejapka.drive.DriveAdapter
import odyseja.odysejapka.drive.SheetAdapter
import odyseja.odysejapka.sak.SakRunner
import odyseja.odysejapka.timetable.TimeTableService

internal class SakConfiguration(
    private val driveAdapter: DriveAdapter,
    private val sheetsAdapter: SheetAdapter,
    private val templatesFolderId: String,
    private val zspId: String
) {

    fun sakRunner(): SakRunner {
        return SakRunner(driveAdapter, sheetsAdapter, zspId, templatesFolderId)
    }
}