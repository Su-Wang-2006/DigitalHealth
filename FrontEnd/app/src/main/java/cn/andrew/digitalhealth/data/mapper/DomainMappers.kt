package cn.andrew.digitalhealth.data.mapper

import cn.andrew.digitalhealth.data.local.entity.ArchiveEntity
import cn.andrew.digitalhealth.data.local.entity.ChatMessageEntity
import cn.andrew.digitalhealth.data.local.entity.ChatSessionEntity
import cn.andrew.digitalhealth.data.local.entity.MemberEntity
import cn.andrew.digitalhealth.data.model.ArchiveItem
import cn.andrew.digitalhealth.data.model.CategoryData
import cn.andrew.digitalhealth.data.model.ChatSessionSummary
import cn.andrew.digitalhealth.data.model.MetricItemDto
import cn.andrew.digitalhealth.data.model.MemberItem
import cn.andrew.digitalhealth.data.model.OrganResponse
import cn.andrew.digitalhealth.domain.entity.Archive
import cn.andrew.digitalhealth.domain.entity.ChatMessage
import cn.andrew.digitalhealth.domain.entity.ChatSession
import cn.andrew.digitalhealth.domain.entity.Member
import cn.andrew.digitalhealth.domain.entity.Metric
import cn.andrew.digitalhealth.domain.entity.MetricValue
import cn.andrew.digitalhealth.domain.entity.OrganCategory
import cn.andrew.digitalhealth.domain.entity.OrganFinding
import cn.andrew.digitalhealth.domain.entity.OrganPortrait
fun MemberItem.toDomain(): Member = Member(id, name, birthday, gender, avatarUrl)

fun MemberEntity.toDomain(): Member = Member(id, name, birthday, gender, avatarUrl)

fun Member.toDataModel(): MemberItem = MemberItem(id, name, birthday, gender, avatarUrl)

fun Member.toLocalEntity(): MemberEntity = MemberEntity(id, name, birthday, gender, avatarUrl)

fun ArchiveItem.toDomain(): Archive = Archive(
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

fun ArchiveEntity.toDomain(): Archive = Archive(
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

fun Archive.toDataModel(): ArchiveItem = ArchiveItem(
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

fun Archive.toLocalEntity(): ArchiveEntity = ArchiveEntity(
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

fun ChatMessage.toLocalEntity(sessionId: String): ChatMessageEntity = ChatMessageEntity(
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

fun ChatMessageEntity.toDomain(): ChatMessage = ChatMessage(
    id = id,
    text = text,
    isUser = isUser,
    imageUrl = imageUrl,
    isImage = isImage,
    isVoice = isVoice,
    voiceDuration = voiceDuration,
    voiceFilePath = voiceFilePath
)

fun ChatSessionEntity.toDomain(): ChatSession = ChatSession(
    id = id,
    title = title,
    lastMessage = lastMessage,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun ChatSession.toDataModel(): ChatSessionSummary = ChatSessionSummary(
    id = id,
    title = title,
    lastMessage = lastMessage,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun MetricItemDto.toDomain(): Metric = Metric(
    title = metricName,
    unit = unit.orEmpty(),
    values = values.orEmpty().map { value ->
        MetricValue(
            label = value.time?.take(10).orEmpty(),
            value = value.value ?: "-"
        )
    }
)

fun Metric.toDataModel(): cn.andrew.digitalhealth.data.model.MetricItem =
    cn.andrew.digitalhealth.data.model.MetricItem(
        title = title,
        unit = unit,
        values = values.map {
            cn.andrew.digitalhealth.data.model.MetricValue(
                label = it.label,
                value = it.value
            )
        }
    )

fun OrganResponse.toDomain(): OrganPortrait = OrganPortrait(
    categories = categories.map { it.toDomain() }
)

fun CategoryData.toDomain(): OrganCategory = OrganCategory(
    typeName = typeName,
    status = status,
    findings = findings.mapNotNull { it.toDomainFinding() }
)

private fun Map<String, Any>.toDomainFinding(): OrganFinding? {
    return try {
        val organKey = keys.firstOrNull() ?: return null
        val innerData = get(organKey) as? Map<String, Any> ?: return null
        val assessment = innerData["overallAssessment"]?.toString().orEmpty()

        OrganFinding(
            organName = organKey,
            overallAssessment = assessment,
            summaryText = innerData["summaryText"]?.toString()
                ?: innerData["recommendations"]?.toString().orEmpty(),
            medicalHistory = innerData["medicalHistory"]?.toString() ?: "暂无历史记录",
            relatedReports = (innerData["relatedReports"] as? List<*>)
                ?.mapNotNull { it?.toString() }
                .orEmpty(),
            recommendations = innerData["recommendations"]?.toString().orEmpty(),
            date = innerData["updatedAt"]?.toString().orEmpty(),
            abnormal = assessment == "需要注意" || assessment.contains("注意")
        )
    } catch (_: Exception) {
        null
    }
}
