package cn.andrew.digitalhealth.presentation.ui.organ.screen

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import cn.andrew.digitalhealth.R
import cn.andrew.digitalhealth.domain.entity.OrganFinding
import cn.andrew.digitalhealth.presentation.ui.common.component.ModernGlassCard
import cn.andrew.digitalhealth.presentation.ui.theme.GrayIndicator as ColorGray
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceInfoSoft
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceBlueTint
import cn.andrew.digitalhealth.presentation.ui.theme.SuccessGreen as ColorGreen
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceErrorSoft
import cn.andrew.digitalhealth.presentation.ui.theme.TextQuaternary
import cn.andrew.digitalhealth.presentation.ui.theme.TextPrimary
import cn.andrew.digitalhealth.presentation.ui.theme.TextSecondaryDark
import cn.andrew.digitalhealth.presentation.ui.theme.WarningOrange as ColorOrange
import cn.andrew.digitalhealth.presentation.viewmodel.MemberViewModel
import cn.andrew.digitalhealth.presentation.viewmodel.OrganViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.andrew.digitalhealth.presentation.ui.theme.TextMuted
import kotlinx.coroutines.launch
import java.util.Locale

private val BgCard = Color.White
private val TextMain = TextPrimary
private val LeftBodyAreas = listOf("五官", "胸部", "生殖", "全身")
private val RightBodyAreas = listOf("头部", "颈部", "腹部", "四肢")
private val PortraitSubTabs = listOf("头部", "五官", "颈部", "胸部", "腹部", "生殖", "四肢", "全身")

@Composable
fun HealthPortraitContent(
    memberViewModel: MemberViewModel,
    organViewModel: OrganViewModel,
    navController: NavController
) {
    val memberUiState by memberViewModel.uiState.collectAsStateWithLifecycle()
    val organUiState by organViewModel.uiState.collectAsStateWithLifecycle()
    val selectedMemberName = memberUiState.selectedMemberName
    LaunchedEffect(selectedMemberName) {
        val selectedMember = memberUiState.memberList.find { it.name == selectedMemberName }
        selectedMember?.id?.let { memberId ->
            organViewModel.fetchHealthPortrait(memberId)
        }
    }

    val figureImage = findFigureImage(memberViewModel)
    var selectedSubTab by remember { mutableIntStateOf(0) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val portraitData = organUiState.portraitData
    val showInitialLoading = portraitData == null &&
        organUiState.errorMessage == null &&
        selectedMemberName.isNotBlank()
    val categoryByName = remember(portraitData) {
        portraitData?.categories.orEmpty().associateBy { it.typeName }
    }
    val currentTabName = PortraitSubTabs[selectedSubTab]
    val findingsForUI = remember(categoryByName, currentTabName) {
        categoryByName[currentTabName]?.findings.orEmpty()
    }
    val abnormalFindings = remember(findingsForUI) {
        findingsForUI.filter { it.abnormal }
    }
    val healthyFindings = remember(findingsForUI) {
        findingsForUI.filterNot { it.abnormal }
    }
    val statusSpecsByName = remember(categoryByName) {
        categoryByName.mapValues { (_, category) ->
            val findings = category.findings
            if (findings.isEmpty()) {
                Triple("暂无数据", ColorGray, false)
            } else if (findings.any { it.abnormal }) {
                Triple("健康提醒", ColorOrange, true)
            } else {
                Triple("状况良好", ColorGreen, false)
            }
        }
    }

    val switchToTabAndScroll: (String) -> Unit = { title ->
        val index = PortraitSubTabs.indexOf(title)
        if (index != -1) {
            selectedSubTab = index
            coroutineScope.launch {
                listState.animateScrollToItem(1)
            }
        }
    }

    if (showInitialLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = ColorGreen)
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF6F8FB))) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState
    ) {
        item(key = "portrait-figure") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .height(350.dp)
                    .padding(horizontal = 4.dp)
            ) {
                Image(
                    painter = painterResource(id = figureImage),
                    contentDescription = "3D Character",
                    modifier = Modifier.size(320.dp).align(Alignment.Center),
                    contentScale = ContentScale.Fit
                )

                Column(
                    modifier = Modifier.align(Alignment.CenterStart).offset(x = 8.dp, y = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LeftBodyAreas.forEach { name ->
                        val (label, color, alert) = statusSpecsByName[name] ?: Triple("暂无数据", ColorGray, false)
                        StatusCard(name, label, color, true, hasAlert = alert, onClick = { switchToTabAndScroll(name) })
                    }
                }

                Column(
                    modifier = Modifier.align(Alignment.CenterEnd).offset(x = (-8).dp, y = (-10).dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    RightBodyAreas.forEach { name ->
                        val (label, color, alert) = statusSpecsByName[name] ?: Triple("暂无数据", ColorGray, false)
                        StatusCard(name, label, color, false, hasAlert = alert, onClick = { switchToTabAndScroll(name) })
                    }
                }
            }
        }
        item(key = "portrait-content") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFE6EBF2), RoundedCornerShape(26.dp))
                    .padding(top = 16.dp, bottom = 40.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PortraitSubTabs.forEachIndexed { index, title ->
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            color = if (selectedSubTab == index) TextMain else ColorGray,
                            fontWeight = if (selectedSubTab == index) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    selectedSubTab = index
                                }
                                .padding(vertical = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 330.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (organUiState.isLoading) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(150.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ColorGreen)
                        }
                    } else if (findingsForUI.isEmpty()) {
                        Spacer(modifier = Modifier.height(40.dp))
                        cn.andrew.digitalhealth.presentation.ui.archive.screen.EmptyStateIllustration()
                        Spacer(modifier = Modifier.height(5.dp))
                        // 提示文字
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "请点击下方按钮",
                                fontSize = 16.sp,
                                color = TextMuted,
                                fontWeight = FontWeight.Normal
                            )

                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "相机",
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "上传体检单和病历，开启健康管理新模式",
                            fontSize = 14.sp,
                            color = TextMuted,
                            fontWeight = FontWeight.Normal
                        )
                    } else {
                        HealthSection(
                            title = "异常参考",
                            titleColor = ColorOrange,
                            findings = abnormalFindings,
                            onCardClick = { finding ->
                                navController.navigate("organ_report/${finding.organName}")
                            }
                        )

                        if (abnormalFindings.isNotEmpty() && healthyFindings.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        HealthSection(
                            title = "健康参考",
                            titleColor = ColorGreen,
                            findings = healthyFindings,
                            onCardClick = { finding ->
                                navController.navigate("organ_report/${finding.organName}")
                            }
                        )
                        Spacer(modifier = Modifier.height(60.dp))
                    }
                }
            }
        }
    }
    }
}

