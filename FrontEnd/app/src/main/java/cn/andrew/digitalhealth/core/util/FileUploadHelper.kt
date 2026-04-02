package cn.andrew.digitalhealth.core.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

object FileUploadHelper {

    /**
     * 灏?Uri 杞崲涓?Retrofit 瑕佹眰鐨?MultipartBody.Part
     * @param context 涓婁笅鏂?
     * @param uri 鏂囦欢鐨?Uri (鎷嶇収鎴栫浉鍐岃繑鍥炵殑)
     * @param partName 鍚庣鎺ュ彛瀹氫箟鐨勫弬鏁板悕 (姣斿 "file")
     */
    fun uriToMultipartPart(context: Context, uri: Uri, partName: String): MultipartBody.Part? {
        try {
            val contentResolver = context.contentResolver

            // 1. 鑾峰彇鏂囦欢鐨?MIME 绫诲瀷 (姣斿 image/jpeg 鎴?application/pdf)
            val type = contentResolver.getType(uri) ?: "application/octet-stream"

            // 2. 鑾峰彇鏂囦欢鍚?(姣斿 IMG_123.jpg)
            var fileName = "temp_file"
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst()) {
                    fileName = cursor.getString(nameIndex)
                }
            }

            // 3. 璇诲彇鏂囦欢鍐呭骞惰浆鎹负 RequestBody
            // 娉ㄦ剰锛氳繖閲岀敤 openInputStream 鎵撳紑 Uri 瀵瑰簲鐨勬枃浠舵祦
            val inputStream = contentResolver.openInputStream(uri) ?: return null
            val bytes = inputStream.readBytes() // 璇诲彇浜岃繘鍒跺瓧鑺?
            inputStream.close()

            // 4. 鎵撳寘鎴?MultipartBody.Part
            val requestFile = bytes.toRequestBody(type.toMediaTypeOrNull(), 0, bytes.size)
            return MultipartBody.Part.createFormData(partName, fileName, requestFile)

        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }
}

