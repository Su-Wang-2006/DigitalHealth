package cn.andrew.digitalhealth.presentation.ui.archive.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import cn.andrew.digitalhealth.presentation.viewmodel.MemberViewModel
import cn.andrew.digitalhealth.core.network.NetworkConfig.BASE_URL
import cn.andrew.digitalhealth.presentation.model.ArchiveItem
import cn.andrew.digitalhealth.presentation.ui.theme.LightBlueSurface as LightBlueBg
import cn.andrew.digitalhealth.presentation.ui.theme.TextMuted as TextGray
import cn.andrew.digitalhealth.presentation.ui.theme.BorderNeutral
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceDoc
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceBlueTint
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceLine
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceNeutral
import cn.andrew.digitalhealth.presentation.ui.theme.TextPrimary
import cn.andrew.digitalhealth.presentation.ui.theme.TextTertiary
import cn.andrew.digitalhealth.presentation.ui.theme.ThemeBlue
import cn.andrew.digitalhealth.presentation.viewmodel.UploadViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthArchiveContent(
    memberViewModel: MemberViewModel,
    uploadViewModel: UploadViewModel,
    onNavigateToDetail: (ArchiveItem) -> Unit
) {
    val memberUiState by memberViewModel.uiState.collectAsStateWithLifecycle()
    val uploadUiState by uploadViewModel.uiState.collectAsStateWithLifecycle()
    val selectedMemberName = memberUiState.selectedMemberName
    val archiveList = uploadUiState.archiveList
    val isLoading = uploadUiState.isLoading
    val archiveScrollToTopToken = uploadUiState.archiveScrollToTopToken
    val selectedMemberId = memberUiState.memberList.find { it.name == selectedMemberName }?.id
    val pullToRefreshState = rememberPullToRefreshState()
    val listState = rememberLazyListState()

    LaunchedEffect(selectedMemberName) {
        selectedMemberId?.let { memberId ->
            uploadViewModel.fetchArchives(memberId = memberId)
        }
    }

    LaunchedEffect(archiveScrollToTopToken) {
        if (archiveScrollToTopToken > 0 && archiveList.isNotEmpty()) {
            listState.animateScrollToItem(0)
        }
    }

    PullToRefreshBox(
        isRefreshing = isLoading,
        state = pullToRefreshState,
        onRefresh = {
            selectedMemberId?.let { memberId ->
                uploadViewModel.fetchArchives(memberId = memberId, force = true)
            }
        },
        indicator = {}
    ) {
        when {
            isLoading && archiveList.isEmpty() -> ArchiveLoadingView()
            archiveList.isEmpty() -> EmptyArchiveView()
            else -> ArchiveCardList(
                list = archiveList,
                listState = listState,
                uploadViewModel = uploadViewModel,
                onNavigateToDetail = onNavigateToDetail
            )
        }
    }
}

@Composable
fun ArchiveLoadingView() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(LightBlueBg, Color.White)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = ThemeBlue)
    }
}

@Composable
fun EmptyArchiveView() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(LightBlueBg, Color.White)
                )
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.weight(1f))

        EmptyStateIllustration()

        Spacer(modifier = Modifier.height(12.dp))

        // 提示文字
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "请点击下方按钮",
                fontSize = 16.sp,
                color = TextGray,
                fontWeight = FontWeight.Normal
            )

            Icon(
                imageVector = Icons.Default.CameraAlt,
                contentDescription = "相机",
                tint = TextGray,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "上传体检单和病历，开启健康管理新模式",
            fontSize = 14.sp,
            color = TextGray,
            fontWeight = FontWeight.Normal
        )

        Spacer(modifier = Modifier.weight(1.5f))
    }
}

