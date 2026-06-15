package cn.andrew.digitalhealth.presentation.ui.home.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import cn.andrew.digitalhealth.presentation.viewmodel.MemberViewModel
import androidx.compose.material3.*
import cn.andrew.digitalhealth.presentation.viewmodel.MetricViewModel
import cn.andrew.digitalhealth.presentation.viewmodel.OrganViewModel
import cn.andrew.digitalhealth.presentation.model.ArchiveItem
import cn.andrew.digitalhealth.presentation.model.UploadTask
import cn.andrew.digitalhealth.presentation.ui.archive.screen.createImageUri
import cn.andrew.digitalhealth.presentation.ui.common.component.MainBottomBar
import cn.andrew.digitalhealth.presentation.ui.theme.ErrorRedStrong
import cn.andrew.digitalhealth.presentation.ui.theme.LightBlueBackground
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceErrorSoft
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceInfoSoft
import cn.andrew.digitalhealth.presentation.ui.theme.TextPrimary
import cn.andrew.digitalhealth.presentation.ui.theme.ThemeBlue
import cn.andrew.digitalhealth.presentation.ui.theme.ThemeBlueStrong
import cn.andrew.digitalhealth.presentation.viewmodel.UploadViewModel
import androidx.compose.foundation.lazy.items
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun MainPageScreen(
    navController: NavController,
    memberViewModel: MemberViewModel = hiltViewModel(),
    organViewModel: OrganViewModel = hiltViewModel(),
    uploadViewModel: UploadViewModel = hiltViewModel(),
    metricViewModel: MetricViewModel = hiltViewModel()
) {
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var showCameraPopup by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedMemberId by rememberSaveable { mutableStateOf<Long?>(null) }
    val memberUiState by memberViewModel.uiState.collectAsStateWithLifecycle()
    val memberList = memberUiState.memberList

    LaunchedEffect(Unit) {
        memberViewModel.refreshAll()
    }

    LaunchedEffect(memberUiState.primaryMember, memberUiState.memberList) {
        if (selectedMemberId == null) {
            val defaultMember = memberUiState.primaryMember ?: memberUiState.memberList.firstOrNull()
            defaultMember?.let {
                selectedMemberId = it.id
                memberViewModel.selectMember(it)
            }
        }
    }
    LaunchedEffect(selectedMemberId) {
        selectedMemberId?.let { mId ->
            metricViewModel.loadMemberMetrics(mId)
            uploadViewModel.fetchArchives(mId)
            organViewModel.fetchHealthPortrait(mId)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && imageUri != null) {
            navController.navigate("page/upload?uri=${Uri.encode(imageUri.toString())}")
        }
    }
    val pickImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { navController.navigate("page/upload?uri=${Uri.encode(it.toString())}") }
    }
    val pickPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { navController.navigate("page/upload?uri=${Uri.encode(it.toString())}") }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F8FB))
    ) {
        ModernHomeBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(48.dp))

            // 1. 用户切换栏
            val maskColor = Color.White
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .shadow(5.dp, RoundedCornerShape(30.dp), clip = false)
                    .clip(RoundedCornerShape(30.dp))
                    .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFFAFCFF))))
                    .border(BorderStroke(1.dp, Color(0xFFE6EBF2)), RoundedCornerShape(30.dp))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                    LazyRow(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp, end = 12.dp, start = 12.dp)
                    ) {
                        items(memberList, key = { it.id }) { member ->
                            cn.andrew.digitalhealth.presentation.ui.common.component.UserAvatarItem(
                                name = member.name,
                                isSelected = selectedMemberId == member.id,
                                avatarUrl = member.avatarUrl,
                                onClick = {
                                    selectedMemberId = member.id
                                    memberViewModel.selectMember(member)
                                }
                            )
                        }
                    }
                    Box(
                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(28.dp)
                    .background(brush = Brush.horizontalGradient(colors = listOf(Color.Transparent, maskColor), startX = 0f, endX = 60f))
                    )
                }
                Box(
                    modifier = Modifier.size(44.dp)
                        .shadow(elevation = 4.dp, shape = CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(ThemeBlueStrong, Color(0xFF3CCB9B))
                            ),
                            CircleShape
                        )
                        .clickable { navController.navigate("member/profile") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 2. 极简功能导航栏
            ArchiveAwareFolderTabs(
                selectedIndex = selectedTab,
                uploadViewModel = uploadViewModel,
                onTabSelected = { selectedTab = it }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 3. 内容展示区
            MainPageTabContent(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(bottom = 118.dp),
                selectedTab = selectedTab,
                navController = navController,
                memberViewModel = memberViewModel,
                organViewModel = organViewModel,
                uploadViewModel = uploadViewModel,
                metricViewModel = metricViewModel
            )
        }

        UploadTaskOverlay(uploadViewModel = uploadViewModel)

        MainBottomBar(
            isHomeSelected = true,
            isProfileSelected = false,
            onHomeClick = { },
            onProfileClick = {
                navController.navigate("page/profile") {
                    popUpTo("page/main") { inclusive = false }
                }
            },
            onCameraClick = { showCameraPopup = true },
            modifier = Modifier.align(Alignment.BottomCenter)
        )


        cn.andrew.digitalhealth.presentation.ui.common.component.CameraActionPopup(
            isVisible = showCameraPopup,
            onDismiss = { showCameraPopup = false },
            onTakePhoto = {
                val uri = createImageUri(context)
                imageUri = uri
                takePictureLauncher.launch(uri)
            },
            onPickImage = { pickImageLauncher.launch("image/*") },
            onPickPdf = { pickPdfLauncher.launch("application/pdf") }
        )
    }
}

