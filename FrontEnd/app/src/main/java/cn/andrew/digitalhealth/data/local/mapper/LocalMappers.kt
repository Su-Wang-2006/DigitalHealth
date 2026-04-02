package cn.andrew.digitalhealth.data.local.mapper

import cn.andrew.digitalhealth.data.local.entity.ArchiveEntity
import cn.andrew.digitalhealth.data.local.entity.ChatMessageEntity
import cn.andrew.digitalhealth.data.local.entity.ChatSessionEntity
import cn.andrew.digitalhealth.data.local.entity.MemberEntity
import cn.andrew.digitalhealth.data.local.entity.MetricRecordEntity
import cn.andrew.digitalhealth.data.model.ArchiveItem
import cn.andrew.digitalhealth.data.model.ChatSessionSummary
import cn.andrew.digitalhealth.data.model.MemberItem
import cn.andrew.digitalhealth.presentation.view.metric.MetricItemDto
import cn.andrew.digitalhealth.presentation.view.metric.MetricValueDto
import cn.andrew.digitalhealth.presentation.viewmodel.ChatMessage

fun MemberItem.toEntity(): MemberEntity = MemberEntity(
    id = id,
    name = name,
    birthday = birthday,
    gender = gender,
    avatarUrl = avatarUrl
)

fun MemberEntity.toModel(): MemberItem = MemberItem(
    id = id,
    name = name,
    birthday = birthday,
    gender = gender,
    avatarUrl = avatarUrl
)

fun ArchiveItem.toEntity(): ArchiveEntity = ArchiveEntity(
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
    structuredData = structuredData
)

fun ArchiveEntity.toModel(): ArchiveItem = ArchiveItem(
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
    structuredData = structuredData
)

fun List<MetricItemDto>.toEntities(memberId: Long): List<MetricRecordEntity> {
    return flatMap { item ->
        item.values.orEmpty().map { value ->
            MetricRecordEntity(
                memberId = memberId,
                metricName = item.metricName,
                unit = item.unit,
                value = value.value,
                time = value.time
            )
        }
    }
}

fun List<MetricRecordEntity>.toMetricItemDtos(): List<MetricItemDto> {
    return groupBy { it.metricName }
        .map { (metricName, records) ->
            MetricItemDto(
                metricName = metricName,
                unit = records.firstOrNull()?.unit,
                values = records
                    .sortedWith(
                        compareByDescending<MetricRecordEntity> { it.time.orEmpty() }
                            .thenByDescending { it.localId }
                    )
                    .map { record ->
                        MetricValueDto(
                            value = record.value,
                            time = record.time
                        )
                    }
            )
        }
        .sortedBy { it.metricName }
}

fun ChatMessage.toEntity(sessionId: String): ChatMessageEntity = ChatMessageEntity(
    id = id,
    sessionId = sessionId,
    text = text,
    isUser = isUser,
    imageUrl = imageUrl,
    isImage = isImage,
    isVoice = isVoice,
    voiceDuration = voiceDuration,
    voiceFilePath = voiceFilePath,
    createdAt = System.currentTimeMillis()
)

fun ChatMessageEntity.toModel(): ChatMessage = ChatMessage(
    id = id,
    text = text,
    isUser = isUser,
    imageUrl = imageUrl,
    isImage = isImage,
    isVoice = isVoice,
    voiceDuration = voiceDuration,
    voiceFilePath = voiceFilePath
)

fun ChatSessionEntity.toModel(): ChatSessionSummary = ChatSessionSummary(
    id = id,
    title = title,
    lastMessage = lastMessage,
    createdAt = createdAt,
    updatedAt = updatedAt
)


