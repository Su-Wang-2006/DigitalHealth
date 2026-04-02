package cn.andrew.digitalhealth.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

object FileUploadHelper {

    /**
     * 将 Uri 转换为 Retrofit 要求的 MultipartBody.Part
     * @param context 上下文
     * @param uri 文件的 Uri (拍照或相册返回的)
     * @param partName 后端接口定义的参数名 (比如 "file")
     */
    fun uriToMultipartPart(context: Context, uri: Uri, partName: String): MultipartBody.Part? {
        try {
            val contentResolver = context.contentResolver

            // 1. 获取文件的 MIME 类型 (比如 image/jpeg 或 application/pdf)
            val type = contentResolver.getType(uri) ?: "application/octet-stream"

            // 2. 获取文件名 (比如 IMG_123.jpg)
            var fileName = "temp_file"
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst()) {
                    fileName = cursor.getString(nameIndex)
                }
            }

            // 3. 读取文件内容并转换为 RequestBody
            // 注意：这里用 openInputStream 打开 Uri 对应的文件流
            val inputStream = contentResolver.openInputStream(uri) ?: return null
            val bytes = inputStream.readBytes() // 读取二进制字节
            inputStream.close()

            // 4. 打包成 MultipartBody.Part
            val requestFile = bytes.toRequestBody(type.toMediaTypeOrNull(), 0, bytes.size)
            return MultipartBody.Part.createFormData(partName, fileName, requestFile)

        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }
}