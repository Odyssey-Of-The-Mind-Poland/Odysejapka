package odyseja.odysejapka.gad

import odyseja.odysejapka.Progress
import odyseja.odysejapka.async.BackgroundJobService
import odyseja.odysejapka.drive.DriveAdapter
import odyseja.odysejapka.drive.SheetAdapter
import odyseja.odysejapka.util.GoogleIdExtractor
import org.springframework.stereotype.Service

@Service
class GadService(
    private val gadCommandService: GadCommandService,
    private val backgroundJobService: BackgroundJobService,
    private val driveAdapter: DriveAdapter,
    private val sheetAdapter: SheetAdapter
) {

    private val jobType = "gad"

    fun runGad(generateGadCommand: GenerateGadCommand, cityId: Int?) {
        val command = generateGadCommand.copy(
            templatesFolderId = GoogleIdExtractor.extractGoogleId(generateGadCommand.templatesFolderId),
            destinationFolderId = GoogleIdExtractor.extractGoogleId(generateGadCommand.destinationFolderId),
            zspId = GoogleIdExtractor.extractGoogleId(generateGadCommand.zspId)
        )
        gadCommandService.saveCommand(command, cityId)
        backgroundJobService.start(
            jobType,
            GadConfiguration(
                driveAdapter,
                sheetAdapter,
                command.templatesFolderId,
                command.destinationFolderId,
                command.zspId,
                command.problemPunctuationCells
            ).gadRunner()
        )
    }

    fun stop() {
        backgroundJobService.stop(jobType)
    }

    fun getProgress(): Progress {
        return backgroundJobService.getProgress(jobType)
    }
}