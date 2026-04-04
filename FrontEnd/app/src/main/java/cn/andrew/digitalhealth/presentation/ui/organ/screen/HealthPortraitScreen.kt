package cn.andrew.digitalhealth.presentation.ui.organ.screen

import android.util.Log
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import cn.andrew.digitalhealth.R
import cn.andrew.digitalhealth.domain.entity.OrganFinding
import cn.andrew.digitalhealth.presentation.ui.theme.GrayIndicator as ColorGray
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceBlueTint
import cn.andrew.digitalhealth.presentation.ui.theme.SuccessGreen as ColorGreen
import cn.andrew.digitalhealth.presentation.ui.theme.TextPrimary
import cn.andrew.digitalhealth.presentation.ui.theme.TextSecondaryDark
import cn.andrew.digitalhealth.presentation.ui.theme.ThemeBlue
import cn.andrew.digitalhealth.presentation.ui.theme.WarningOrange as ColorOrange
import cn.andrew.digitalhealth.presentation.viewmodel.MemberViewModel
import cn.andrew.digitalhealth.presentation.viewmodel.OrganViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

private val BgCard = Color.White
private val TextMain = TextPrimary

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
            Log.d("PortraitUI", "切换成员: $selectedMemberName, ID: $memberId")
            organViewModel.fetchHealthPortrait(memberId)
        }
    }

    val figureImage = findFigureImage(memberViewModel)
    val subTabs = listOf("头部", "五官", "颈部", "胸部", "腹部", "生殖", "四肢", "全身")
    var selectedSubTab by remember { mutableIntStateOf(0) }

    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    var tabAreaOffsetY by remember { mutableFloatStateOf(0f) }

    val portraitData = organUiState.portraitData
    val currentTabName = subTabs[selectedSubTab]
    val currentCategory = portraitData?.categories?.find { it.typeName == currentTabName }
    val findingsForUI = currentCategory?.findings.orEmpty()
    val abnormalFindings = findingsForUI.filter { it.abnormal }
    val healthyFindings = findingsForUI.filterNot { it.abnormal }

    fun getStatusSpecs(typeName: String): Triple<String, Color, Boolean> {
        val findings = portraitData?.categories?.find { it.typeName == typeName }?.findings.orEmpty()
        if (findings.isEmpty()) return Triple("暂无数据", ColorGray, false)
        val hasAbnormal = findings.any { it.abnormal }
        return if (hasAbnormal) {
            Triple("健康提醒", ColorOrange, true)
        } else {
            Triple("状况良好", ColorGreen, false)
        }
    }

    val switchToTabAndScroll: (String) -> Unit = { title ->
        val index = subTabs.indexOf(title)
        if (index != -1) {
            selectedSubTab = index
            coroutineScope.launch {
                scrollState.animateScrollTo(tabAreaOffsetY.toInt())
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(350.dp)) {
            Image(
                painter = painterResource(id = figureImage),
                contentDescription = "3D Character",
                modifier = Modifier.size(320.dp).align(Alignment.Center),
                contentScale = ContentScale.Fit
            )

            Column(
                modifier = Modifier.align(Alignment.CenterStart).offset(y = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                listOf("五官", "胸部", "生殖", "全身").forEach { name ->
                    val (label, color, alert) = getStatusSpecs(name)
                    StatusCard(name, label, color, true, hasAlert = alert, onClick = { switchToTabAndScroll(name) })
                }
            }

            Column(
                modifier = Modifier.align(Alignment.CenterEnd).offset(y = (-10).dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                listOf("头部", "颈部", "腹部", "四肢").forEach { name ->
                    val (label, color, alert) = getStatusSpecs(name)
                    StatusCard(name, label, color, false, hasAlert = alert, onClick = { switchToTabAndScroll(name) })
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(Color.White)
                .onGloballyPositioned { coordinates -> tabAreaOffsetY = coordinates.positionInParent().y }
                .padding(top = 16.dp, bottom = 40.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                subTabs.forEachIndexed { index, title ->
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
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = "暂无数据展示", color = ColorGray, fontSize = 13.sp)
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

@Composable
fun HealthSection(
    title: String,
    titleColor: Color,
    findings: List<OrganFinding>,
    onCardClick: (OrganFinding) -> Unit
) {
    if (findings.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = titleColor)
        Spacer(modifier = Modifier.height(12.dp))
        findings.forEach { finding ->
            HealthCard(finding = finding, onClick = { onCardClick(finding) })
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun HealthCard(finding: OrganFinding, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceBlueTint, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Text(text = "${finding.organName}状态分析", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextMain)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = finding.summaryText,
            fontSize = 13.sp,
            color = TextSecondaryDark,
            lineHeight = 18.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(text = finding.date, fontSize = 12.sp, color = ColorGray)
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
            shape = RoundedCornerShape(10.dp),
            color = BgCard,
            shadowElevation = 1.dp
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {


                Spacer(modifier = Modifier.width(6.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextMain)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = status, fontSize = 10.sp, color = statusColor, maxLines = 1)
                        if (hasAlert) {
                            Box(
                                modifier = Modifier
                                    .padding(start = 2.dp)
                                    .size(10.dp)
                                    .background(statusColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("!", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                            }
                        }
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
