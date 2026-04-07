package cn.andrew.digitalhealth.presentation.ui.archive.screen

import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import cn.andrew.digitalhealth.presentation.viewmodel.MemberViewModel
import cn.andrew.digitalhealth.core.network.NetworkConfig.BASE_URL
import cn.andrew.digitalhealth.presentation.model.ArchiveItem
import cn.andrew.digitalhealth.presentation.ui.theme.LightBlueSurface as LightBlueBg
import cn.andrew.digitalhealth.presentation.ui.theme.TextMuted as TextGray
import cn.andrew.digitalhealth.presentation.ui.theme.BorderNeutral
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceDoc
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceLine
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceNeutral
import cn.andrew.digitalhealth.presentation.ui.theme.TextPrimary
import cn.andrew.digitalhealth.presentation.ui.theme.TextTertiary
import cn.andrew.digitalhealth.presentation.ui.theme.ThemeBlue
import cn.andrew.digitalhealth.presentation.viewmodel.UploadViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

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

    Log.d("ArchiveUI", "当前选中的成员是: $selectedMemberName")
    LaunchedEffect(selectedMemberName) {
        val selectedMember = memberUiState.memberList.find { it.name == selectedMemberName }
        selectedMember?.id?.let { memberId ->
            Log.d("ArchiveUI", "切换成员成功，开始请求 ID 为 $memberId 的档案")
            uploadViewModel.fetchArchives(memberId = memberId)
        }
    }

    Log.d("ArchiveUI", "archiveList: $archiveList")

    if (archiveList.isEmpty()) {
        EmptyArchiveView()
    } else {
        ArchiveCardList(
            list = archiveList,
            uploadViewModel = uploadViewModel,
            onNavigateToDetail = onNavigateToDetail
        )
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
    uploadViewModel: UploadViewModel,
    onNavigateToDetail: (ArchiveItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 2.dp, start = 4.dp, end = 16.dp)
    ) {
        itemsIndexed(list) { index, item ->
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(20.dp)
        ) {
            Box(
                modifier = Modifier.height(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(ThemeBlue.copy(alpha = 0.2f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(ThemeBlue, CircleShape)
                    )
                }
            }

            if (!isLast) {
                Canvas(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(1.5.dp)
                ) {
                    drawLine(
                        color = BorderNeutral,
                        start = Offset(size.width / 2, 0f),
                        end = Offset(size.width / 2, size.height),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
                        strokeWidth = size.width
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(5.dp))

        // 右侧内容
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "上传时间：${item.uploadTime?.substring(0, 10) ?: "未知"}",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = TextTertiary,
                modifier = Modifier
                    .height(24.dp)
                    .wrapContentHeight(Alignment.CenterVertically)
            )

            Spacer(modifier = Modifier.height(18.dp))
            Log.d("图片路径", "${item.filePath}")

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = item.filePath?.let { path ->
                            if (path.startsWith("http")) path else "${BASE_URL}/storage/$path"
                        },
                        contentDescription = null,
                        modifier = Modifier
                            .size(80.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SurfaceNeutral),
                        contentScale = ContentScale.Crop
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${item.hospitalName ?: "未知医院"}病历解读",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "科室：${item.department ?: "未分类"}",
                            fontSize = 13.sp,
                            color = TextTertiary
                        )
                        Text(
                            text = "诊断：${item.diagnosis ?: "待分析"}",
                            fontSize = 13.sp,
                            color = TextTertiary
                        )
                    }

                    Button(
                        onClick = {
                            uploadViewModel.selectArchiveItem(item)
                            uploadViewModel.fetchReportDetail(item.id)
                            onDetailClick(item)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ThemeBlue),
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("AI解读", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

