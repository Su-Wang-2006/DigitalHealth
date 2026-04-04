package cn.andrew.digitalhealth.presentation.ui.archive.screen

import android.util.Log
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import cn.andrew.digitalhealth.core.network.NetworkConfig.BASE_URL
import cn.andrew.digitalhealth.presentation.model.ArchiveItem
import cn.andrew.digitalhealth.presentation.ui.theme.ArchiveDetailGradient
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceGray
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceCard
import cn.andrew.digitalhealth.presentation.ui.theme.TextMuted
import cn.andrew.digitalhealth.presentation.ui.theme.TextPrimary
import cn.andrew.digitalhealth.presentation.ui.theme.ThemeBlue
import cn.andrew.digitalhealth.presentation.ui.theme.DividerLight
import cn.andrew.digitalhealth.presentation.viewmodel.UploadViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.json.JSONArray
import org.json.JSONObject

private val MainBlue = ThemeBlue
private val UnselectedTabBg = SurfaceGray
private val SubTextColor = TextMuted
private val TitleTextColor = TextPrimary

// --- 斜切形状定义 ---
private const val SLANT_WIDTH_PX = 60f

val LeftTabShape = GenericShape { size, _ ->
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width - SLANT_WIDTH_PX, size.height)
    lineTo(0f, size.height)
    close()
}

val RightTabShape = GenericShape { size, _ ->
    moveTo(SLANT_WIDTH_PX, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
}

@Composable
fun AIReportDetailScreen(
    item: ArchiveItem,
    uploadViewModel: UploadViewModel,
    onBack: () -> Unit
) {
    val uploadUiState by uploadViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(item.id) {
        uploadViewModel.fetchReportDetail(item.id)
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    LaunchedEffect(item.filePath) {
        Log.d("PhotoDebug", "原始 filePath 字符串: ${item.filePath}")
    }

    // --- 图片预览相关状态 ---
    var showGallery by remember { mutableStateOf(false) }
    // 解析图片路径：假设多张图片以逗号分隔，并拼接成完整 URL
    val imageList = remember(item.filePath) {
        item.filePath?.split(",")?.map {
            val path = it.trim()
            if (path.startsWith("http")) path else "${BASE_URL}/storage/$path"
        } ?: emptyList()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(brush = Brush.verticalGradient(colors = ArchiveDetailGradient))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(56.dp),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp)
                ) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "返回", modifier = Modifier.size(20.dp))
                }
                Text(text = "报告详情", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TitleTextColor)
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 鎶ュ憡鍗＄墖 - 澧炲姞鐐瑰嚮鍥炶皟
                item {
                    ReportHeaderCard(item) {
                        if (imageList.isNotEmpty()) showGallery = true
                    }
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                    ) {
                        PerfectSlantTabs(selectedTab) { selectedTab = it }

                        when (selectedTab) {
                            0 -> BasicInfoContent(
                                structuredData = uploadUiState.structuredDataFormatted,
                                isLoading = uploadUiState.isAnalyzing
                            )
                            1 -> AIInterpretationContent(
                                aiSummary = uploadUiState.aiResult,
                                isLoading = uploadUiState.isAnalyzing
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(40.dp)) }
            }
        }

        // --- 全屏图片预览层 ---
        if (showGallery) {
            FullScreenImageGallery(
                imageUrls = imageList,
                onDismiss = { showGallery = false }
            )
        }
    }
}

@Composable
fun ReportHeaderCard(item: ArchiveItem, onImageClick: () -> Unit) {
    val firstImagePath = item.filePath?.split(",")?.firstOrNull()?.trim() ?: ""
    val imageUrl = if (firstImagePath.startsWith("http")) firstImagePath else "${BASE_URL}/storage/$firstImagePath"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = item.hospitalName ?: "未知医疗机构",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TitleTextColor
                )
                Text(text = item.reportType ?: "诊断报告", fontSize = 14.sp, color = MainBlue)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 点击图片触发预览
                AsyncImage(
                    model = imageUrl,
                    contentDescription = "病历图片",
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceCard)
                        .clickable { onImageClick() },
                    contentScale = ContentScale.Crop
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoLine("科室：", item.department ?: "未分类")
                    InfoLine("初步诊断：", item.diagnosis ?: "待分析")
                    InfoLine("上传时间：", item.uploadTime?.take(10) ?: "未知")
                }
            }
        }
    }
}

