package cn.andrew.digitalhealth.ui.screen.common

import android.R
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import cn.andrew.digitalhealth.data.model.MemberItem
import cn.andrew.digitalhealth.viewmodel.MemberViewModel
import cn.andrew.digitalhealth.data.network.RetrofitClient.BASE_URL

// 主题色定义（假设你项目中有定义）

@Composable
fun ProfilePageScreen(
    navController: NavController,
    memberViewModel: MemberViewModel = viewModel()
) {
    var showCameraPopup by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    // 【新增】获取主成员信息
    val primaryMember = memberViewModel.primaryMember
    val isLoading = memberViewModel.isLoading
    val errorMessage = memberViewModel.errorMessage

    // 【新增】页面加载时获取主成员
    LaunchedEffect(Unit) {
        memberViewModel.fetchPrimaryMember()
        memberViewModel.fetchMemberList() // 【新增】
    }

    // 拍照 Launcher
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && imageUri != null) {
            val encodedUri = Uri.encode(imageUri.toString())
            navController.navigate("upload_archive?uri=$encodedUri")
        }
    }

    // 相册选图 Launcher
    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val encodedUri = Uri.encode(it.toString())
            navController.navigate("upload_archive?uri=$encodedUri")
        }
    }

    // PDF Launcher
    val pickPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val encodedUri = Uri.encode(it.toString())
            navController.navigate("upload_archive?uri=$encodedUri")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFE8F2FF), Color.White)))
    ) {
        // 主内容区域 - 底部预留 125.dp 给底部栏
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFFE8F2FF), Color(0xFFF8FAFF))))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 125.dp)
        ) {
            Spacer(modifier = Modifier.height(100.dp))

            // 【修改】个人信息 - 使用主成员数据
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(76.dp)) {
                    // 头像显示
                    if (primaryMember?.avatarUrl != null) {
                        AsyncImage(
                            model = "${BASE_URL}${primaryMember.avatarUrl}",
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            placeholder = painterResource(R.drawable.ic_menu_gallery),
                            error = painterResource(R.drawable.ic_menu_gallery)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(Color.LightGray),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    // 编辑按钮
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(_root_ide_package_.cn.andrew.digitalhealth.ui.screen.component.ThemeBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_menu_edit),
                                null,
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    // 【修改】显示主成员姓名，加载中显示"加载中..."
                    Text(
                        text = primaryMember?.name ?: if (isLoading) "加载中..." else "未设置",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    // 【修改】显示性别和年龄
                    Text(
                        text = buildProfileSubtitle(primaryMember),
                        fontSize = 14.sp,
                        color = _root_ide_package_.cn.andrew.digitalhealth.ui.screen.component.TextSub
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 家庭成员卡片
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(0.9f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFE8F0FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Group, null, tint = _root_ide_package_.cn.andrew.digitalhealth.ui.screen.component.ThemeBlue, modifier = Modifier.size(18.dp))
                        }
                        Text(" 家庭成员", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.weight(1f))
                        Surface(
                            shape = CircleShape,
                            color = _root_ide_package_.cn.andrew.digitalhealth.ui.screen.component.ThemeBlue,
                            modifier = Modifier.clickable {
                                navController.navigate("family_members")
                            }
                        ) {
                            Text("管理 >", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))

                    // 【修改】根据成员数量显示不同内容
                    val memberList = memberViewModel.memberList
                    val otherMembers = memberList.drop(1) // 排除主成员

                    if (otherMembers.isEmpty()) {
                        // 只有主成员，显示"+ 点击添加成员"
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .clickable { navController.navigate("complete_profile") },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = _root_ide_package_.cn.andrew.digitalhealth.ui.screen.component.ThemeBlue,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "点击添加成员",
                                    fontSize = 16.sp,
                                    color = Color(0xFF999999)
                                )
                            }
                        }
                    } else {
                        // 有其他成员，显示头像列表
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            otherMembers.forEach { member ->
                                val bgColor = when (member.gender) {
                                    "男生" -> Color(0xFFD1E4FF)
                                    "女生" -> Color(0xFFFFD1D1)
                                    else -> Color(0xFFE5D1FF)
                                }
                                val displayName = if (member.name.length > 1) "${member.name.first()}*" else member.name

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(bgColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (member.avatarUrl != null) {
                                            AsyncImage(
                                                model = "${BASE_URL}${member.avatarUrl}",
                                                contentDescription = null,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text(
                                                text = member.name.first().toString(),
                                                fontSize = 20.sp,
                                                color = _root_ide_package_.cn.andrew.digitalhealth.ui.screen.component.TextSub,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Text(displayName, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 功能列表
            Spacer(modifier = Modifier.height(16.dp))
            _root_ide_package_.cn.andrew.digitalhealth.ui.screen.component.MenuCard {
                _root_ide_package_.cn.andrew.digitalhealth.ui.screen.component.MenuItemRow(
                    Icons.Rounded.Email,
                    "意见反馈",
                    ""
                )
                Divider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = Color(0xFFF5F5F5)
                )
                _root_ide_package_.cn.andrew.digitalhealth.ui.screen.component.MenuItemRow(
                    Icons.Rounded.Settings,
                    "设置",
                    ""
                )
            }
        }

        // ===== 底部栏 - Inline 实现，浮在上方 =====
        val barHeight = 95.dp
        val buttonSize = 64.dp
        val containerHeight = 125.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(containerHeight)
                .align(Alignment.BottomCenter),
            contentAlignment = Alignment.BottomCenter
        ) {
            // 1. 实心底座
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight),
                shape = RectangleShape,
                color = Color.White
            ) {
                Column {
                    Divider(thickness = 0.5.dp, color = Color(0xFFF2F2F2))
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .padding(top = 20.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Top
                    ) {
                        // 左侧按钮 - 健康（跳转）
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            _root_ide_package_.cn.andrew.digitalhealth.ui.screen.component.BottomNavItem(
                                "健康",
                                Icons.Rounded.Home,
                                isSelected = false
                            ) {
                                navController.navigate("page/main") {
                                    popUpTo("page/profile") { inclusive = true }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(90.dp))

                        // 右侧按钮 - 我的（当前选中）
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            _root_ide_package_.cn.andrew.digitalhealth.ui.screen.component.BottomNavItem(
                                "我的",
                                Icons.Rounded.Person,
                                isSelected = true
                            ) {
                                // 已在当前页
                            }
                        }
                    }
                }
            }

            // 2. 相机按钮
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = (-47).dp)
                    .size(buttonSize)
                    .background(Color(0xFFF5F5F5), CircleShape)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF2D62FF), Color(0xFF4A80FF), Color(0xFF00E5FF))
                        )
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showCameraPopup = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoCamera,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        // CameraPopup 叠在最上层
        _root_ide_package_.cn.andrew.digitalhealth.ui.screen.component.CameraPopup(
            isVisible = showCameraPopup,
            onDismiss = { showCameraPopup = false },
            onTakePhoto = {
                val uri = createImageUri(context)
                imageUri = uri
                takePictureLauncher.launch(uri)
            },
            onPickImage = {
                pickImageLauncher.launch("image/*")
            },
            onPickPdf = {
                pickPdfLauncher.launch("application/pdf")
            }
        )

        // 【新增】错误提示
        errorMessage?.let { msg ->
            AlertDialog(
                onDismissRequest = { memberViewModel.clearError() },
                title = { Text("提示") },
                text = { Text(msg) },
                confirmButton = {
                    TextButton(onClick = { memberViewModel.clearError() }) {
                        Text("确定")
                    }
                }
            )
        }
    }
}

/**
 * 【新增】构建个人资料副标题（性别 | 年龄）
 */
private fun buildProfileSubtitle(member: MemberItem?): String {
    if (member == null) return ""

    val genderText = when (member.gender) {
        "男生" -> "男"
        "女生" -> "女"
        else -> member.gender
    }

    // 从生日计算年龄
    val age =
        _root_ide_package_.cn.andrew.digitalhealth.ui.screen.component.calculateAge(member.birthday)
    val ageText = if (age > 0) "${age}岁" else ""

    return "$genderText | $ageText"
}