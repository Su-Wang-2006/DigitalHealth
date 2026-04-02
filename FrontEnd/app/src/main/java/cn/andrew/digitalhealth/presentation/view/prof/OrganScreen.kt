package cn.andrew.digitalhealth.presentation.view.prof

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.andrew.digitalhealth.data.model.FindingData
import cn.andrew.digitalhealth.presentation.viewmodel.OrganViewModel

// --- 局部颜色与样式定义 ---
private val ColorBlueIcon = Color(0xFF4A90E2)  // 图标蓝
private val BgGray = Color(0xFFF7F8FA)          // 背景浅灰
private val TextMain = Color(0xFF1A1C1E)        // 主文字
private val TextSub = Color(0xFF6B6E75)         // 副文字

/**
 * 健康状态详情页面 - 完整绑定版
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrganDetailScreen(
    organName: String,
    organViewModel: OrganViewModel,
    onBack: () -> Unit
) {
    val scrollState = rememberScrollState()

    // 1. 【核心逻辑】从 ViewModel 缓存中反查该器官的详细数据
    val finding = remember(organName, organViewModel.portraitData) {
        organViewModel.portraitData?.categories?.flatMap { it.findings }?.mapNotNull { rawItem ->
            try {
                // 后端返回的是 Map 结构: { "大脑": { ... } }
                val map = rawItem as? Map<String, Any> ?: return@mapNotNull null
                if (!map.containsKey(organName)) return@mapNotNull null

                val innerData = map[organName] as? Map<String, Any> ?: return@mapNotNull null

                val assessment = innerData["overallAssessment"]?.toString() ?: ""
                val summary = innerData["summaryText"]?.toString() ?: ""
                val history = innerData["medicalHistory"]?.toString() ?: "暂无记录"
                val advice = innerData["recommendations"]?.toString() ?: ""
                val reports = (innerData["relatedReports"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()

                FindingData(
                    organName = organName,
                    overallAssessment = assessment,
                    summaryText = summary,
                    medicalHistory = history,
                    relatedReports = reports,
                    recommendations = advice,
                    date = "2026-03-10",
                    abnormal = assessment.contains("注意")
                )
            } catch (e: Exception) {
                Log.e("DetailDebug", "解析详情失败: ${e.message}")
                null
            }
        }?.firstOrNull()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text("健康状态参考", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        containerColor = BgGray
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFFE8F5F1), BgGray),
                        startY = 0f,
                        endY = 1000f
                    )
                )
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. 顶部标题卡片
                TopHeaderCard(
                    organName = organName,
                    updateDate = finding?.date ?: "2026-03-10"
                )

                // 2. 评价卡片
                DetailSectionCard(title = "评价", icon = Icons.Default.ChatBubbleOutline) {
                    Text(
                        text = finding?.overallAssessment ?: "数据加载中...",
                        color = if (finding?.abnormal == true) Color(0xFFFF9C40) else Color(0xFF39C08D),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                // 3. 健康总结卡片
                DetailSectionCard(title = "健康总结", icon = Icons.Default.Assignment) {
                    Text(
                        text = finding?.summaryText ?: "暂无详细总结",
                        color = TextSub,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                // 4. 历史记录卡片
                DetailSectionCard(title = "历史记录", icon = Icons.Default.History) {
                    Text(
                        text = finding?.medicalHistory ?: "暂无历史记录",
                        color = TextSub,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                // 5. 相关报告卡片
                DetailSectionCard(title = "相关报告", icon = Icons.Default.FolderOpen) {
                    if (finding?.relatedReports.isNullOrEmpty()) {
                        Text("暂无关联报告", color = Color.LightGray, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
                    } else {
                        finding?.relatedReports?.forEach { report ->
                            Row(
                                modifier = Modifier.padding(top = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Description, null, modifier = Modifier.size(16.dp), tint = ColorBlueIcon)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = report, color = ColorBlueIcon, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }

                // 6. 日常建议卡片
                DetailSectionCard(title = "日常建议", icon = Icons.Default.Lightbulb) {
                    Text(
                        text = finding?.recommendations ?: "请咨询医生获取专业建议",
                        color = TextSub,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

/**
 * 顶部标题卡片组件
 */
@Composable
fun TopHeaderCard(organName: String, updateDate: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                text = organName,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextMain,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AccessTime, null, modifier = Modifier.size(14.dp), tint = TextSub)
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "更新于：$updateDate", fontSize = 13.sp, color = TextSub)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Surface(color = BgGray, shape = RoundedCornerShape(4.dp)) {
                Text(
                    text = "注：具体体征医学解释，请参照专业医疗机构线下诊断",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    lineHeight = 16.sp
                )
            }
        }
    }
}

/**
 * 通用白色圆角详情卡片
 */
@Composable
fun DetailSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 0.5.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = icon, contentDescription = null, tint = ColorBlueIcon, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextMain)
            }
            content()
        }
    }
}