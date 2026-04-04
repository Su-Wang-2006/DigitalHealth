package cn.andrew.digitalhealth.presentation.ui.home.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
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
import cn.andrew.digitalhealth.presentation.ui.theme.DividerLight
import cn.andrew.digitalhealth.presentation.ui.theme.ErrorRedStrong
import cn.andrew.digitalhealth.presentation.ui.theme.FabBlueGradient
import cn.andrew.digitalhealth.presentation.ui.theme.LightBlueBackground
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceErrorSoft
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceInfoSoft
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceNeutral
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
    var selectedTab by remember { mutableStateOf(0) }
    var showCameraPopup by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedMemberId by remember { mutableStateOf<Long?>(null) }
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
            .background(Brush.verticalGradient(listOf(LightBlueBackground, Color.White)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(48.dp))

            // 1. 用户切换栏
            val maskColor = LightBlueBackground
            Row(
                modifier = Modifier.fillMaxWidth().height(56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                    LazyRow(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp, end = 12.dp, start = 12.dp)
                    ) {
                        items(memberList) { member ->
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
                    modifier = Modifier.size(42.dp).shadow(elevation = 2.dp, shape = CircleShape).background(Color.White, CircleShape)
                        .clickable { navController.navigate("member/profile") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(24.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 2. 极简功能导航栏
            PremiumFolderTabs(selectedTab) { selectedTab = it }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. 内容展示区
            MainPageTabContent(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(bottom = 125.dp),
                selectedTab = selectedTab,
                navController = navController,
                memberViewModel = memberViewModel,
                organViewModel = organViewModel,
                uploadViewModel = uploadViewModel,
                metricViewModel = metricViewModel
            )
        }

        UploadTaskOverlay(uploadViewModel = uploadViewModel)

        // 4. 底部导航栏
        Box(
            modifier = Modifier.fillMaxWidth().height(125.dp).align(Alignment.BottomCenter),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(modifier = Modifier.fillMaxWidth().height(95.dp), shape = RectangleShape, color = Color.White) {
                Column {
                    HorizontalDivider(thickness = 0.5.dp, color = DividerLight)
                    Row(
                        modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(top = 20.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Top
                    ) {
                        cn.andrew.digitalhealth.presentation.ui.common.component.BottomNavItem(
                            "健康",
                            Icons.Rounded.Home,
                            isSelected = true
                        ) { }
                        Spacer(modifier = Modifier.width(90.dp))
                        cn.andrew.digitalhealth.presentation.ui.common.component.BottomNavItem(
                            "我的",
                            Icons.Rounded.Person,
                            isSelected = false
                        ) {
                            navController.navigate("page/profile") {
                                popUpTo("page/main") { inclusive = false }
                            }
                        }
                    }
                }
            }
            Box(
                modifier = Modifier.align(Alignment.BottomCenter).offset(y = (-47).dp).size(64.dp)
                    .background(SurfaceNeutral, CircleShape).padding(1.5.dp).clip(CircleShape)
                    .background(Brush.linearGradient(FabBlueGradient))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        showCameraPopup = true
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PhotoCamera, null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
        }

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
fun PremiumFolderTabs(selectedIndex: Int, onTabSelected: (Int) -> Unit) {
    val tabs = listOf("健康画像", "健康档案", "健康指标", "实时问答")
    val colorActive = TextPrimary
    val colorInactive = TextPrimary.copy(alpha = 0.4f)

    Row(modifier = Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
        tabs.forEachIndexed { index, title ->
            val isSelected = index == selectedIndex
            val textColor by animateColorAsState(if (isSelected) colorActive else colorInactive)
            val textScale by animateFloatAsState(if (isSelected) 1.1f else 1f)
            Box(
                modifier = Modifier.weight(1f).fillMaxHeight()
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onTabSelected(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(text = title, fontSize = 16.sp, color = textColor, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, letterSpacing = 1.sp, modifier = Modifier.scale(textScale))
            }
        }
    }
}




