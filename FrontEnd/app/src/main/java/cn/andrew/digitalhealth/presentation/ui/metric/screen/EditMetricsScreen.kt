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
import cn.andrew.digitalhealth.presentation.ui.common.component.ModernAmbientBackground
import cn.andrew.digitalhealth.presentation.ui.common.component.ModernGradientAction

@Composable
fun EditMetricsScreen(
    navController: NavController,
    viewModel: MetricViewModel
) {
    val categories by viewModel.editCategories.collectAsState()
    val selectedIndex by viewModel.selectedCategoryIndex.collectAsState()

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF6F8FB))) {
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding()
    ) {
        // 顶部导航栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .background(Color.White)
                .padding(horizontal = 16.dp),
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

            ModernGradientAction(
                text = "保存",
                modifier = Modifier.width(76.dp).height(40.dp)
            ) {
                    viewModel.saveEditedMetrics()
                    navController.popBackStack()
            }
        }

        // 主体双栏布局
        Row(modifier = Modifier.fillMaxSize().background(Color(0xFFF6F8FB))) {
            // 左侧分类
            LazyColumn(modifier = Modifier.width(108.dp).fillMaxHeight().background(Color(0xFFF6F8FB))) {
                itemsIndexed(categories) { index, category ->
                    val isSelected = index == selectedIndex
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) Color.White else Color.Transparent)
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
                    .background(Color(0xFFE6EBF2))
            )

            // 右侧指标列表
            Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFFF6F8FB))) {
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
                                color = if (metric.isSelected) Color(0xFFF0F5FF) else Color.White,
                                shape = RoundedCornerShape(16.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (metric.isSelected) AccentBlue.copy(alpha = 0.35f) else Color(0xFFE6EBF2)
                                ),
                                shadowElevation = if (metric.isSelected) 2.dp else 0.dp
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
}


