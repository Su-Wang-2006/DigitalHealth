package cn.andrew.digitalhealth.presentation.view.prof

import android.util.Log
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.verticalScroll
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
import cn.andrew.digitalhealth.presentation.viewmodel.MemberViewModel
import cn.andrew.digitalhealth.data.model.FindingData
import cn.andrew.digitalhealth.presentation.viewmodel.OrganViewModel
import kotlinx.coroutines.launch

private val ColorGreen = Color(0xFF39C08D)
private val ColorOrange = Color(0xFFFF9C40)
private val ColorGray = Color(0xFFB1B4BC)
private val BgCard = Color.White
private val TextMain = Color(0xFF1A1C1E)

@Composable
fun HealthPortraitContent(
    memberViewModel: MemberViewModel,
    organViewModel: OrganViewModel,
    navController: NavController
) {
    // 监听成员切换，自动请求画像
    val selectedMemberName = memberViewModel.selectedMemberName
    LaunchedEffect(selectedMemberName) {
        val selectedMember = memberViewModel.memberList.find { it.name == selectedMemberName }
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

    val portraitData = organViewModel.portraitData
    val currentTabName = subTabs[selectedSubTab]
    val currentCategory = portraitData?.categories?.find { it.typeName == currentTabName }

    val findingsForUI = remember(currentCategory) {
        currentCategory?.findings?.mapNotNull { rawItem ->
            try {
                // 后端返回的是 Object，这里会被 Gson 转成 Map
                val map = rawItem as? Map<String, Any> ?: return@mapNotNull null
                val organKey = map.keys.firstOrNull() ?: return@mapNotNull null
                val innerData = map[organKey] as? Map<String, Any> ?: return@mapNotNull null

                val assessment = innerData["overallAssessment"]?.toString() ?: ""
                val summary = innerData["summaryText"]?.toString()
                    ?: innerData["recommendations"]?.toString() ?: ""
                val history = innerData["medicalHistory"]?.toString() ?: "暂无历史记录"
                val advice = innerData["recommendations"]?.toString() ?: ""
                val reports = (innerData["relatedReports"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()

                FindingData(
                    organName = organKey,
                    overallAssessment = assessment,
                    summaryText = summary,
                    medicalHistory = history,
                    relatedReports = reports,
                    recommendations = advice,
                    date = "2026-03-10",
                    abnormal = assessment == "需注意"
                )
            } catch (e: Exception) {
                Log.e("PortraitDebug", "解析卡片数据异常: ${e.message}")
                null
            }
        } ?: emptyList()
    }

    val abnormalFindings = findingsForUI.filter { it.abnormal }
    val healthyFindings = findingsForUI.filter { !it.abnormal }

    @Composable
    fun getStatusSpecs(typeName: String): Triple<String, Color, Boolean> {
        val category = portraitData?.categories?.find { it.typeName == typeName }
        val findings = category?.findings ?: emptyList()

        if (findings.isEmpty()) return Triple("暂无数据", ColorGray, false)

        var hasAbnormal = false
        findings.forEach { item ->
            val map = item as? Map<String, Any>
            val key = map?.keys?.firstOrNull()
            val inner = map?.get(key) as? Map<String, Any>
            if (inner?.get("overallAssessment")?.toString() == "需注意") {
                hasAbnormal = true
            }
        }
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
        modifier = Modifier.fillMaxSize().verticalScroll(scrollState)
    ) {
        // 第一部分：身体画像区域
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

        // 第二部分：二级部位切换栏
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
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                selectedSubTab = index
                            }
                            .padding(vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 第三部分：动态卡片列表
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(min = 330.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (organViewModel.isLoading) {
                    Box(modifier = Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ColorGreen)
                    }
                } else if (findingsForUI.isEmpty()) {
                    Spacer(modifier = Modifier.height(40.dp))
                    cn.andrew.digitalhealth.presentation.view.rep.EmptyStateIllustration()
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
    findings: List<FindingData>,
    onCardClick: (FindingData) -> Unit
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
fun HealthCard(finding: FindingData, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF4F7FF), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Text(text = finding.organName + "状况分析", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextMain)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = finding.summaryText,
            fontSize = 13.sp,
            color = Color(0xFF757575),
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
                Box(
                    modifier = Modifier.size(28.dp).background(statusColor.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {}

                Spacer(modifier = Modifier.width(6.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextMain)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = status, fontSize = 10.sp, color = statusColor, maxLines = 1)
                        if (hasAlert) {
                            Box(
                                modifier = Modifier.padding(start = 2.dp).size(10.dp).background(statusColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("!", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(14.dp), tint = ColorGray.copy(alpha = 0.5f))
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
    val age = memberViewModel.selectedMemberAge
    val gender = memberViewModel.selectedMemberGender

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
