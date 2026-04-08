package cn.andrew.digitalhealth.presentation.mapper

import cn.andrew.digitalhealth.domain.entity.Archive
import cn.andrew.digitalhealth.domain.entity.ChatSession
import cn.andrew.digitalhealth.domain.entity.Member
import cn.andrew.digitalhealth.domain.entity.Metric
import cn.andrew.digitalhealth.domain.entity.UploadTask
import cn.andrew.digitalhealth.domain.result.MemberCreationResult
import cn.andrew.digitalhealth.presentation.model.ArchiveItem
import cn.andrew.digitalhealth.presentation.model.ChatSessionSummary
import cn.andrew.digitalhealth.presentation.model.CreateMemberResponse
import cn.andrew.digitalhealth.presentation.model.MemberItem
import cn.andrew.digitalhealth.presentation.model.MetricItem
import cn.andrew.digitalhealth.presentation.model.MetricValue

fun Member.toUiModel(): MemberItem = MemberItem(id, name, birthday, gender, avatarUrl)

fun Archive.toUiModel(): ArchiveItem = ArchiveItem(
    id = id,
    memberId = memberId,
    reportType = reportType,
    reportDate = reportDate,
    fileName = fileName,
    filePath = filePath,
    hospitalName = hospitalName,
    department = department,
    diagnosis = diagnosis,
    status = status,
    aiSummary = aiSummary,
    uploadTime = uploadTime,
    processingStage = processingStage,
    structuredReady = structuredReady,
    aiSummaryReady = aiSummaryReady,
    portraitReady = portraitReady,
    isCompleted = isCompleted,
    structuredData = structuredData
)

fun Metric.toUiModel(): MetricItem = MetricItem(
    title = title,
    unit = unit,
    values = values.map { MetricValue(it.label, it.value) }
)

fun ChatSession.toUiModel(): ChatSessionSummary = ChatSessionSummary(
    id = id,
    title = title,
    lastMessage = lastMessage,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun UploadTask.toUiModel(): cn.andrew.digitalhealth.presentation.model.UploadTask =
    cn.andrew.digitalhealth.presentation.model.UploadTask(
        id = id,
        memberName = memberName,
        isUploading = isUploading,
        isError = isError,
        errorMsg = errorMsg
    )

fun MemberCreationResult.toUiModel(): CreateMemberResponse = CreateMemberResponse(
    code = code,
    msg = msg,
    data = member?.toUiModel()
)
