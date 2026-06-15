package cn.andrew.digitalhealth.presentation.ui.member.screen

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import cn.andrew.digitalhealth.presentation.viewmodel.MemberViewModel
import cn.andrew.digitalhealth.presentation.ui.member.state.MemberEffect
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale
import android.app.Activity
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.graphics.vector.ImageVector
import cn.andrew.digitalhealth.presentation.ui.theme.BrandBlue
import cn.andrew.digitalhealth.presentation.ui.theme.BrandGreen
import cn.andrew.digitalhealth.presentation.ui.theme.ErrorRed
import cn.andrew.digitalhealth.presentation.ui.theme.LightBlueHeader as GradientLightBlue
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceBluePill
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceGraySoft
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceNeutralSoft
import cn.andrew.digitalhealth.presentation.ui.theme.TextDisabled
import cn.andrew.digitalhealth.presentation.ui.theme.TextTertiary
import cn.andrew.digitalhealth.presentation.ui.theme.TextMuted as TextSecondary
import cn.andrew.digitalhealth.presentation.ui.common.component.ModernAmbientBackground

private object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): Modifier.Node = object : Modifier.Node() {}
    override fun hashCode(): Int = -1
    override fun equals(other: Any?): Boolean = other === this
}

fun Modifier.noRippleClickable(onClick: () -> Unit): Modifier = composed {
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClick() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    onBack: () -> Unit,
    onEditDone: () -> Unit = {},
    memberViewModel: MemberViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val uiState by memberViewModel.uiState.collectAsStateWithLifecycle()
    val isLoading = uiState.isLoading
    val errorMessage = uiState.errorMessage

    var nameState by remember { mutableStateOf(TextFieldValue("")) }
    var birthday by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("男生") }
    var isNameFocused by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    var selectedImageUri by remember { mutableStateOf<String?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showImagePicker by remember { mutableStateOf(false) }

    var permissionCallback by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showPermissionDialog by remember { mutableStateOf(false) }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            memberViewModel.clearError()
        }
    }

    LaunchedEffect(memberViewModel) {
        memberViewModel.effect.collect { effect ->
            if (effect is MemberEffect.MemberCreated) {
                Toast.makeText(context, "成员创建成功", Toast.LENGTH_SHORT).show()
                memberViewModel.resetState()
                onEditDone()
            }
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let { selectedImageUri = it.toString() }
        }
    )

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            if (success && tempCameraUri != null) {
                selectedImageUri = tempCameraUri.toString()
            } else {
                Toast.makeText(context, "拍照失败", Toast.LENGTH_SHORT).show()
            }
        }
    )

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            permissionCallback?.invoke()
        } else {
            Toast.makeText(context, "需要相机权限才能拍照", Toast.LENGTH_SHORT).show()
        }
        permissionCallback = null
    }

    fun checkAndRequestCameraPermission(onGranted: () -> Unit) {
        when {
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> {
                onGranted()
            }
            activity != null && shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA) -> {
                showPermissionDialog = true
                permissionCallback = onGranted
            }
            else -> {
                permissionCallback = onGranted
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    fun createTempImageUri(): Uri? {
        return try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val storageDir = File(context.cacheDir, "images").apply {
                if (!exists()) mkdirs()
            }
            val imageFile = File.createTempFile("JPEG_${timeStamp}_", ".jpg", storageDir)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", imageFile)
        } catch (e: Exception) {
            cn.andrew.digitalhealth.core.logging.AppLogger.e("InfoScreen", "Failed to create temp image uri", e)
            Toast.makeText(context, "创建临时文件失败", Toast.LENGTH_SHORT).show()
            null
        }
    }

    val contentOffset = 8.dp
    BackHandler { onBack() }

    CompositionLocalProvider(LocalIndication provides NoIndication) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF6F8FB))) {

            Scaffold(
                topBar = {
                    CenterAlignedTopAppBar(
                        title = { Text("完善个人信息", color = BrandBlue, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = BrandBlue)
                            }
                        }
                    )
                },
                containerColor = Color.Transparent
            ) { padding ->
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(20.dp))

                    // 头像区域
                    Box(
                        contentAlignment = Alignment.BottomEnd,
                        modifier = Modifier.noRippleClickable { showImagePicker = true }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(100.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF0F5FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedImageUri != null) {
                                AsyncImage(
                                    model = selectedImageUri,
                                    contentDescription = "头像",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = "默认头像",
                                    modifier = Modifier.fillMaxSize(),
                                    tint = Color.LightGray
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .size(32.dp)
                                .offset(x = (-2).dp, y = (-2).dp)
                        ) {
                            Icon(
                                Icons.Default.PhotoCamera,
                                contentDescription = "更换头像",
                                modifier = Modifier.padding(7.dp),
                                tint = BrandBlue
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(40.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE6EBF2)),
                        shadowElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    // 姓名输入
                    InfoRow(label = "姓名") {
                        BasicTextField(
                            value = nameState,
                            onValueChange = { nameState = it },
                            textStyle = TextStyle(fontSize = 16.sp, color = cn.andrew.digitalhealth.presentation.ui.common.component.TextMain, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium),
                            modifier = Modifier.fillMaxWidth().offset(x = contentOffset).onFocusChanged { isNameFocused = it.isFocused },
                            singleLine = true,
                            cursorBrush = SolidColor(BrandBlue),
                            decorationBox = { innerTextField ->
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                                    if (nameState.text.isEmpty() && !isNameFocused) {
                                        Text("请输入姓名", color = TextDisabled, fontSize = 16.sp)
                                    }
                                    innerTextField()
                                }
                            }
                        )
                    }

                    InfoRow(label = "生日", showArrow = true, onClick = { showDatePicker = true }) {
                        Text(
                            text = if (birthday.isEmpty()) "请选择生日" else birthday,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (birthday.isEmpty()) TextDisabled else cn.andrew.digitalhealth.presentation.ui.common.component.TextMain,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().offset(x = contentOffset)
                        )
                    }

                    // 性别选择
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("性别", modifier = Modifier.width(80.dp), fontSize = 16.sp, color = Color.Gray)
                        Row(modifier = Modifier.weight(1f).offset(x = contentOffset), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            GenderButton("男生", selected = gender == "男生") { gender = "男生" }
                            GenderButton("女生", selected = gender == "女生") { gender = "女生" }
                        }
                    }
                        }
                    }

                    Spacer(modifier = Modifier.height(60.dp))

                    Button(
                        onClick = {
                            memberViewModel.createMember(
                                context = context,
                                name = nameState.text.trim(),
                                birthday = birthday,
                                gender = gender,
                                avatarUri = selectedImageUri
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                        shape = RoundedCornerShape(27.dp),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("确定", fontSize = 18.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (showDatePicker) {
                InputDatePickerDialog(
                    initialDate = birthday,
                    onDismiss = { showDatePicker = false },
                    onConfirm = { selectedDate ->
                        birthday = selectedDate
                        showDatePicker = false
                    }
                )
            }

            if (showImagePicker) {
                ImagePickerBottomSheet(
                    onDismiss = { showImagePicker = false },
                    onTakePhoto = {
                        showImagePicker = false
                        checkAndRequestCameraPermission {
                            val uri = createTempImageUri()
                            if (uri != null) {
                                tempCameraUri = uri
                                cameraLauncher.launch(uri)
                            }
                        }
                    },
                    onPickFromGallery = {
                        pickImageLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                        showImagePicker = false
                    }
                )
            }

            if (showPermissionDialog) {
                AlertDialog(
                    onDismissRequest = { showPermissionDialog = false },
                    title = { Text("需要相机权限") },
                    text = { Text("拍照功能需要访问相机权限，请在设置中允许。") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showPermissionDialog = false
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        ) {
                            Text("去授权")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showPermissionDialog = false }) {
                            Text("取消")
                        }
                    }
                )
            }
        }
    }
}

