package cn.andrew.digitalhealth.presentation.viewmodel

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.di.AppGraph
import cn.andrew.digitalhealth.data.model.ArchiveItem
import cn.andrew.digitalhealth.data.model.UploadTask
import cn.andrew.digitalhealth.presentation.view.common.ArchiveFile
import cn.andrew.digitalhealth.core.util.FileUploadHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID

private const val TAG = "UploadViewModel"

class UploadViewModel : ViewModel() {

    private val uploadArchiveUseCase = AppGraph.uploadArchiveUseCase
    private val fetchArchivesUseCase = AppGraph.fetchArchivesUseCase
    private val fetchReportDetailUseCase = AppGraph.fetchReportDetailUseCase

    var errorMessage by mutableStateOf<String?>(null)
    var isLoading by mutableStateOf(false)

    var archiveList by mutableStateOf<List<ArchiveItem>>(emptyList())
        private set

    var selectedArchiveItem by mutableStateOf<ArchiveItem?>(null)
    var aiResult by mutableStateOf<String?>(null)
    var isAnalyzing by mutableStateOf(false)

    var structuredDataFormatted by mutableStateOf<String?>(null)
        private set

    private val _uploadTasks = MutableStateFlow<List<UploadTask>>(emptyList())
    val uploadTasks: StateFlow<List<UploadTask>> = _uploadTasks

    fun uploadArchives(
        context: Context,
        memberId: Long,
        memberName: String,
        reportType: String,
        reportDate: String,
        files: List<ArchiveFile>,
        onFinishRoute: () -> Unit
    ) {
        if (files.isEmpty()) {
            errorMessage = "璇峰厛娣诲姞妗ｆ鍥剧墖"
            return
        }

        val taskId = UUID.randomUUID().toString()
        val newTask = UploadTask(id = taskId, memberName = memberName)
        _uploadTasks.value = _uploadTasks.value + newTask

        onFinishRoute()

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val memberIdPart = memberId.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                val reportTypePart = reportType.toRequestBody("text/plain".toMediaTypeOrNull())
                val reportDatePart = reportDate.toRequestBody("text/plain".toMediaTypeOrNull())
                val fileParts = files.mapNotNull { archiveFile ->
                    FileUploadHelper.uriToMultipartPart(context, archiveFile.uri, "files")
                }

                if (fileParts.isEmpty()) throw Exception("鍥剧墖澶勭悊澶辫触")

                val response = uploadArchiveUseCase(
                    memberId = memberIdPart,
                    reportType = reportTypePart,
                    reportDate = reportDatePart,
                    files = fileParts
                )

                if (response.code == 200) {
                    Log.d(TAG, "鍚庡彴涓婁紶鎴愬姛: taskId=$taskId")
                    _uploadTasks.value = _uploadTasks.value.filter { it.id != taskId }
                    fetchArchives(memberId)
                } else {
                    throw Exception(response.msg)
                }
            } catch (e: Exception) {
                Log.e(TAG, "鍚庡彴涓婁紶澶辫触", e)
                _uploadTasks.value = _uploadTasks.value.map {
                    if (it.id == taskId) it.copy(isUploading = false, isError = true, errorMsg = e.message)
                    else it
                }
            }
        }
    }

    fun removeTask(taskId: String) {
        _uploadTasks.value = _uploadTasks.value.filter { it.id != taskId }
    }

    fun fetchArchives(memberId: Long) {
        viewModelScope.launch {
            try {
                isLoading = true
                errorMessage = null

                archiveList = fetchArchivesUseCase(memberId)

                Log.d("UploadVM", "==== 妗ｆ鏁版嵁宸插姞杞?====")
                Log.d("UploadVM", "鏁伴噺: ${archiveList.size}")

                if (archiveList.isNotEmpty()) {
                    Log.d(TAG, "鑾峰彇妗ｆ鍒楄〃鎴愬姛锛屾暟閲? ${archiveList.size}")
                } else {
                    errorMessage = "鑾峰彇妗ｆ鍒楄〃澶辫触"
                    archiveList = emptyList()
                }
            } catch (e: Exception) {
                Log.e(TAG, "鑾峰彇鍒楄〃寮傚父", e)
                archiveList = emptyList()
            } finally {
                isLoading = false
            }
        }
    }

    fun fetchReportDetail(reportId: Long) {
        viewModelScope.launch {
            isAnalyzing = true
            errorMessage = null
            try {
                Log.d(TAG, "鑾峰彇鎶ュ憡璇︽儏: reportId=$reportId")
                val item = fetchReportDetailUseCase(reportId)

                if (item != null) {
                    selectedArchiveItem = item
                    aiResult = item.aiSummary
                    structuredDataFormatted = formatStructuredData(item.structuredData)
                    Log.d(TAG, "鑾峰彇璇︽儏鎴愬姛: aiSummary=${item.aiSummary?.take(50)}...")
                } else {
                    errorMessage = "鑾峰彇璇︽儏澶辫触"
                }
            } catch (e: Exception) {
                Log.e(TAG, "鑾峰彇璇︽儏寮傚父", e)
                errorMessage = "鑾峰彇璇︽儏澶辫触: ${e.message}"
            } finally {
                isAnalyzing = false
            }
        }
    }

    private fun formatStructuredData(jsonString: String?): String {
        if (jsonString.isNullOrEmpty()) return "鏆傛棤缁撴瀯鍖栨暟鎹?"
        return try {
            JSONObject(jsonString).toString(2)
        } catch (_: Exception) {
            jsonString
        }
    }

    fun clearError() {
        errorMessage = null
    }
}
