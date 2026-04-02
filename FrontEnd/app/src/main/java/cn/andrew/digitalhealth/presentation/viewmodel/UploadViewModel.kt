package cn.andrew.digitalhealth.presentation.viewmodel

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.core.logging.AppLogger
import cn.andrew.digitalhealth.core.util.FileUploadHelper
import cn.andrew.digitalhealth.domain.entity.UploadTask as DomainUploadTask
import cn.andrew.digitalhealth.domain.request.UploadArchiveCommand
import cn.andrew.digitalhealth.domain.usecase.archive.FetchArchivesUseCase
import cn.andrew.digitalhealth.domain.usecase.archive.FetchReportDetailUseCase
import cn.andrew.digitalhealth.domain.usecase.archive.UploadArchiveUseCase
import cn.andrew.digitalhealth.domain.usecase.uploadtask.ObserveUploadTasksUseCase
import cn.andrew.digitalhealth.domain.usecase.uploadtask.RemoveUploadTaskUseCase
import cn.andrew.digitalhealth.domain.usecase.uploadtask.SaveUploadTaskUseCase
import cn.andrew.digitalhealth.presentation.mapper.toUiModel
import cn.andrew.digitalhealth.presentation.model.ArchiveFile
import cn.andrew.digitalhealth.presentation.model.ArchiveItem
import cn.andrew.digitalhealth.presentation.model.UploadTask
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject

private const val TAG = "UploadViewModel"

@HiltViewModel
class UploadViewModel @Inject constructor(
    private val uploadArchiveUseCase: UploadArchiveUseCase,
    private val fetchArchivesUseCase: FetchArchivesUseCase,
    private val fetchReportDetailUseCase: FetchReportDetailUseCase,
    private val observeUploadTasksUseCase: ObserveUploadTasksUseCase,
    private val saveUploadTaskUseCase: SaveUploadTaskUseCase,
    private val removeUploadTaskUseCase: RemoveUploadTaskUseCase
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
    val uploadTasks: StateFlow<List<UploadTask>> = _uploadTasks.asStateFlow()

    init {
        viewModelScope.launch {
            observeUploadTasksUseCase().collect { tasks ->
                _uploadTasks.value = tasks.map { it.toUiModel() }
            }
        }
    }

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
        val uploadTask = DomainUploadTask(
            id = taskId,
            memberName = memberName,
            isUploading = true,
            isError = false,
            errorMsg = null,
            createdAt = System.currentTimeMillis()
        )

        viewModelScope.launch {
            saveUploadTaskUseCase(uploadTask)
        }
        onFinishRoute()

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val filePayloads = files.mapNotNull { archiveFile ->
                    FileUploadHelper.uriToFilePayload(context, archiveFile.uri, "files")
                }
                if (filePayloads.isEmpty()) {
                    throw IllegalStateException("图片处理失败")
                }

                val response = uploadArchiveUseCase(
                    UploadArchiveCommand(
                        memberId = memberId,
                        reportType = reportType,
                        reportDate = reportDate,
                        files = filePayloads
                    )
                )

                if (response.code == 200) {
                    removeUploadTaskUseCase(taskId)
                    fetchArchives(memberId)
                } else {
                    throw IllegalStateException(response.msg)
                }
            } catch (e: Exception) {
                AppLogger.e(TAG, "uploadArchives failed", e)
                saveUploadTaskUseCase(
                    uploadTask.copy(
                        isUploading = false,
                        isError = true,
                        errorMsg = e.message
                    )
                )
            }
        }
    }

    fun removeTask(taskId: String) {
        viewModelScope.launch {
            removeUploadTaskUseCase(taskId)
        }
    }

    fun fetchArchives(memberId: Long) {
        viewModelScope.launch {
            try {
                isLoading = true
                errorMessage = null
                archiveList = fetchArchivesUseCase(memberId).map { it.toUiModel() }
                if (archiveList.isEmpty()) {
                    errorMessage = "未获取到档案列表"
                }
            } catch (e: Exception) {
                AppLogger.e(TAG, "fetchArchives failed", e)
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
                    selectedArchiveItem = item.toUiModel()
                    aiResult = item.aiSummary
                    structuredDataFormatted = formatStructuredData(item.structuredData)
                } else {
                    errorMessage = "获取详情失败"
                }
            } catch (e: Exception) {
                AppLogger.e(TAG, "fetchReportDetail failed", e)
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
