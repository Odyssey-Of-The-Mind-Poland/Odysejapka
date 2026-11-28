package odyseja.odysejapka.drive

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.model.File
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component

/**
 * Real Google Drive client. Active unless `google.enabled=false`.
 * The Drive service is created lazily, so the app starts without credentials.
 */
@Component
@ConditionalOnProperty(name = ["google.enabled"], havingValue = "true", matchIfMissing = true)
class GoogleDriveAdapter : DriveAdapter {

    private val service: Drive by lazy {
        Drive.Builder(
            GoogleNetHttpTransport.newTrustedTransport(),
            GsonFactory.getDefaultInstance(),
            CredentialsProvider().getCredentials()
        )
            .setApplicationName("gad")
            .build()
    }

    override fun listFiles(folderId: String): List<File> {
        return service.files().list()
            .setQ("parents in '$folderId'")
            .execute()
            .files
    }

    override fun copyFile(fileId: String, newName: String, destination: String): File {
        val file = File()
        file.name = newName
        file.parents = listOf(destination)
        repeat(3) { attempt ->
            try {
                return service.Files().copy(fileId, file).execute()
            } catch (e: Exception) {
                if (attempt == 2) throw e
                Thread.sleep(1000)
            }
        }
        throw IllegalStateException("Unreachable")
    }

    override fun createFolder(folderName: String, parentDir: String): String {
        val fileMetadata = File()
        fileMetadata.name = folderName
        fileMetadata.mimeType = "application/vnd.google-apps.folder"
        fileMetadata.parents = listOf(parentDir)
        return service.files().create(fileMetadata).execute().id
    }
}
