package cn.andrew.digitalhealth.presentation.ui.archive.screen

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val MainBlue = ThemeBlue
private val UnselectedTabBg = SurfaceGray
private val SubTextColor = TextMuted
private val TitleTextColor = TextPrimary
private const val MIN_SECTION_LOADING_MS = 1000L
private const val PARSED_SECTION_CACHE_LIMIT = 24
private val SectionLoadingMinHeight = 400.dp

private data class AiRenderConfig(
    val collapseSingleValueTitles: Set<String> = emptySet(),
    val listStyleRootTitles: Set<String> = emptySet(),
    val listStylePathSuffixes: Set<List<String>> = emptySet(),
    val disableUnifiedNestedPathSuffixes: Set<List<String>> = emptySet(),
    val compactInfoBlockPathSuffixes: Set<List<String>> = emptySet()
)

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

private object ParsedSectionCache {
    private val cache = object : LinkedHashMap<String, List<HierarchicalSection>>(PARSED_SECTION_CACHE_LIMIT, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<HierarchicalSection>>): Boolean {
            return size > PARSED_SECTION_CACHE_LIMIT
        }
    }

    @Synchronized
    fun get(key: String): List<HierarchicalSection>? = cache[key]

    @Synchronized
    fun put(key: String, value: List<HierarchicalSection>) {
        cache[key] = value
    }
}

