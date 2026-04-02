package cn.andrew.digitalhealth.presentation.view.metric

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
        // 椤堕儴瀵艰埅鏍?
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
                Icon(Icons.Rounded.ArrowBackIosNew, "杩斿洖", tint = Color.Black, modifier = Modifier.size(18.dp))
            }

            Text(text = "缂栬緫鎸囨爣", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.Black)

            Surface(
                color = Color(0xFF3B71FF),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.clickable {
                    viewModel.saveEditedMetrics() // 鐐瑰嚮淇濆瓨
                    navController.popBackStack()  // 杩斿洖棣栭〉
                }
            ) {
                Text(
                    text = "淇濆瓨", color = Color.White, fontSize = 14.sp,
                    fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // 涓讳綋鍙屾爮甯冨眬
        Row(modifier = Modifier.fillMaxSize().background(Color(0xFFEAF1F8))) {
            // 宸︿晶鍒嗙被
            LazyColumn(modifier = Modifier.width(100.dp).fillMaxHeight().background(Color.White)) {
                itemsIndexed(categories) { index, category ->
                    val isSelected = index == selectedIndex
                    Box(
                        modifier = Modifier.fillMaxWidth().height(60.dp)
                            .background(if (isSelected) Color(0xFFEAF1F8) else Color.White)
                            .clickable { viewModel.selectCategory(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Box(modifier = Modifier.align(Alignment.CenterStart).width(4.dp).height(24.dp)
                                .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)).background(Color(0xFF3B71FF)))
                        }
                        Text(
                            text = category.name,
                            fontSize = 15.sp,
                            color = if (isSelected) Color(0xFF1A1C1E) else Color(0xFF5A5C63),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // 鍙充晶鎸囨爣鍒楄〃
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
                                color = Color(0xFFF6F8FA),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = metric.name, fontSize = 15.sp, color = Color(0xFF1A1C1E))
                                    Icon(
                                        imageVector = if (metric.isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (metric.isSelected) Color(0xFF3B71FF) else Color(0xFFC4C8D4),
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

