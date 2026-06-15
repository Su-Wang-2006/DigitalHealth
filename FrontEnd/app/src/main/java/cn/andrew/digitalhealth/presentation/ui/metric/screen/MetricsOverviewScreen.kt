package cn.andrew.digitalhealth.presentation.ui.metric.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import cn.andrew.digitalhealth.presentation.model.MetricItem
import cn.andrew.digitalhealth.presentation.ui.common.component.ModernGradientAction
import cn.andrew.digitalhealth.presentation.ui.common.component.ModernIconTile
import cn.andrew.digitalhealth.presentation.ui.common.component.ModernSectionHeader
import cn.andrew.digitalhealth.presentation.ui.theme.AccentBlue
import cn.andrew.digitalhealth.presentation.ui.theme.BrandGreen
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceBlueTint
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceCard
import cn.andrew.digitalhealth.presentation.ui.theme.TextPrimary
import cn.andrew.digitalhealth.presentation.ui.theme.TextSoft
import cn.andrew.digitalhealth.presentation.viewmodel.MetricViewModel
import androidx.compose.foundation.lazy.items

@Composable
fun HealthMetricsContent(
    navController: NavController,
    viewModel: MetricViewModel
) {
    val metricsList by viewModel.metricsList.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = Color.White
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                MetricOverviewPanel(metricCount = metricsList.size)
            }

            item {
                ModernSectionHeader(
                    title = "常用指标",
                    subtitle = "追踪你关注的健康指标变化",
                    icon = Icons.Rounded.Edit
                ) {
                    ModernGradientAction(
                        text = "编辑",
                        icon = Icons.Rounded.Edit,
                        modifier = Modifier.width(88.dp).height(40.dp)
                    ) { navController.navigate("edit_metrics") }
                }
            }

            if (metricsList.isEmpty()) {
                item {
                    EmptyMetricPanel()
                }
            } else {
                items(metricsList) { metric ->
                    MetricCardItem(
                        metric = metric,
                        onClick = {
                            navController.navigate("metric_detail/${metric.title}")
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun MetricCardItem(
    metric: MetricItem,
    onClick: () -> Unit
) {
    val latest = metric.values.firstOrNull()
    val displayValue = latest?.value ?: "-"
    val displayDate = latest?.label?.take(10).orEmpty()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE6EBF2)),
        shadowElevation = 2.dp
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(Brush.verticalGradient(listOf(AccentBlue, BrandGreen)))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = metric.title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        if (metric.unit.isNotBlank()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = SurfaceBlueTint
                            ) {
                                Text(
                                    text = metric.unit,
                                    color = AccentBlue,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    if (displayValue == "-") {
                        Text(
                            text = "暂无数据",
                            fontSize = 13.sp,
                            color = TextSoft
                        )
                    } else {
                        Text(
                            text = displayValue,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary
                        )
                        if (displayDate.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = "最近记录 $displayDate", fontSize = 12.sp, color = TextSoft)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(AccentBlue, BrandGreen))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, "详情", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun MetricOverviewPanel(metricCount: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE6EBF2)),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ModernIconTile(
                icon = Icons.Rounded.MonitorHeart,
                background = Color(0xFFF0F5FF),
                size = 50.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("指标总览", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(modifier = Modifier.height(4.dp))
                Text("已关注 $metricCount 项常用健康指标", color = TextSoft, fontSize = 13.sp)
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFFEAF7F3)
            ) {
                Text(
                    "持续追踪",
                    color = BrandGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyMetricPanel() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceBlueTint
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("暂无指标数据", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Text("上传报告或手动录入后，这里会展示趋势。", color = TextSoft, fontSize = 13.sp)
        }
    }
}
