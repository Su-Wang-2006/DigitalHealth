package cn.andrew.digitalhealth.presentation.ui.metric.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import cn.andrew.digitalhealth.presentation.model.MetricItem
import cn.andrew.digitalhealth.presentation.ui.theme.AccentBlue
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
            contentPadding = PaddingValues(top = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "常用指标", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)

                    Surface(
                        color = AccentBlue,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            navController.navigate("edit_metrics")
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "编辑", tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "编辑", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            items(metricsList) { metric ->
                MetricCardItem(
                    metric = metric,
                    onClick = {
                        // 假设你在 Navigation 中注册的路由名字是 "metric_detail"
                        // 如果你需要传递指标名称，可以写成 "metric_detail/${metric.title}"
                        navController.navigate("metric_detail/${metric.title}")
                    }
                )
            }
        }
    }
}

@Composable
fun MetricCardItem(
    metric: MetricItem,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(6.dp).background(AccentBlue, CircleShape))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = metric.title, color = AccentBlue, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = metric.unit, color = AccentBlue.copy(alpha = 0.7f), fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                    val firstItem = metric.values.first()
                    if (metric.title == "血压" && firstItem.value.contains("/")) {
                        val parts = firstItem.value.split("/", limit = 2)
                        val systolic = parts.getOrElse(0) { "-" }
                        val diastolic = parts.getOrElse(1) { "-" }
                        if (systolic == "-" || diastolic == "-") {
                            Column {
                                Text(
                                    text = "暂无数据",
                                    fontSize = 13.sp,
                                    color = TextSoft
                                )
                            }
                        } else {
                            Column {
                                Text(
                                    text = "$systolic / $diastolic",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = firstItem.label.take(10),
                                    fontSize = 12.sp,
                                    color = TextSoft
                                )
                            }
                        }
                    } else {
                        Column {
                            if (firstItem.value == "-") {
                                Text(
                                    text = "暂无数据",
                                    fontSize = 13.sp,
                                    color = TextSoft
                                )
                            } else {
                                Text(text = firstItem.value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(text = firstItem.label.take(10), fontSize = 12.sp, color = TextSoft)
                            }
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(AccentBlue, CircleShape)
                    .clickable { onClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, "详情", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}