@Composable
fun HealthSection(
    title: String,
    titleColor: Color,
    findings: List<OrganFinding>,
    onCardClick: (OrganFinding) -> Unit
) {
    if (findings.isEmpty()) return
    val isHealthySection = title == "健康参考"
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = titleColor)
        Spacer(modifier = Modifier.height(12.dp))
        findings.forEach { finding ->
            HealthCard(
                finding = finding,
                isHealthySection = isHealthySection,
                onClick = { onCardClick(finding) }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun HealthCard(
    finding: OrganFinding,
    isHealthySection: Boolean,
    onClick: () -> Unit
) {
    val titleText = buildHealthCardTitle(finding = finding, isHealthySection = isHealthySection)
    val summaryText = finding.summaryText.ifBlank { "暂无总结" }
    val updateDate = finding.date.extractDateText()
    ModernGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = titleText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextMain,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = summaryText,
            fontSize = 13.sp,
            color = TextSecondaryDark,
            lineHeight = 18.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "$updateDate",
            fontSize = 12.sp,
            color = TextQuaternary
        )
    }
    }
}

private fun buildHealthCardTitle(finding: OrganFinding, isHealthySection: Boolean): String {
    return if (isHealthySection) {
        "${finding.organName}功能良好"
    } else {
        "${finding.organName}状态异常"
    }
}

private fun String.normalizeSummary(): String {
    return replace("\n", "")
        .replace("\r", "")
        .replace("整体来看", "")
        .replace("综合来看", "")
        .replace("提示", "")
        .trim()
}

private fun String.extractDateText(): String {
    val match = Regex("\\d{4}-\\d{2}-\\d{2}").find(this)
    return match?.value ?: "未知"
}

@Composable
private fun StatusBadge(
    borderColor: Color,
    symbol: String? = null
) {
    Box(
        modifier = Modifier
            .size(11.dp)
            .border(1.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (symbol != null) {
            Text(
                text = symbol,
                color = borderColor,
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TitleStatusBadge(
    statusColor: Color,
    hasAlert: Boolean
) {
    when {
        hasAlert -> StatusBadge(borderColor = ColorOrange, symbol = "!")
        statusColor == ColorGreen -> StatusBadge(borderColor = ColorGreen, symbol = "✓")
        else -> StatusBadge(borderColor = ColorGray)
    }
}

@Composable
fun StatusCard(
    title: String,
    status: String,
    statusColor: Color,
    isLeft: Boolean,
    hasAlert: Boolean = false,
    onClick: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (!isLeft) {
            DotIndicator(statusColor)
            Spacer(modifier = Modifier.width(8.dp))
        }

        Surface(
            modifier = Modifier
                .width(90.dp)
                .height(54.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
            ),
            shape = RoundedCornerShape(16.dp),
            color = BgCard,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE6EBF2)),
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.width(7.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Spacer(modifier = Modifier.width(0.5.dp))
                        TitleStatusBadge(statusColor = statusColor, hasAlert = hasAlert)
                        Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextMain)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = status, fontSize = 12.sp, color = statusColor, fontWeight = FontWeight.Medium, maxLines = 1)
                    }
                }
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = ColorGray.copy(alpha = 0.5f)
                )
            }
        }

        if (isLeft) {
            Spacer(modifier = Modifier.width(8.dp))
            DotIndicator(statusColor)
        }
    }
}

@Composable
fun DotIndicator(color: Color) {
    Box(modifier = Modifier.size(6.dp).background(color, CircleShape))
}

@DrawableRes
fun findFigureImage(memberViewModel: MemberViewModel): Int {
    val uiState = memberViewModel.uiState.value
    val age = uiState.selectedMemberAge
    val gender = uiState.selectedMemberGender

    return when {
        age == null -> if (gender == "男生") R.drawable.figure_man else R.drawable.figure_woman
        age in 0..3 && gender == "男生" -> R.drawable.figure_babyboy
        age in 0..3 && gender == "女生" -> R.drawable.figure_babygirl
        age in 4..16 && gender == "男生" -> R.drawable.figure_boy
        age in 4..16 && gender == "女生" -> R.drawable.figure_girl
        age in 17..55 && gender == "男生" -> R.drawable.figure_man
        age in 17..55 && gender == "女生" -> R.drawable.figure_woman
        age >= 56 && gender == "男生" -> R.drawable.figure_oldman
        age >= 56 && gender == "女生" -> R.drawable.figure_oldwoman
        else -> R.drawable.figure_man
    }
}