@Composable
fun AIReportDetailScreen(
    item: ArchiveItem,
    uploadViewModel: UploadViewModel,
    onBack: () -> Unit
) {
    val uploadUiState by uploadViewModel.uiState.collectAsStateWithLifecycle()
    val detailItem = uploadUiState.selectedArchiveItem?.takeIf { it.id == item.id } ?: item
    var isContentReady by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(item.id) {
        uploadViewModel.observeReportDetail(item.id)
        delay(16L)
        isContentReady = true
    }

    DisposableEffect(item.id) {
        onDispose {
            uploadViewModel.stopObservingReportDetail()
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    // --- 图片预览相关状态 ---
    var showGallery by remember { mutableStateOf(false) }
    // 解析图片路径：假设多张图片以逗号分隔，并拼接成完整 URL
    val imageList = remember(detailItem.filePath) {
        detailItem.filePath?.split(",")?.map {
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

            if (isContentReady) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        ReportHeaderCard(detailItem) {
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
                                    isLoading = !detailItem.structuredReady,
                                    loadingText = detailItem.basicInfoLoadingText()
                                )
                                1 -> AIInterpretationContent(
                                    aiSummary = uploadUiState.aiResult,
                                    reportType = detailItem.reportType,
                                    isLoading = !detailItem.aiSummaryReady,
                                    loadingText = detailItem.aiSummaryLoadingText()
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = MainBlue,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "解读加载中",
                            fontSize = 14.sp,
                            color = SubTextColor
                        )
                    }
                }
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
    val context = LocalContext.current
    val firstImagePath = item.filePath?.split(",")?.firstOrNull()?.trim() ?: ""
    val imageUrl = if (firstImagePath.startsWith("http")) firstImagePath else "${BASE_URL}/storage/$firstImagePath"
    val reportTypeText = remember(item.reportType) { item.reportType.orEmpty().ifBlank { "报告" } }
    val titleText = remember(item.hospitalName, item.reportType) {
        item.hospitalName?.trim()?.takeIf { it.isNotEmpty() } ?: "未知医院${reportTypeText}"
    }
    val departmentText = remember(item.department) { item.department.orEmpty().ifBlank { "未分类" } }
    val diagnosisText = remember(item.diagnosis) { item.compactDiagnosisForHeader() }
    val previewModel = remember(imageUrl) {
        ImageRequest.Builder(context)
            .data(imageUrl)
            .size(160)
            .crossfade(false)
            .build()
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = titleText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TitleTextColor,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MainBlue.copy(alpha = 0.08f)
                ) {
                    Text(
                        text = reportTypeText,
                        fontSize = 11.sp,
                        color = MainBlue,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 点击图片触发预览
                AsyncImage(
                    model = previewModel,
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
                    InfoLine("就诊科室：", departmentText)
                    InfoLine("初步诊断：", diagnosisText)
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
            .background(Color(0xFF06080D))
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
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.40f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
            ) {
                Icon(Icons.Default.Close, contentDescription = "关闭", tint = Color.White)
            }

            if (imageUrls.size > 1) {
                Text(
                    text = "${pagerState.currentPage + 1} / ${imageUrls.size}",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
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
        if (scale > 1f) {
            offset += offsetChange
        } else {
            offset = Offset.Zero
        }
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
            .transformable(
                state = state,
                enabled = scale > 1f
            )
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
    isLoading: Boolean,
    loadingText: String
) {
    Column(modifier = Modifier.padding(16.dp)) {
        if (isLoading) {
            ReportSectionLoading(
                title = "报告内容提取中..."
            )
        } else if (structuredData.isNullOrEmpty()) {
            Text(text = "暂无结构化数据", fontSize = 14.sp, color = Color.Gray, modifier = Modifier.padding(vertical = 20.dp))
        } else {
            val sections by rememberParsedSections(
                cacheKey = "basic:$structuredData",
                rawText = structuredData,
                parser = ::parseStructuredDataToSections
            )
            if (sections == null) {
                InlineSectionLoading(text = "内容加载中")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    sections.orEmpty().forEach { section -> HierarchicalSection(section, isBasicInfo = true) }
                }
            }
        }
    }
}

// ==================== AI 解读内容 ====================

@Composable
fun AIInterpretationContent(
    aiSummary: String?,
    reportType: String?,
    isLoading: Boolean,
    loadingText: String
) {
    Column(modifier = Modifier.padding(16.dp)) {
        if (isLoading) {
            ReportSectionLoading(
                title = "AI 解读进行中..."
            )
        } else if (aiSummary.isNullOrEmpty()) {
            Text(text = "暂无 AI 解读", fontSize = 14.sp, color = Color.Gray, modifier = Modifier.padding(vertical = 20.dp))
        } else {
            val sections by rememberParsedSections(
                cacheKey = "ai:$aiSummary",
                rawText = aiSummary,
                parser = ::parseAiSummaryToHierarchicalSections
            )
            if (sections == null) {
                InlineSectionLoading(text = "内容加载中")
            } else {
                val renderConfig = remember(reportType) { aiRenderConfigFor(reportType) }
                val normalizedSections = remember(sections, renderConfig) {
                    normalizeAiSections(sections.orEmpty(), renderConfig)
                }
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    normalizedSections.forEach { section ->
                        HierarchicalSection(
                            section = section,
                            isBasicInfo = false,
                            renderConfig = renderConfig
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberParsedSections(
    cacheKey: String,
    rawText: String,
    parser: (String) -> List<HierarchicalSection>
): State<List<HierarchicalSection>?> {
    val cachedSections = remember(cacheKey) { ParsedSectionCache.get(cacheKey) }
    return produceState<List<HierarchicalSection>?>(initialValue = cachedSections, cacheKey, rawText) {
        if (cachedSections != null) {
            value = cachedSections
            return@produceState
        }
        val startedAt = System.currentTimeMillis()
        val parsedSections = withContext(Dispatchers.Default) {
            parser(rawText)
        }
        val remaining = MIN_SECTION_LOADING_MS - (System.currentTimeMillis() - startedAt)
        if (remaining > 0) {
            delay(remaining)
        }
        ParsedSectionCache.put(cacheKey, parsedSections)
        value = parsedSections
    }
}

@Composable
private fun InlineSectionLoading(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SectionLoadingMinHeight)
            .padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = MainBlue,
            strokeWidth = 2.5.dp,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = SubTextColor
        )
    }
}

@Composable
private fun ReportSectionLoading(
    title: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SectionLoadingMinHeight),
        shape = RoundedCornerShape(14.dp),
        color = MainBlue.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, MainBlue.copy(alpha = 0.10f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .offset(y = (-8).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(
                color = MainBlue,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = SubTextColor
            )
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
        jsonString.normalizedDisplayText()?.let {
            result.add(HierarchicalSection("原始数据", it))
        }
    }
    return result
}

private fun processJsonNode(key: String, value: Any?, level: Int, result: MutableList<HierarchicalSection>) {
    val title = key.normalizedSectionTitle() ?: return
    when (value) {
        is JSONObject -> {
            val children = mutableListOf<HierarchicalSection>()
            val keys = value.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                processJsonNode(k, value.get(k), level + 1, children)
            }
            if (children.isNotEmpty()) {
                result.add(HierarchicalSection(title = title, children = children, level = level))
            }
        }
        is JSONArray -> {
            val children = mutableListOf<HierarchicalSection>()
            for (i in 0 until value.length()) {
                val item = value.opt(i)
                if (item is JSONObject) {
                    val itemChildren = mutableListOf<HierarchicalSection>()
                    val itemKeys = item.keys()
                    while (itemKeys.hasNext()) {
                        val ik = itemKeys.next()
                        processJsonNode(ik, item.get(ik), level + 1, itemChildren)
                    }
                    if (itemChildren.isNotEmpty()) {
                        children.add(
                            HierarchicalSection(
                                title = "",
                                children = itemChildren,
                                level = level + 1,
                                isArrayItem = true
                            )
                        )
                    }
                } else {
                    item?.toString()?.normalizedDisplayText()?.let { text ->
                        children.add(
                            HierarchicalSection(
                                title = "",
                                content = text,
                                level = level + 1,
                                isArrayItem = true
                            )
                        )
                    }
                }
            }
            if (children.isNotEmpty()) {
                result.add(HierarchicalSection(title = title, children = children, level = level))
            }
        }
        else -> {
            value?.toString()?.normalizedDisplayText()?.let { text ->
                result.add(HierarchicalSection(title = title, content = text, level = level))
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

private fun String.normalizedSectionTitle(): String? {
    val normalized = replace("_", " ").trim()
    return normalized.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
}

private fun String.normalizedDisplayText(): String? {
    val normalized = trim()
    return normalized.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
}

// ==================== 通用 UI 组件 ====================

data class HierarchicalSection(
    val title: String,
    val content: String? = null,
    val children: List<HierarchicalSection> = emptyList(),
    val level: Int = 0,
    val isArrayItem: Boolean = false
)

@Composable
private fun HierarchicalSection(
    section: HierarchicalSection,
    isBasicInfo: Boolean,
    preferListStyle: Boolean = false,
    forceNestedStyle: Boolean = false,
    renderConfig: AiRenderConfig = AiRenderConfig(),
    ancestorTitles: List<String> = emptyList()
) {
    val currentPath = if (section.title.isBlank()) ancestorTitles else ancestorTitles + section.title
    val useListStyle = preferListStyle || renderConfig.shouldUseListStyle(currentPath)

    when {
        section.level == 0 -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFFAFCFF),
                border = BorderStroke(1.dp, MainBlue.copy(alpha = 0.08f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InfoSectionHeader(section.title)
                    if (section.content != null) {
                        SectionPrimaryText(
                            text = section.content,
                            preferListStyle = useListStyle
                        )
                    }
                    if (section.children.isNotEmpty()) {
                        SectionChildren(
                            section = section,
                            isBasicInfo = isBasicInfo,
                            preferListStyle = useListStyle,
                            renderConfig = renderConfig,
                            ancestorTitles = currentPath
                        )
                    }
                }
            }
        }
        !isBasicInfo &&
            renderConfig.shouldUseCompactInfoBlock(currentPath) &&
            section.children.isNotEmpty() -> {
            CompactInfoBlock(section = section)
        }
        section.content != null && !forceNestedStyle -> {
            if (useListStyle) {
                AdviceListItem(
                    text = buildListText(section.title, section.content)
                )
            } else {
                InfoEntry(label = section.title, value = section.content)
            }
        }
        else -> {
            NestedSectionCard(
                section = section,
                isBasicInfo = isBasicInfo,
                preferListStyle = useListStyle,
                renderConfig = renderConfig,
                ancestorTitles = currentPath
            )
        }
    }
}

@Composable
private fun CompactInfoBlock(section: HierarchicalSection) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        section.children.forEachIndexed { index, child ->
            InfoEntry(
                label = child.title,
                value = child.content.orEmpty()
            )
        }
    }
}

@Composable
private fun NestedSectionCard(
    section: HierarchicalSection,
    isBasicInfo: Boolean,
    preferListStyle: Boolean,
    renderConfig: AiRenderConfig,
    ancestorTitles: List<String>
) {
    val shape = when {
        isBasicInfo -> RoundedCornerShape(14.dp)
        section.level == 1 -> RoundedCornerShape(14.dp)
        else -> RoundedCornerShape(12.dp)
    }
    val containerColor = when {
        section.isArrayItem -> MainBlue.copy(alpha = 0.045f)
        isBasicInfo -> Color.White
        section.level == 1 -> Color(0xFFFFFFFF)
        else -> Color(0xFFF8FAFD)
    }
    val borderColor = when {
        section.isArrayItem -> MainBlue.copy(alpha = 0.08f)
        isBasicInfo -> DividerLight.copy(alpha = 0.7f)
        section.level == 1 -> MainBlue.copy(alpha = 0.08f)
        else -> DividerLight.copy(alpha = 0.55f)
    }
    val titleFontSize = when {
        isBasicInfo -> 14.sp
        section.level == 1 -> 15.sp
        else -> 14.sp
    }
    val titleWeight = if (!isBasicInfo && section.level == 1) FontWeight.Bold else FontWeight.SemiBold

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (!isBasicInfo && section.level == 1) 15.dp else 14.dp,
                vertical = if (!isBasicInfo && section.level == 1) 13.dp else 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (!isBasicInfo && section.level == 1) 12.dp else 10.dp)
        ) {
            if (section.title.isNotBlank()) {
                if (!isBasicInfo && section.level == 1 && !preferListStyle) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(MainBlue.copy(alpha = 0.85f))
                        )
                        Text(
                            text = section.title,
                            fontSize = titleFontSize,
                            fontWeight = titleWeight,
                            color = TitleTextColor
                        )
                    }
                } else {
                    Text(
                        text = section.title,
                        fontSize = titleFontSize,
                        fontWeight = titleWeight,
                        color = TitleTextColor
                    )
                }
            }
            if (section.content != null) {
                SectionPrimaryText(
                    text = if (preferListStyle) buildListText("", section.content) else section.content,
                    preferListStyle = preferListStyle
                )
            }
            if (section.children.isNotEmpty()) {
                SectionChildren(
                    section = section,
                    isBasicInfo = isBasicInfo,
                    preferListStyle = preferListStyle,
                    renderConfig = renderConfig,
                    ancestorTitles = ancestorTitles
                )
            }
        }
    }
}

@Composable
private fun SectionChildren(
    section: HierarchicalSection,
    isBasicInfo: Boolean,
    preferListStyle: Boolean,
    renderConfig: AiRenderConfig,
    ancestorTitles: List<String>
) {
    val currentPath = if (section.title.isBlank()) ancestorTitles else ancestorTitles + section.title
    val unifiedNestedDisabled = renderConfig.disableUnifiedNestedPathSuffixes.any { suffix ->
        currentPath.map { it.replace(" ", "") }.takeLast(suffix.size) == suffix
    }
    val useUnifiedNestedStyle = !isBasicInfo &&
        !unifiedNestedDisabled &&
        section.children.any { it.children.isNotEmpty() }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        section.children.forEachIndexed { index, child ->
            HierarchicalSection(
                section = child,
                isBasicInfo = isBasicInfo,
                preferListStyle = preferListStyle,
                forceNestedStyle = useUnifiedNestedStyle,
                renderConfig = renderConfig,
                ancestorTitles = ancestorTitles
            )
            if (index < section.children.lastIndex) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = if (child.isArrayItem) MainBlue.copy(alpha = 0.10f) else DividerLight,
                    modifier = Modifier.padding(vertical = if (child.isArrayItem) 12.dp else 4.dp)
                )
            }
        }
    }
}