// ==================== 全屏图片预览组件 ====================

@Composable
fun FullScreenImageGallery(
    imageUrls: List<String>,
    initialIndex: Int = 0,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialIndex) { imageUrls.size }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .zIndex(100f)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            pageSpacing = 16.dp
        ) { page ->
            ZoomableImage(imageUrls[page])
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
            ) {
                Icon(Icons.Default.Close, contentDescription = "关闭", tint = Color.White)
            }

            if (imageUrls.size > 1) {
                Text(
                    text = "${pagerState.currentPage + 1} / ${imageUrls.size}",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(48.dp))
            }
        }
    }
}

@Composable
fun ZoomableImage(url: String) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    val state = rememberTransformableState { zoomChange, offsetChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offset += offsetChange
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 3f
                        }
                    }
                )
            }
            .transformable(state = state)
    ) {
        AsyncImage(
            model = url,
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                ),
            contentScale = ContentScale.Fit
        )
    }
}

// ==================== 斜切标签组件 ====================

@Composable
fun PerfectSlantTabs(selectedTab: Int, onTabSelected: (Int) -> Unit) {
    val density = LocalDensity.current
    val slantWidthDp = with(density) { SLANT_WIDTH_PX.toDp() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(UnselectedTabBg)
    ) {
        val halfWidth = maxWidth / 2
        val tabWidth = halfWidth + (slantWidthDp / 2)

        val isTab0 = selectedTab == 0
        Box(
            modifier = Modifier
                .width(tabWidth)
                .fillMaxHeight()
                .align(Alignment.CenterStart)
                .zIndex(if (isTab0) 1f else 0f)
                .clip(LeftTabShape)
                .background(if (isTab0) MainBlue else UnselectedTabBg)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onTabSelected(0) },
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.offset(x = -(slantWidthDp / 4))) {
                TabLabel("基本信息", isTab0)
            }
        }

        val isTab1 = selectedTab == 1
        Box(
            modifier = Modifier
                .width(tabWidth)
                .fillMaxHeight()
                .align(Alignment.CenterEnd)
                .zIndex(if (isTab1) 1f else 0f)
                .clip(RightTabShape)
                .background(if (isTab1) MainBlue else UnselectedTabBg)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onTabSelected(1) },
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.offset(x = slantWidthDp / 4)) {
                TabLabel("AI 解读", isTab1)
            }
        }
    }
}

@Composable
fun TabLabel(text: String, isSelected: Boolean) {
    Text(
        text = text,
        color = if (isSelected) Color.White else SubTextColor,
        fontSize = if (isSelected) 16.sp else 15.sp,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
    )
}

// ==================== 基本信息内容 ====================

@Composable
fun BasicInfoContent(
    structuredData: String?,
    isLoading: Boolean
) {
    Column(modifier = Modifier.padding(16.dp)) {
        if (isLoading) {
            Box(modifier = Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MainBlue)
            }
        } else if (structuredData.isNullOrEmpty()) {
            Text(text = "暂无结构化数据", fontSize = 14.sp, color = Color.Gray, modifier = Modifier.padding(vertical = 20.dp))
        } else {
            val sections = remember(structuredData) { parseStructuredDataToSections(structuredData) }
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                sections.forEach { section -> HierarchicalSection(section, isBasicInfo = true) }
            }
        }
    }
}

// ==================== AI 解读内容 ====================

@Composable
fun AIInterpretationContent(
    aiSummary: String?,
    isLoading: Boolean
) {
    Column(modifier = Modifier.padding(16.dp)) {
        if (isLoading) {
            Box(modifier = Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MainBlue)
            }
        } else if (aiSummary.isNullOrEmpty()) {
            Text(text = "暂无 AI 解读", fontSize = 14.sp, color = Color.Gray, modifier = Modifier.padding(vertical = 20.dp))
        } else {
            val sections = remember(aiSummary) { parseAiSummaryToHierarchicalSections(aiSummary) }
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                sections.forEach { section -> HierarchicalSection(section, isBasicInfo = false) }
            }
        }
    }
}

