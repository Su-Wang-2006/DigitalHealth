package cn.andrew.digitalhealth.presentation.ui.organ.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.andrew.digitalhealth.domain.entity.OrganFinding
import cn.andrew.digitalhealth.presentation.ui.theme.IconBlue
import cn.andrew.digitalhealth.presentation.ui.theme.SuccessGreen
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceGraySoft as BgGray
import cn.andrew.digitalhealth.presentation.ui.theme.TextPrimary
import cn.andrew.digitalhealth.presentation.ui.theme.TextSecondaryDark as TextSub
import cn.andrew.digitalhealth.presentation.ui.theme.WarningOrange
import cn.andrew.digitalhealth.presentation.viewmodel.OrganViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private val ColorBlueIcon = IconBlue
private val TextMain = TextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrganDetailScreen(
    organName: String,
    organViewModel: OrganViewModel,
    onBack: () -> Unit
) {
    val organUiState by organViewModel.uiState.collectAsStateWithLifecycle()
    val finding = remember(organName, organUiState.portraitData) {
        organUiState.portraitData
            ?.categories
            ?.flatMap { it.findings }
            ?.firstOrNull { it.organName == organName }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text("健康状态参考", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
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
                        colors = listOf(cn.andrew.digitalhealth.presentation.ui.theme.SurfaceMint, BgGray),
                        startY = 0f,
                        endY = 1000f
                    )
                )
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "header") {
                    TopHeaderCard(
                        organName = organName,
                        updateDate = finding?.date?.takeIf { it.isNotBlank() } ?: "未知"
                    )
                }

                item(key = "assessment") {
                    DetailSectionCard(title = "评价", icon = Icons.Default.ChatBubbleOutline) {
                        Text(
                            text = finding?.overallAssessment ?: "数据加载中...",
                            color = if (finding?.abnormal == true) WarningOrange else SuccessGreen,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }

                item(key = "summary") {
                    DetailSectionCard(title = "健康总结", icon = Icons.AutoMirrored.Filled.Assignment) {
                        Text(
                            text = finding?.summaryText ?: "暂无详细总结",
                            color = TextSub,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }

                item(key = "history") {
                    DetailSectionCard(title = "历史记录", icon = Icons.Default.History) {
                        Text(
                            text = finding?.medicalHistory ?: "暂无历史记录",
                            color = TextSub,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }

                item(key = "reports") {
                    DetailSectionCard(title = "相关报告", icon = Icons.Default.FolderOpen) {
                        if (finding?.relatedReports.isNullOrEmpty()) {
                            Text(
                                "暂无关联报告",
                                color = Color.LightGray,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        } else {
                            finding.relatedReports.forEach { report ->
                                Row(
                                    modifier = Modifier.padding(top = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Description,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = ColorBlueIcon
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = report,
                                        color = ColorBlueIcon,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "advice") {
                    DetailSectionCard(title = "日常建议", icon = Icons.Default.Lightbulb) {
                        Text(
                            text = finding?.recommendations ?: "请咨询医生获取专业建议。",
                            color = TextSub,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }

                item(key = "bottom-spacer") {
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}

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
                Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(14.dp), tint = TextSub)
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "更新于：$updateDate", fontSize = 13.sp, color = TextSub)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Surface(color = BgGray, shape = RoundedCornerShape(4.dp)) {
                Text(
                    text = "注：具体体征医学解释，请以专业医疗机构线下诊断为准。",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    lineHeight = 16.sp
                )
            }
        }
    }
}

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