// ==================== 下方为当前页面复用的组件实现 ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImagePickerBottomSheet(
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickFromGallery: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        dragHandle = { BottomSheetDefaults.DragHandle(width = 40.dp) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp, top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("选择头像", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = cn.andrew.digitalhealth.presentation.ui.common.component.TextMain)
            Spacer(modifier = Modifier.height(24.dp))

            ImagePickerOption(
                icon = Icons.Default.PhotoCamera,
                text = "拍照",
                onClick = onTakePhoto
            )

            Spacer(modifier = Modifier.height(12.dp))

            ImagePickerOption(
                icon = Icons.Default.PhotoLibrary,
                text = "从相册选择",
                onClick = onPickFromGallery
            )

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("取消", fontSize = 16.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun ImagePickerOption(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .noRippleClickable(onClick),
        shape = RoundedCornerShape(12.dp),
        color = SurfaceGraySoft
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = BrandBlue,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = text,
                fontSize = 16.sp,
                color = cn.andrew.digitalhealth.presentation.ui.common.component.TextMain,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = TextDisabled,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun InfoRow(label: String, showArrow: Boolean = false, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().then(if (onClick != null) Modifier.noRippleClickable { onClick() } else Modifier)) {
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp), contentAlignment = Alignment.Center) {
            Text(text = label, modifier = Modifier.align(Alignment.CenterStart).width(80.dp), fontSize = 16.sp, color = Color.Gray)
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { content() }
            if (showArrow) {
                Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = null, modifier = Modifier.align(Alignment.CenterEnd).size(14.dp), tint = TextDisabled)
            }
        }
        HorizontalDivider(color = Color.Black.copy(alpha = 0.05f), thickness = 1.dp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InputDatePickerDialog(initialDate: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val dateNumbers = Regex("\\d+").findAll(initialDate).map { it.value }.toList()
    var yearStr by remember { mutableStateOf(dateNumbers.getOrNull(0) ?: "") }
    var monthStr by remember { mutableStateOf(dateNumbers.getOrNull(1) ?: "") }
    var dayStr by remember { mutableStateOf(dateNumbers.getOrNull(2) ?: "") }

    var errorMsg by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        dragHandle = { BottomSheetDefaults.DragHandle(width = 40.dp) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("输入出生日期", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = cn.andrew.digitalhealth.presentation.ui.common.component.TextMain, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(32.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DateInputField(value = yearStr, label = "年", modifier = Modifier.weight(1.3f)) {
                    if (it.length <= 4) yearStr = it
                }
                DateInputField(value = monthStr, label = "月", modifier = Modifier.weight(1f)) {
                    if (it.length <= 2) monthStr = it
                }
                DateInputField(value = dayStr, label = "日", modifier = Modifier.weight(1f)) {
                    if (it.length <= 2) dayStr = it
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(modifier = Modifier.height(32.dp), contentAlignment = Alignment.Center) {
                if (errorMsg.isNotEmpty()) {
                    Text(
                        text = errorMsg,
                        color = ErrorRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    val y = yearStr.toIntOrNull()
                    val m = monthStr.toIntOrNull()
                    val d = dayStr.toIntOrNull()
                    val commonError = "输入的日期无效"

                    if (y == null || m == null || d == null) {
                        errorMsg = commonError
                    } else if (y < 1900 || y > Calendar.getInstance().get(Calendar.YEAR)) {
                        errorMsg = commonError
                    } else if (m !in 1..12) {
                        errorMsg = commonError
                    } else {
                        val cal = Calendar.getInstance()
                        cal.set(Calendar.YEAR, y)
                        cal.set(Calendar.MONTH, m - 1)
                        cal.set(Calendar.DAY_OF_MONTH, 1)
                        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

                        if (d !in 1..maxDay) {
                            errorMsg = commonError
                        } else {
                            errorMsg = ""
                            val formatted = "${y}年${m.toString().padStart(2, '0')}月${d.toString().padStart(2, '0')}日"
                            onConfirm(formatted)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                shape = RoundedCornerShape(25.dp)
            ) {
                Text("确定", fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun DateInputField(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .background(SurfaceGraySoft, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = cn.andrew.digitalhealth.presentation.ui.common.component.TextMain,
                    textAlign = TextAlign.Center
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                cursorBrush = SolidColor(BrandBlue)
            )
        }

        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextTertiary,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
fun GenderButton(text: String, selected: Boolean, onClick: () -> Unit) {
    val backgroundColor = if (selected) SurfaceBluePill else SurfaceGraySoft
    val contentColor = if (selected) BrandBlue else TextSecondary
    Surface(modifier = Modifier.width(100.dp).height(40.dp), shape = RoundedCornerShape(20.dp), color = backgroundColor, border = if (selected) BorderStroke(1.dp, BrandBlue) else null) {
        Box(modifier = Modifier.fillMaxSize().noRippleClickable { onClick() }, contentAlignment = Alignment.Center) {
            Text(text = text, color = contentColor, fontSize = 15.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

