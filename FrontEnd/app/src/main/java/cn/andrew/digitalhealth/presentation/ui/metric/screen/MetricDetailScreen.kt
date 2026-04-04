package cn.andrew.digitalhealth.presentation.ui.metric.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import cn.andrew.digitalhealth.presentation.model.MetricItemDto
import cn.andrew.digitalhealth.presentation.ui.theme.AccentBlue
import cn.andrew.digitalhealth.presentation.ui.theme.BrandBlueSoft
import cn.andrew.digitalhealth.presentation.ui.theme.DividerLight
import cn.andrew.digitalhealth.presentation.ui.theme.ErrorRed
import cn.andrew.digitalhealth.presentation.ui.theme.MetricDetailGradient
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceCard
import cn.andrew.digitalhealth.presentation.ui.theme.TextPrimary
import cn.andrew.digitalhealth.presentation.ui.theme.TextSoft
import cn.andrew.digitalhealth.presentation.viewmodel.MetricViewModel
import android.graphics.Paint

// === 动态 UI 所需的数据结构 ===
data class ChartLineData(val name: String, val color: Color, val values: List<Float>)
data class StatusItemData(val name: String, val value: String, val unit: String)
data class RecordItemData(val date: String, val values: List<Pair<String, String>>, val source: String = "报告", val isAbnormal: Boolean = false)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetricDetailScreen(
    navController: NavController,
    viewModel: MetricViewModel,
    metricTitle: String
) {
    // 颜色定义
    val primaryBlue = AccentBlue
    val secondaryPurple = BrandBlueSoft
    val textPrimary = TextPrimary

    // 渐变背景
    val backgroundBrush = Brush.verticalGradient(
        colors = MetricDetailGradient,
        startY = 0f, endY = 1000f
    )

    // 1. 获取后端全量数据
    val rawBackendData by viewModel.rawMetricsList.collectAsState()

    // 把后端数据转换为动态 UI 模型
    val parsedData = parseDataToDynamicUI(metricTitle, rawBackendData, primaryBlue, secondaryPurple)
    val chartLines = parsedData.lines
    val statusItems = parsedData.statusItems
    val records = parsedData.records
    val xLabels = parsedData.labels

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { /* 录入数据逻辑 */ },
                containerColor = primaryBlue,
                contentColor = Color.White,
                shape = CircleShape,
                icon = { Icon(Icons.Rounded.Edit, contentDescription = "录入") },
                text = { Text("录入数据", fontWeight = FontWeight.Bold) }
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().background(backgroundBrush)) {
            Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {

                // 1. 导航栏
                CenterAlignedTopAppBar(
                    title = { Text(metricTitle, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "返回")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 2. 时间筛选
                    item { TimeFilterTabs() }

                    // 如果没有数据，给一个提示
                    if (rawBackendData.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                                Text("暂无指标数据", color = Color.Gray)
                            }
                        }
                    } else {
                        // 3. 动态图表卡片
                        if (chartLines.isNotEmpty()) {
                            item { DynamicTrendChartCard(metricTitle, chartLines, xLabels) }
                        }

                        // 4. 动态状态卡片
                        if (statusItems.isNotEmpty()) {
                            item { DynamicStatusCard(metricTitle, statusItems, primaryBlue) }
                        }

                        // 5. 动态记录列表
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.height(0.dp)
                            ) {
                                Box(modifier = Modifier.size(28.dp).background(primaryBlue, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.AutoMirrored.Rounded.List, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("指标记录", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                            }
                        }

                        item {
                            DynamicRecordsSection(
                                title = "指标记录",
                                records = records,
                                themeColor = primaryBlue
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }
}

// ================= UI 组件 =================

@Composable
fun DynamicTrendChartCard(title: String, lines: List<ChartLineData>, xLabels: List<String>) {
    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(28.dp).background(lines.firstOrNull()?.color ?: AccentBlue, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ShowChart, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text("${title}趋势图", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(24.dp))

            val allValues = lines.flatMap { it.values }
            val maxVal = (allValues.maxOrNull() ?: 100f) * 1.1f
            val minVal = (allValues.minOrNull() ?: 0f) * 0.9f
            val range = if (maxVal == minVal) 10f else maxVal - minVal

            val chartHeight = 200.dp
            val gridLines = 5

            Row(modifier = Modifier.fillMaxWidth().height(chartHeight)) {
                // Y 轴标签基于数据范围生成
                Column(
                    modifier = Modifier.width(48.dp).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    for (i in 0..gridLines) {
                        val v = maxVal - (range * i / gridLines)
                        Text(
                            text = String.format("%.0f", v),
                            fontSize = 10.sp,
                            color = TextSoft
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height
                    val textPaint = Paint().apply {
                        color = android.graphics.Color.parseColor("#1A1C1E")
                        textSize = 24f
                        isAntiAlias = true
                    }

                    for (i in 0..gridLines) {
                        val y = height - (i * (height / gridLines.toFloat()))
                        drawLine(color = DividerLight, start = Offset(0f, y), end = Offset(width, y), strokeWidth = 2f)
                    }

                    lines.forEach { line ->
                        val data = line.values
                        if (data.isEmpty()) return@forEach

                        val xStep = if (data.size > 1) width / (data.size - 1) else width / 2f
                        val path = Path()
                        var prevX = 0f
                        var prevY = height - ((data[0] - minVal) / range * height)

                        if (data.size == 1) {
                            drawCircle(color = line.color, radius = 8f, center = Offset(width / 2f, prevY))
                        } else {
                            path.moveTo(prevX, prevY)
                            for (i in 1 until data.size) {
                                val x = i * xStep
                                val y = height - ((data[i] - minVal) / range * height)
                                path.cubicTo(prevX + (x - prevX) / 2f, prevY, prevX + (x - prevX) / 2f, y, x, y)
                                prevX = x
                                prevY = y
                            }
                            drawPath(path = path, color = line.color, style = Stroke(width = 6f, cap = StrokeCap.Round))

                            for (i in data.indices) {
                                val x = i * xStep
                                val y = height - ((data[i] - minVal) / range * height)
                                drawCircle(color = Color.White, radius = 8f, center = Offset(x, y))
                                drawCircle(color = line.color, radius = 6f, center = Offset(x, y))
                                val label = data[i].toInt().toString()
                                drawContext.canvas.nativeCanvas.drawText(label, x + 6f, y - 10f, textPaint)
                            }
                        }
                    }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                lines.forEach { line ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Box(modifier = Modifier.size(8.dp).background(line.color, CircleShape))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(line.name, fontSize = 12.sp, color = TextSoft)
                    }
                }
            }
        }
    }
}

@Composable
fun DynamicStatusCard(title: String, statusItems: List<StatusItemData>, themeColor: Color) {
    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(28.dp).background(themeColor, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text("${title}状况", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                statusItems.forEach { item ->
                    Surface(shape = RoundedCornerShape(12.dp), color = SurfaceCard, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(item.name, fontSize = 14.sp, color = TextPrimary)
                                Text(item.unit, fontSize = 10.sp, color = TextSoft, modifier = Modifier.padding(start = 2.dp, bottom = 2.dp))
                            }
                            Text(item.value, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DynamicRecordsSection(
    title: String,
    records: List<RecordItemData>,
    themeColor: Color
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(themeColor, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.List, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                records.forEach { record ->
                    DynamicRecordCard(record)
                }
            }
        }
    }
}

@Composable
fun DynamicRecordCard(record: RecordItemData) {
    val abnormalColor = ErrorRed
    val normalColor = TextPrimary

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(record.date, fontSize = 14.sp, color = TextSoft)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                record.values.forEach { (name, value) ->
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("$name: ", fontSize = 16.sp, color = TextPrimary)
                        Text(value, fontSize = 18.sp, color = if (record.isAbnormal) abnormalColor else normalColor, fontWeight = if (record.isAbnormal) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("数据来源: ${record.source}", fontSize = 12.sp, color = TextSoft)
            }
        }
    }
}

@Composable
fun TimeFilterTabs() {
    val tabs = listOf("6个月", "1年", "2年", "自定义")
    var selectedIndex by remember { mutableStateOf(0) }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Surface(shape = CircleShape, color = Color.White) {
            Row(modifier = Modifier.padding(4.dp)) {
                tabs.forEachIndexed { index, title ->
                    val isSelected = index == selectedIndex
                    Box(modifier = Modifier.clip(CircleShape).background(if (isSelected) AccentBlue else Color.Transparent).clickable { selectedIndex = index }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(title, color = if (isSelected) Color.White else TextSoft, fontSize = 14.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
    }
}

// ================= 后端数据解析逻辑 =================

data class ParsedUIResult(
    val lines: List<ChartLineData>,
    val statusItems: List<StatusItemData>,
    val records: List<RecordItemData>,
    val labels: List<String>
)

fun parseDataToDynamicUI(
    title: String,
    rawBackendData: List<MetricItemDto>,
    color1: Color, color2: Color
): ParsedUIResult {
    val lines = mutableListOf<ChartLineData>()
    val statusItems = mutableListOf<StatusItemData>()
    val records = mutableListOf<RecordItemData>()
    val bloodPressureRecords = linkedMapOf<String, MutableMap<String, String>>()

    val targetMetrics = if (title == "血压") listOf("收缩压", "舒张压") else listOf(title)

    targetMetrics.forEachIndexed { index, metricName ->
        val backendItem = rawBackendData.find { it.metricName == metricName }
        if (backendItem != null && !backendItem.values.isNullOrEmpty()) {
            val color = if (index == 0) color1 else color2

            val floatValues = backendItem.values.mapNotNull { it.value?.toFloatOrNull() }.reversed()
            lines.add(ChartLineData(metricName, color, floatValues))

            val latestVal = backendItem.values.firstOrNull()?.value ?: "--"
            statusItems.add(StatusItemData(metricName, latestVal, backendItem.unit ?: ""))

            backendItem.values.forEach { dto ->
                val timeStr = dto.time ?: "未知日期"
                val valStr = dto.value ?: "--"
                if (title == "血压") {
                    val source = "报告"
                    val key = "${timeStr}|${source}"
                    val mergedValues = bloodPressureRecords.getOrPut(key) {
                        linkedMapOf(
                            "收缩压" to "-",
                            "舒张压" to "-"
                        )
                    }
                    mergedValues[metricName] = valStr
                } else {
                    records.add(
                        RecordItemData(
                            date = timeStr.take(10),
                            values = listOf(metricName to valStr),
                            source = "报告",
                            isAbnormal = false
                        )
                    )
                }
            }
        }
    }

    if (title == "血压") {
        bloodPressureRecords.forEach { (key, valuesMap) ->
            val parts = key.split("|", limit = 2)
            val timeStr = parts.getOrElse(0) { "未知日期" }
            val source = parts.getOrElse(1) { "报告" }
            records.add(
                RecordItemData(
                    date = timeStr.take(10),
                    values = listOf(
                        "收缩压" to (valuesMap["收缩压"] ?: "-"),
                        "舒张压" to (valuesMap["舒张压"] ?: "-")
                    ),
                    source = source,
                    isAbnormal = false
                )
            )
        }
    }

    val sortedRecords = records.sortedByDescending { it.date }

    val labels = List(lines.firstOrNull()?.values?.size ?: 0) { "M${it + 1}" }

    return ParsedUIResult(lines, statusItems, sortedRecords, labels)
}