@Composable
private fun AdviceListItem(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .size(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MainBlue.copy(alpha = 0.75f))
        )
        Text(
            text = text,
            fontSize = 15.sp,
            color = TitleTextColor,
            lineHeight = 22.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SectionPrimaryText(
    text: String,
    preferListStyle: Boolean
) {
    if (preferListStyle) {
        AdviceListItem(text = text)
        return
    }

    Text(
        text = text,
        fontSize = 15.sp,
        color = TitleTextColor,
        lineHeight = 24.sp
    )
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(text = label, fontSize = 13.sp, color = SubTextColor)
        Text(text = value, fontSize = 13.sp, color = TitleTextColor, fontWeight = FontWeight.Medium)
    }
}

private fun ArchiveItem.compactDiagnosisForHeader(): String {
    val raw = diagnosis.orEmpty()
        .replace("\n", " ")
        .replace("\r", " ")
        .replace("初步诊断", "")
        .replace("诊断", "")
        .replace("：", " ")
        .replace(":", " ")
        .trim()

    if (raw.isBlank()) return "待分析"

    return raw
        .split("，", ",", "；", ";", "。", "、", "/", "|")
        .map { it.trim() }
        .firstOrNull { it.isNotBlank() }
        .orEmpty()
        .take(12)
        .ifBlank { "待分析" }
}

