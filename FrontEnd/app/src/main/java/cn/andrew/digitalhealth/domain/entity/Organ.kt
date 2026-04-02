package cn.andrew.digitalhealth.domain.entity

data class OrganPortrait(
    val categories: List<OrganCategory> = emptyList()
)

data class OrganCategory(
    val typeName: String,
    val status: String,
    val findings: List<OrganFinding> = emptyList()
)

data class OrganFinding(
    val organName: String,
    val overallAssessment: String,
    val summaryText: String,
    val medicalHistory: String,
    val relatedReports: List<String>,
    val recommendations: String,
    val date: String,
    val abnormal: Boolean
)
