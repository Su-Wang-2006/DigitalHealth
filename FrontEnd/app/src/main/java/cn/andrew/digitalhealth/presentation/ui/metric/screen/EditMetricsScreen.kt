package cn.andrew.digitalhealth.presentation.ui.metric.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import cn.andrew.digitalhealth.presentation.ui.theme.AccentBlue
import cn.andrew.digitalhealth.presentation.ui.theme.BorderLight
import cn.andrew.digitalhealth.presentation.ui.theme.LightBlueBackground
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceBlueSoft
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceGraySoft
import cn.andrew.digitalhealth.presentation.ui.theme.TextPrimary
import cn.andrew.digitalhealth.presentation.ui.theme.TextQuaternary
import cn.andrew.digitalhealth.presentation.viewmodel.MetricViewModel

@Composable
fun EditMetricsScreen(
    navController: NavController,
    viewModel: MetricViewModel
) {
    val categories by viewModel.editCategories.collectAsState()
    val selectedIndex by viewModel.selectedCategoryIndex.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().background(Color.White).statusBarsPadding()
    ) {
        // 顶部导航栏
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(36.dp).shadow(2.dp, CircleShape).background(Color.White, CircleShape)
                    .clickable { navController.popBackStack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.ArrowBackIosNew, "返回", tint = Color.Black, modifier = Modifier.size(18.dp))
            }

            Text(text = "编辑指标", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.Black)

            Surface(
                color = AccentBlue,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    viewModel.saveEditedMetrics()
                    navController.popBackStack()
                }
            ) {
                Text(
                    text = "保存", color = Color.White, fontSize = 14.sp,
                    fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // 主体双栏布局
        Row(modifier = Modifier.fillMaxSize().background(SurfaceBlueSoft)) {
            // 左侧分类
            LazyColumn(modifier = Modifier.width(100.dp).fillMaxHeight().background(Color.White)) {
                itemsIndexed(categories) { index, category ->
                    val isSelected = index == selectedIndex
                    Box(
                        modifier = Modifier.fillMaxWidth().height(60.dp)
                            .background(if (isSelected) SurfaceBlueSoft else Color.White)
                            .clickable { viewModel.selectCategory(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = category.name,
                            fontSize = 15.sp,
                            color = if (isSelected) TextPrimary else TextQuaternary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(BorderLight.copy(alpha = 0.6f))
            )

            // 右侧指标列表
            Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color.White)) {
                val currentCategory = categories.getOrNull(selectedIndex)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    currentCategory?.items?.let { items ->
                        items(items) { metric ->
                            Surface(
                                modifier = Modifier.fillMaxWidth()
                                    .clickable { viewModel.toggleMetricSelection(currentCategory.id, metric.id) },
                                color = SurfaceGraySoft,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = metric.name, fontSize = 15.sp, color = TextPrimary)
                                    Icon(
                                        imageVector = if (metric.isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (metric.isSelected) AccentBlue else BorderLight,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