@Composable
private fun InfoEntry(label: String, value: String) {
    if (label.isBlank()) {
        AdviceListItem(text = value)
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MainBlue.copy(alpha = 0.06f)
        ) {
            Box(
                modifier = Modifier
                    .width(92.dp)
                    .height(34.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    color = MainBlue.copy(alpha = 0.85f),
                    fontWeight = FontWeight.Medium
                )
            }
        }
        Text(
            text = value,
            fontSize = 15.sp,
            color = TitleTextColor,
            lineHeight = 22.sp,
            modifier = Modifier
                .weight(1f)
        )
    }
}

@Composable
private fun InfoSectionHeader(title: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = 18.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MainBlue.copy(alpha = 0.85f))
        )
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TitleTextColor
        )
    }
}

private fun AiRenderConfig.shouldUseListStyle(path: List<String>): Boolean {
    val normalizedPath = path.map { it.replace(" ", "") }
    return normalizedPath.firstOrNull() in listStyleRootTitles ||
        listStylePathSuffixes.any { suffix -> normalizedPath.takeLast(suffix.size) == suffix }
}

private fun AiRenderConfig.shouldUseCompactInfoBlock(path: List<String>): Boolean {
    val normalizedPath = path.map { it.replace(" ", "") }
    return compactInfoBlockPathSuffixes.any { suffix ->
        normalizedPath.takeLast(suffix.size) == suffix
    }
}

