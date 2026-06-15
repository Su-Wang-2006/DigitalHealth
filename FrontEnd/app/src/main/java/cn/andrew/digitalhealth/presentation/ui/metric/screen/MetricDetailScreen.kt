package cn.andrew.digitalhealth.presentation.ui.metric.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import cn.andrew.digitalhealth.presentation.model.MetricItemDto
import cn.andrew.digitalhealth.presentation.ui.theme.AccentBlue
import cn.andrew.digitalhealth.presentation.ui.theme.BrandBlueSoft
import cn.andrew.digitalhealth.presentation.ui.theme.BrandGreen
import cn.andrew.digitalhealth.presentation.ui.theme.DividerLight
import cn.andrew.digitalhealth.presentation.ui.theme.ErrorRed
import cn.andrew.digitalhealth.presentation.ui.theme.LightBlueSurface
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceCardSoft
import cn.andrew.digitalhealth.presentation.ui.theme.TextPrimary
import cn.andrew.digitalhealth.presentation.ui.theme.TextSoft
import cn.andrew.digitalhealth.presentation.ui.theme.ThemeBlueStrong
import cn.andrew.digitalhealth.presentation.viewmodel.MetricViewModel
import android.widget.Toast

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
    // 1. 获取后端全量数据
    val rawBackendData by viewModel.rawMetricsList.collectAsState()
    val isSubmittingManualMetric by viewModel.isSubmittingManualMetric.collectAsState()
    val manualMetricMessage by viewModel.manualMetricMessage.collectAsState()
    val context = LocalContext.current
    var showManualInputDialog by remember { mutableStateOf(false) }
    var manualValue by remember { mutableStateOf("") }
    var manualUnit by remember { mutableStateOf("") }
    var systolicValue by remember { mutableStateOf("") }
    var diastolicValue by remember { mutableStateOf("") }
    val isBloodPressure = metricTitle == "血压"

    LaunchedEffect(manualMetricMessage) {
        val message = manualMetricMessage ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        if (message == "录入成功") {
            showManualInputDialog = false
            manualValue = ""
            manualUnit = ""
            systolicValue = ""
            diastolicValue = ""
        }
        viewModel.consumeManualMetricMessage()
    }

    // 把后端数据转换为动态 UI 模型
    val parsedData = parseDataToDynamicUI(metricTitle, rawBackendData, primaryBlue, secondaryPurple)
    val chartLines = parsedData.lines
    val statusItems = parsedData.statusItems
    val records = parsedData.records
    val xLabels = parsedData.labels
    val hasMetricData = chartLines.isNotEmpty() || statusItems.isNotEmpty() || records.isNotEmpty()

    Scaffold(
        containerColor = Color.Transparent,
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            MetricDetailBackground()
            Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {

                // 1. 导航栏
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            metricTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            modifier = Modifier.offset(y = (-15).dp)
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { navController.popBackStack() },
                            modifier = Modifier.offset(y = (-16).dp)
                        ) {
                            Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "返回")
                        }
                    },
                    actions = {
                        Surface(
                            color = primaryBlue,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .offset(y = 15.dp)
                                .padding(end = 12.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { showManualInputDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "录入数据",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "录入数据",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 1.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 如果没有数据，给一个提示
                    if (!hasMetricData) {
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

            if (showManualInputDialog) {
                AlertDialog(
                    onDismissRequest = {
                        if (!isSubmittingManualMetric) {
                            showManualInputDialog = false
                        }
                    },
                    containerColor = Color.White,
                    shape = RoundedCornerShape(24.dp),
                    title = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = metricTitle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isBloodPressure) "完善收缩压与舒张压后即可保存" else "填写数值后会直接加入指标记录",
                                color = TextSoft,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        )
                        {
                            if (isBloodPressure) {
                                MetricInputField(
                                    value = systolicValue,
                                    onValueChange = { systolicValue = it },
                                    label = "收缩压",
                                    placeholder = "请输入收缩压",
                                    enabled = !isSubmittingManualMetric
                                )
                                MetricInputField(
                                    value = diastolicValue,
                                    onValueChange = { diastolicValue = it },
                                    label = "舒张压",
                                    placeholder = "请输入舒张压",
                                    enabled = !isSubmittingManualMetric
                                )
                                Text(
                                    text = "单位固定为 mmHg",
                                    modifier = Modifier.padding(start = 2.dp, top = 2.dp),
                                    fontSize = 12.sp,
                                    color = TextSoft,
                                    textAlign = TextAlign.Start
                                )
                            } else {
                                MetricInputField(
                                    value = manualValue,
                                    onValueChange = { manualValue = it },
                                    label = "数值",
                                    placeholder = "请输入数值",
                                    enabled = !isSubmittingManualMetric
                                )
                                MetricInputField(
                                    value = manualUnit,
                                    onValueChange = { manualUnit = it },
                                    label = "单位",
                                    placeholder = "可选，不填则沿用已有展示",
                                    enabled = !isSubmittingManualMetric
                                )
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(
                            colors = ButtonDefaults.textButtonColors(contentColor = TextSoft),
                            onClick = {
                                showManualInputDialog = false
                            },
                            enabled = !isSubmittingManualMetric
                        ) {
                            Text("取消")
                        }
                    },
                    confirmButton = {
                        val canSubmit = if (isBloodPressure) {
                            systolicValue.trim().isNotEmpty() &&
                                diastolicValue.trim().isNotEmpty() &&
                                !isSubmittingManualMetric
                        } else {
                            manualValue.trim().isNotEmpty() && !isSubmittingManualMetric
                        }
                        Surface(
                            color = if (canSubmit) primaryBlue else primaryBlue.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .clickable(
                                        enabled = canSubmit,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        if (isBloodPressure) {
                                            viewModel.addManualBloodPressure(
                                                systolicValue = systolicValue.trim(),
                                                diastolicValue = diastolicValue.trim()
                                            )
                                        } else {
                                            viewModel.addManualMetric(
                                                metricName = metricTitle,
                                                metricValue = manualValue.trim(),
                                                metricUnit = manualUnit.trim()
                                            )
                                        }
                                    }
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (isSubmittingManualMetric) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Text(
                                        text = "保存",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MetricInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    enabled: Boolean
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SurfaceCardSoft,
            unfocusedContainerColor = SurfaceCardSoft,
            disabledContainerColor = SurfaceCardSoft,
            focusedBorderColor = AccentBlue.copy(alpha = 0.55f),
            unfocusedBorderColor = LightBlueSurface,
            disabledBorderColor = LightBlueSurface,
            focusedLabelColor = AccentBlue,
            unfocusedLabelColor = TextSoft,
            focusedPlaceholderColor = TextSoft,
            unfocusedPlaceholderColor = TextSoft
        )
    )
}

// ================= UI 组件 =================

@Composable
private fun MetricDetailBackground() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F8FB))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(
                        ThemeBlueStrong.copy(alpha = 0.10f),
                        AccentBlue.copy(alpha = 0.07f),
                        BrandGreen.copy(alpha = 0.035f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.62f
                )
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.72f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.58f)
                    )
                )
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(
                        ThemeBlueStrong.copy(alpha = 0.08f),
                        BrandGreen.copy(alpha = 0.07f),
                        Color.Transparent
                    )
                ),
                size = Size(size.width, size.height * 0.28f)
            )

            val gridColor = AccentBlue.copy(alpha = 0.035f)
            val step = 42.dp.toPx()
            var x = 0f
            while (x <= size.width) {
                drawLine(
                    color = gridColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
                x += step
            }
            var y = 96.dp.toPx()
            while (y <= size.height) {
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
                y += step
            }

            val trendPath = Path().apply {
                moveTo(0f, size.height * 0.18f)
                cubicTo(
                    size.width * 0.28f,
                    size.height * 0.11f,
                    size.width * 0.42f,
                    size.height * 0.27f,
                    size.width * 0.62f,
                    size.height * 0.19f
                )
                cubicTo(
                    size.width * 0.78f,
                    size.height * 0.13f,
                    size.width * 0.86f,
                    size.height * 0.22f,
                    size.width,
                    size.height * 0.16f
                )
            }
            drawPath(
                path = trendPath,
                color = BrandGreen.copy(alpha = 0.10f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun MetricDetailPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.86f)),
        tonalElevation = 0.dp,
        shadowElevation = 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.98f),
                            Color(0xFFFAFCFF).copy(alpha = 0.96f)
                        )
                    )
                )
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
fun DynamicTrendChartCard(title: String, lines: List<ChartLineData>, xLabels: List<String>) {
    MetricDetailPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(lines.firstOrNull()?.color ?: AccentBlue, BrandGreen)
                            ),
                            RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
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

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFF8FBFF), Color.White)
                            )
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height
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

@Composable
fun DynamicStatusCard(title: String, statusItems: List<StatusItemData>, themeColor: Color) {
    MetricDetailPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(
                            Brush.linearGradient(listOf(themeColor, BrandGreen)),
                            RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text("${title}状况", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                statusItems.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, LightBlueSurface.copy(alpha = 0.72f)),
                        tonalElevation = 0.dp,
                        modifier = Modifier.weight(1f)
                    ) {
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

@Composable
fun DynamicRecordsSection(
    title: String,
    records: List<RecordItemData>,
    themeColor: Color
) {
    MetricDetailPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(
                            Brush.linearGradient(listOf(themeColor, BrandGreen)),
                            RoundedCornerShape(8.dp)
                        ),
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

@Composable
fun DynamicRecordCard(record: RecordItemData) {
    val abnormalColor = ErrorRed
    val normalColor = TextPrimary

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, LightBlueSurface.copy(alpha = 0.68f)),
        tonalElevation = 0.dp,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(record.date, fontSize = 14.sp, color = TextSoft)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
