package cn.andrew.digitalhealth.core.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import cn.andrew.digitalhealth.domain.request.FilePayload
import java.io.File

object FileUploadHelper {

    fun uriToFilePayload(context: Context, uri: Uri, partName: String): FilePayload? {
        return try {
            val contentResolver = context.contentResolver
            val type = contentResolver.getType(uri) ?: "application/octet-stream"

            var fileName = "temp_file"
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIndex >= 0) {
                    fileName = cursor.getString(nameIndex)
                }
            }

            val inputStream = contentResolver.openInputStream(uri) ?: return null
            val bytes = inputStream.readBytes()
            inputStream.close()

            FilePayload(
                partName = partName,
                fileName = fileName,
                mimeType = type,
                bytes = bytes
            )
        } catch (_: Exception) {
            null
        }
    }

    fun fileToPayload(file: File, partName: String, mimeType: String): FilePayload? {
        return try {
            FilePayload(
                partName = partName,
                fileName = file.name,
                mimeType = mimeType,
                bytes = file.readBytes()
            )
        } catch (_: Exception) {
            null
        }
    }
}