private fun buildListText(label: String, value: String): String {
    return if (label.isBlank()) value else "$label：$value"
}

private fun aiRenderConfigFor(reportType: String?): AiRenderConfig {
    val normalizedType = reportType?.replace(" ", "")?.trim().orEmpty()
    return when {
        normalizedType.contains("处方") -> AiRenderConfig(
            collapseSingleValueTitles = setOf("诊断概述"),
            listStyleRootTitles = setOf("健康建议")
        )
        normalizedType.contains("体检") -> AiRenderConfig(
            collapseSingleValueTitles = setOf("概述"),
            listStyleRootTitles = setOf("健康建议"),
            listStylePathSuffixes = setOf(
                listOf("病情推断", "分析概述"),
                listOf("病情推断", "疾病概述")
            ),
            disableUnifiedNestedPathSuffixes = setOf(
                listOf("病情推断")
            )
        )
        normalizedType.contains("儿童保健") -> AiRenderConfig(
            collapseSingleValueTitles = setOf("概述"),
            listStyleRootTitles = setOf("健康建议", "异常项目解读")
        )
        normalizedType.contains("门诊") -> AiRenderConfig(
            collapseSingleValueTitles = emptySet(),
            listStyleRootTitles = setOf("概述", "健康建议", "治疗方案")
        )
        normalizedType.contains("出院") -> AiRenderConfig(
            collapseSingleValueTitles = setOf("健康评估"),
            listStyleRootTitles = setOf("概述", "健康建议")
        )
        normalizedType.contains("检查") -> AiRenderConfig(
            collapseSingleValueTitles = setOf("概述"),
            listStyleRootTitles = setOf("健康建议"),
            listStylePathSuffixes = setOf(listOf("专业名词解释", "解释内容"))
        )
        normalizedType.contains("检验") -> AiRenderConfig(
            collapseSingleValueTitles = setOf("概述"),
            listStyleRootTitles = setOf("医疗建议"),
            listStylePathSuffixes = setOf(
                listOf("病情联合诊断", "分析概述"),
                listOf("病情联合诊断", "疾病概述")
            ),
            disableUnifiedNestedPathSuffixes = setOf(
                listOf("异常指标解读"),
                listOf("病情联合诊断")
            ),
            compactInfoBlockPathSuffixes = setOf(
                listOf("异常指标解读", "异常展示")
            )
        )
        else -> AiRenderConfig()
    }
}

private fun normalizeAiSections(
    sections: List<HierarchicalSection>,
    renderConfig: AiRenderConfig
): List<HierarchicalSection> {
    return sections.map { section ->
        section.normalizedForAi(renderConfig)
    }
}

private fun HierarchicalSection.normalizedForAi(renderConfig: AiRenderConfig): HierarchicalSection {
    val normalizedChildren = children.map { it.normalizedForAi(renderConfig) }
    val collapsedContent = if (
        content == null &&
        title in renderConfig.collapseSingleValueTitles &&
        normalizedChildren.size == 1 &&
        normalizedChildren.first().content != null &&
        normalizedChildren.first().children.isEmpty()
    ) {
        normalizedChildren.first().content
    } else {
        content
    }
    val finalChildren = if (collapsedContent != null && title in renderConfig.collapseSingleValueTitles) {
        emptyList()
    } else {
        normalizedChildren
    }
    return copy(
        content = collapsedContent,
        children = finalChildren
    )
}

private fun ArchiveItem.basicInfoLoadingText(): String {
    return when (processingStage) {
        "ocr_processing" -> "OCR 识别进行中"
        "structuring" -> "结构化进行中"
        "post_processing" -> "基本信息整理中"
        else -> "基本信息处理中"
    }
}

private fun ArchiveItem.aiSummaryLoadingText(): String {
    if (structuredReady && !aiSummaryReady) {
        return "AI 解读进行中"
    }

    return when (processingStage) {
        "ai_summary_generating" -> "AI 解读生成中"
        "post_processing" -> "AI 解读进行中"
        "portrait_generating" -> "AI 解读生成中"
        else -> "AI 解读进行中"
    }
}
