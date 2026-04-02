package cn.andrew.digitalhealth.presentation.viewmodel

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.core.util.FileUploadHelper
import cn.andrew.digitalhealth.data.mapper.toDataModel
import cn.andrew.digitalhealth.data.model.ArchiveItem
import cn.andrew.digitalhealth.data.model.UploadTask
import cn.andrew.digitalhealth.domain.usecase.archive.FetchArchivesUseCase
import cn.andrew.digitalhealth.domain.usecase.archive.FetchReportDetailUseCase
import cn.andrew.digitalhealth.domain.usecase.archive.UploadArchiveUseCase
import cn.andrew.digitalhealth.presentation.view.common.ArchiveFile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject

private const val TAG = "UploadViewModel"

@HiltViewModel
class UploadViewModel @Inject constructor(
    private val uploadArchiveUseCase: UploadArchiveUseCase,
    private val fetchArchivesUseCase: FetchArchivesUseCase,
    private val fetchReportDetailUseCase: FetchReportDetailUseCase
) : ViewModel() {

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
            errorMessage = "请先添加档案图片"
            return
        }

        val taskId = UUID.randomUUID().toString()
        _uploadTasks.value = _uploadTasks.value + UploadTask(id = taskId, memberName = memberName)
        onFinishRoute()

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val memberIdPart = memberId.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                val reportTypePart = reportType.toRequestBody("text/plain".toMediaTypeOrNull())
                val reportDatePart = reportDate.toRequestBody("text/plain".toMediaTypeOrNull())
                val fileParts = files.mapNotNull { archiveFile ->
                    FileUploadHelper.uriToMultipartPart(context, archiveFile.uri, "files")
                }
                if (fileParts.isEmpty()) throw IllegalStateException("图片处理失败")

                val response = uploadArchiveUseCase(
                    memberId = memberIdPart,
                    reportType = reportTypePart,
                    reportDate = reportDatePart,
                    files = fileParts
                )

                if (response.code == 200) {
                    _uploadTasks.value = _uploadTasks.value.filter { it.id != taskId }
                    fetchArchives(memberId)
                } else {
                    throw IllegalStateException(response.msg)
                }
            } catch (e: Exception) {
                Log.e(TAG, "uploadArchives failed", e)
                _uploadTasks.value = _uploadTasks.value.map {
                    if (it.id == taskId) it.copy(isUploading = false, isError = true, errorMsg = e.message) else it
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
                archiveList = fetchArchivesUseCase(memberId).map { it.toDataModel() }
                if (archiveList.isEmpty()) {
                    errorMessage = "获取档案列表失败"
                }
            } catch (e: Exception) {
                Log.e(TAG, "fetchArchives failed", e)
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
                val item = fetchReportDetailUseCase(reportId)
                if (item != null) {
                    selectedArchiveItem = item.toDataModel()
                    aiResult = item.aiSummary
                    structuredDataFormatted = formatStructuredData(item.structuredData)
                } else {
                    errorMessage = "获取详情失败"
                }
            } catch (e: Exception) {
                Log.e(TAG, "fetchReportDetail failed", e)
                errorMessage = "获取详情失败: ${e.message}"
            } finally {
                isAnalyzing = false
            }
        }
    }

    private fun formatStructuredData(jsonString: String?): String {
        if (jsonString.isNullOrEmpty()) return "暂无结构化数据"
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