// ==================== 数据解析逻辑 (JSON -> HierarchicalSection) ====================

private fun parseStructuredDataToSections(jsonString: String): List<HierarchicalSection> {
    val result = mutableListOf<HierarchicalSection>()
    try {
        val json = JSONObject(jsonString)
        val keys = json.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = json.get(key)
            processJsonNode(key, value, 0, result)
        }
    } catch (e: Exception) {
        result.add(HierarchicalSection("原始数据", jsonString))
    }
    return result
}

private fun processJsonNode(key: String, value: Any?, level: Int, result: MutableList<HierarchicalSection>) {
    val title = key.replace("_", " ")
    when (value) {
        is JSONObject -> {
            val children = mutableListOf<HierarchicalSection>()
            val keys = value.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                processJsonNode(k, value.get(k), level + 1, children)
            }
            result.add(HierarchicalSection(title = title, children = children, level = level))
        }
        is JSONArray -> {
            val children = mutableListOf<HierarchicalSection>()
            for (i in 0 until value.length()) {
                val item = value.opt(i)
                if (item is JSONObject) {
                    val itemKeys = item.keys()
                    while (itemKeys.hasNext()) {
                        val ik = itemKeys.next()
                        processJsonNode(ik, item.get(ik), level + 1, children)
                    }
                } else {
                    children.add(HierarchicalSection(title = "条目", content = item.toString(), level = level + 1))
                }
            }
            result.add(HierarchicalSection(title = title, children = children, level = level))
        }
        else -> {
            val strValue = value?.toString() ?: ""
            if (strValue != "null" && strValue.isNotEmpty()) {
                result.add(HierarchicalSection(title = title, content = strValue, level = level))
            }
        }
    }
}

private fun parseAiSummaryToHierarchicalSections(jsonString: String): List<HierarchicalSection> {
    val result = mutableListOf<HierarchicalSection>()
    try {
        val json = JSONObject(jsonString)
        val outerKeys = json.keys()
        while (outerKeys.hasNext()) {
            val outerKey = outerKeys.next()
            val outerValue = json.get(outerKey)
            if (outerValue is JSONObject) {
                val innerKeys = outerValue.keys()
                while (innerKeys.hasNext()) {
                    val ik = innerKeys.next()
                    processJsonNode(ik, outerValue.get(ik), 0, result)
                }
            } else {
                processJsonNode(outerKey, outerValue, 0, result)
            }
        }
    } catch (e: Exception) {}
    return result
}

// ==================== 通用 UI 组件 ====================

data class HierarchicalSection(
    val title: String,
    val content: String? = null,
    val children: List<HierarchicalSection> = emptyList(),
    val level: Int = 0
)

@Composable
fun HierarchicalSection(section: HierarchicalSection, isBasicInfo: Boolean) {
    Column {
        if (section.level == 0) {
            InfoSectionHeader(section.title)
        } else if (section.content != null) {
            InfoEntry(section.title, section.content)
        } else {
            Text(
                text = section.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = TitleTextColor,
                modifier = Modifier.padding(start = (section.level * 8).dp, top = 8.dp, bottom = 4.dp)
            )
        }

        section.children.forEach { child -> HierarchicalSection(child, isBasicInfo) }

        if (section.level == 0 && section.children.isNotEmpty()) {
            HorizontalDivider(thickness = 0.5.dp, color = DividerLight, modifier = Modifier.padding(vertical = 8.dp))
        }
    }
}

@Composable
fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(text = label, fontSize = 13.sp, color = SubTextColor)
        Text(text = value, fontSize = 13.sp, color = TitleTextColor, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun InfoEntry(label: String, value: String) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, fontSize = 15.sp, color = SubTextColor, modifier = Modifier.weight(1f))
            Text(text = value, fontSize = 15.sp, color = TitleTextColor)
        }
        HorizontalDivider(thickness = 0.5.dp, color = DividerLight)
    }
}

@Composable
fun InfoSectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = TitleTextColor,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