@Composable
private fun ModernHomeBackdrop() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFF6F8FB),
                    Color(0xFFF9FBFE),
                    Color(0xFFF6F8FB)
                )
            )
        )

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0x06256BEB),
                    Color(0x0320C7A4),
                    Color.Transparent
                )
            ),
            topLeft = Offset(0f, 0f),
            size = Size(size.width, size.height * 0.14f)
        )
    }
}

@Composable
private fun MainPageTabContent(
    modifier: Modifier = Modifier,
    selectedTab: Int,
    navController: NavController,
    memberViewModel: MemberViewModel,
    organViewModel: OrganViewModel,
    uploadViewModel: UploadViewModel,
    metricViewModel: MetricViewModel
) {
    Box(modifier = modifier) {
        when (selectedTab) {
            0 -> cn.andrew.digitalhealth.presentation.ui.organ.screen.HealthPortraitContent(
                memberViewModel = memberViewModel,
                organViewModel = organViewModel,
                navController = navController
            )

            1 -> cn.andrew.digitalhealth.presentation.ui.archive.screen.HealthArchiveContent(
                memberViewModel = memberViewModel,
                uploadViewModel = uploadViewModel,
                onNavigateToDetail = { item: ArchiveItem ->
                    uploadViewModel.selectArchiveItem(item)
                    navController.navigate("explain")
                }
            )

            2 -> cn.andrew.digitalhealth.presentation.ui.metric.screen.HealthMetricsContent(
                navController = navController,
                viewModel = metricViewModel
            )

            3 -> cn.andrew.digitalhealth.presentation.ui.chat.screen.HealthQAContent(
                navController = navController
            )
        }
    }
}

@Composable
private fun BoxScope.UploadTaskOverlay(uploadViewModel: UploadViewModel) {
    val uploadTasks by uploadViewModel.uploadTasks.collectAsState()

    Column(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(top = 80.dp)
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        uploadTasks.forEach { task ->
            GlobalUploadProgressCard(task = task, onDismiss = {
                uploadViewModel.removeTask(task.id)
            })
        }
    }
}

/**
 * 新增组件：全局上传进度卡片
 */
@Composable
fun GlobalUploadProgressCard(task: UploadTask, onDismiss: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(12.dp)),
        color = if (task.isError) SurfaceErrorSoft else SurfaceInfoSoft,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (task.isUploading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = ThemeBlueStrong
                )
            } else if (task.isError) {
                Icon(Icons.Default.Error, contentDescription = null, tint = ErrorRedStrong, modifier = Modifier.size(20.dp))
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (task.isError) "上传失败：${task.memberName}" else "正在上传 ${task.memberName} 的医疗档案",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (task.isError) ErrorRedStrong else ThemeBlueStrong
                )
                if (task.isError) {
                    Text(text = task.errorMsg ?: "请检查网络后重试", fontSize = 11.sp, color = Color.Gray)
                }
            }

            if (task.isError) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "关闭", tint = Color.LightGray, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ArchiveAwareFolderTabs(
    selectedIndex: Int,
    uploadViewModel: UploadViewModel,
    onTabSelected: (Int) -> Unit
) {
    val uploadUiState by uploadViewModel.uiState.collectAsStateWithLifecycle()
    PremiumFolderTabs(
        selectedIndex = selectedIndex,
        isArchiveRefreshing = uploadUiState.isLoading && uploadUiState.archiveList.isNotEmpty(),
        onTabSelected = onTabSelected
    )
}

@Composable
fun PremiumFolderTabs(
    selectedIndex: Int,
    isArchiveRefreshing: Boolean,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf("健康画像", "健康档案", "健康指标", "实时问答")
    val colorActive = TextPrimary
    val colorInactive = Color(0xFF6B7280)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color(0xFFE6EBF2)),
        shadowElevation = 4.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFFAFCFF))))
                .padding(5.dp)
        ) {
            val tabWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = tween(durationMillis = 260),
                label = "tabIndicatorOffset"
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(ThemeBlueStrong, ThemeBlue, Color(0xFF38C69B))
                        )
                    )
            )

            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEachIndexed { index, title ->
                    val isSelected = index == selectedIndex
                    val textColor by animateColorAsState(if (isSelected) Color.White else colorInactive)
                    val textScale by animateFloatAsState(if (isSelected) 1.03f else 1f)
                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight()
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onTabSelected(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (index == 1 && isArchiveRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = textColor,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = title,
                                fontSize = 15.sp,
                                color = textColor,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = 0.sp,
                                modifier = Modifier.scale(textScale)
                            )
                        }
                    }
                }
            }
        }
    }
}