@Composable
fun EmptyStateIllustration() {
    Box(
        modifier = Modifier.size(220.dp),
        contentAlignment = Alignment.Center
    ) {
        // 文档卡片主体
        Box(
            modifier = Modifier
                .offset(y = (-5).dp)
                .size(144.dp, 168.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(SurfaceDoc)
                .padding(horizontal = 22.dp, vertical = 26.dp),
            contentAlignment = Alignment.TopStart
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                repeat(6) { index ->
                    val width = when (index) {
                        0 -> 34.dp
                        1 -> 84.dp
                        2 -> 98.dp
                        3 -> 78.dp
                        4 -> 94.dp
                        else -> 54.dp
                    }
                    Box(
                        modifier = Modifier
                            .width(width)
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(SurfaceLine)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .offset(x = 52.dp, y = (-62).dp)
                .size(12.dp)
                .clip(CircleShape)
                .background(cn.andrew.digitalhealth.presentation.ui.theme.SurfaceDot)
        )
    }
}

@Composable
fun ArchiveCardList(
    list: List<ArchiveItem>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    uploadViewModel: UploadViewModel,
    onNavigateToDetail: (ArchiveItem) -> Unit
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 2.dp, start = 4.dp, end = 16.dp)
    ) {
        itemsIndexed(
            items = list,
            key = { _, item -> item.id },
            contentType = { _, _ -> "archive_record" }
        ) { index, item ->
            ArchiveRecordCard(
                item = item,
                isLast = index == list.size - 1,
                uploadViewModel = uploadViewModel,
                onDetailClick = onNavigateToDetail
            )
        }
    }
}

@Composable
fun ArchiveRecordCard(
    item: ArchiveItem,
    isLast: Boolean,
    uploadViewModel: UploadViewModel,
    onDetailClick: (ArchiveItem) -> Unit
) {
    val context = LocalContext.current
    val uploadDate = remember(item.uploadTime) { item.uploadTime?.substring(0, 10) ?: "未知" }
    val titleText = remember(item.hospitalName, item.diagnosis) { item.buildArchiveTitle() }
    val departmentText = remember(item.department) { item.department.orEmpty().ifBlank { "未分类" } }
    val diagnosisText = remember(item.diagnosis) { item.compactDiagnosis() }
    val previewModel = remember(item.filePath) {
        item.filePath
            ?.split(",")
            ?.firstOrNull()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let { path ->
            val data = if (path.startsWith("http")) path else "${BASE_URL}/storage/$path"
            ImageRequest.Builder(context)
                .data(data)
                .size(124)
                .crossfade(false)
                .build()
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val centerX = 7.dp.toPx()
                val outerRadius = 7.dp.toPx()
                val innerRadius = 4.dp.toPx()
                val dotCenterY = 12.dp.toPx()

                drawCircle(
                    color = ThemeBlue.copy(alpha = 0.2f),
                    radius = outerRadius,
                    center = Offset(centerX, dotCenterY)
                )
                drawCircle(
                    color = ThemeBlue,
                    radius = innerRadius,
                    center = Offset(centerX, dotCenterY)
                )

                if (!isLast) {
                    drawLine(
                        color = BorderNeutral,
                        start = Offset(centerX, 24.dp.toPx()),
                        end = Offset(centerX, size.height),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 25.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "上传时间：$uploadDate",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = TextTertiary,
                modifier = Modifier
                    .height(24.dp)
                    .wrapContentHeight(Alignment.CenterVertically)
            )

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .border(1.dp, ThemeBlue.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = titleText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SurfaceBlueTint
                        ) {
                            Text(
                                text = item.reportType.orEmpty().ifBlank { "报告" },
                                fontSize = 11.sp,
                                color = ThemeBlue,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = previewModel,
                            contentDescription = null,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceNeutral),
                            contentScale = ContentScale.Crop
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ArchiveMetaLine("科室", departmentText)
                            ArchiveMetaLine("诊断", diagnosisText)
                        }

                        Button(
                            onClick = {
                                uploadViewModel.selectArchiveItem(item)
                                onDetailClick(item)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ThemeBlue),
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .padding(start = 10.dp)
                        ) {
                            Text("AI解读", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveMetaLine(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "$label:",
            fontSize = 12.sp,
            color = TextTertiary,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            fontSize = 12.sp,
            color = TextPrimary,
            maxLines = 1
        )
    }
}

private fun ArchiveItem.buildArchiveTitle(): String {
    val hospital = hospitalName.orEmpty().ifBlank { "医疗报告" }
    val diagnosis = compactDiagnosis()
    return if (diagnosis == "待分析") {
        "${hospital}解读"
    } else {
        "${hospital}${diagnosis}解读"
    }
}

private fun ArchiveItem.compactDiagnosis(): String {
    val raw = diagnosis.orEmpty()
        .replace("\n", " ")
        .replace("\r", " ")
        .replace("初步诊断", "")
        .replace("诊断", "")
        .replace("：", " ")
        .replace(":", " ")
        .trim()

    if (raw.isBlank()) return "待分析"

    val shortText = raw
        .split("，", ",", "；", ";", "。", "、", "/", "|")
        .map { it.trim() }
        .firstOrNull { it.isNotBlank() }
        .orEmpty()

    return shortText.take(12).ifBlank { "待分析" }
}

