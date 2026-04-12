package cn.andrew.digitalhealth.presentation.ui.archive.screen

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import cn.andrew.digitalhealth.presentation.model.ArchiveFile
import cn.andrew.digitalhealth.presentation.ui.archive.state.UploadEffect
import cn.andrew.digitalhealth.presentation.ui.theme.LightBlueBackgroundAlt
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceCardSoft
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceGraySoft
import cn.andrew.digitalhealth.presentation.ui.theme.TextMuted
import cn.andrew.digitalhealth.presentation.ui.theme.TextPrimary
import cn.andrew.digitalhealth.presentation.ui.theme.ThemeBlue
import cn.andrew.digitalhealth.presentation.ui.theme.ThemeBlueStrong
import cn.andrew.digitalhealth.presentation.viewmodel.UploadViewModel
import cn.andrew.digitalhealth.presentation.viewmodel.MemberViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.*


// 报告类型枚举
enum class ReportType(val displayName: String) {
    OUTPATIENT("门诊报告"),
    PRESCRIPTION("处方报告"),
    LAB("检验报告"),
    EXAMINATION("检查报告"),
    DISCHARGE("出院报告"),
    PHYSICAL("体检报告"),
    CHILD_CARE("儿童保健")
}

@Composable
fun UploadArchiveScreen(
    initialUri: Uri? = null,
    onBack: () -> Unit,
    uploadViewModel: UploadViewModel = hiltViewModel(),
    memberViewModel: MemberViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val memberUiState by memberViewModel.uiState.collectAsStateWithLifecycle()
    val uploadUiState by uploadViewModel.uiState.collectAsStateWithLifecycle()

    // 状态管理
    var selectedFiles by remember {
        mutableStateOf(
            if (initialUri != null) listOf(ArchiveFile(initialUri, false))
            else emptyList()
        )
    }

    var currentIndex by remember { mutableStateOf(0) }
    var showPopup by remember { mutableStateOf(false) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showReportTypeDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uploadViewModel) {
        uploadViewModel.effect.collect { effect ->
            if (effect is UploadEffect.NavigateBackAfterQueued) {
                onBack()
            }
        }
    }

    LaunchedEffect(uploadUiState.errorMessage) {
        uploadUiState.errorMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            uploadViewModel.clearError()
        }
    }

    // 提取上传逻辑
    val performUploadAction = { type: ReportType ->
        val selectedMemberName = memberUiState.selectedMemberName
        val selectedMember = memberUiState.memberList.find { it.name == selectedMemberName }
        val mId = selectedMember?.id ?: 0L

        if (mId == 0L) {
            Toast.makeText(context, "请先选择有效成员", Toast.LENGTH_SHORT).show()
        } else {
            uploadViewModel.uploadArchives(
                context = context,
                memberId = mId,
                memberName = selectedMemberName,
                reportType = type.displayName,
                reportDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
                files = selectedFiles
            )
        }
    }

    // 拍照/相册 Launcher
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && tempCameraUri != null) {
            selectedFiles = selectedFiles + ArchiveFile(tempCameraUri!!, false)
            currentIndex = selectedFiles.size - 1
        }
    }
    val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            selectedFiles = selectedFiles + ArchiveFile(it, false)
            currentIndex = selectedFiles.size - 1
        }
    }
    val pdfPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            selectedFiles = selectedFiles + ArchiveFile(it, true)
            currentIndex = selectedFiles.size - 1
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(LightBlueBackgroundAlt, SurfaceCardSoft, Color.White)))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 顶部导航
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 44.dp, start = 16.dp, end = 16.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(imageVector = Icons.Default.ArrowBackIosNew, contentDescription = null)
                }
                Text("上传档案", modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(Modifier.width(48.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(20.dp), tint = ThemeBlueStrong)
                Spacer(Modifier.width(12.dp))
                Text(memberUiState.selectedMemberName.ifEmpty { "未选择成员" }, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { /* 切换成员逻辑由主页面控制，此处仅保留样式 */ },
                    colors = ButtonDefaults.buttonColors(containerColor = ThemeBlue),
                    modifier = Modifier.height(32.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Text(text = "切换成员", fontSize = 12.sp, color = Color.White)
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                LazyRow(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    itemsIndexed(selectedFiles) { index, file ->
                        ThumbnailItem(file = file, isSelected = index == currentIndex, onSelect = { currentIndex = index }, onDelete = {
                            val newList = selectedFiles.toMutableList()
                            newList.removeAt(index)
                            selectedFiles = newList
                            if (currentIndex >= newList.size && newList.isNotEmpty()) currentIndex = newList.size - 1
                        })
                    }
                    item { AddButton(count = selectedFiles.size) { if (selectedFiles.size < 15) showPopup = true } }
                }
            }

            // 大图预览
            Card(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (selectedFiles.isNotEmpty()) {
                        val currentFile = selectedFiles[currentIndex]
                        if (currentFile.isPdf) Icon(Icons.Default.PictureAsPdf, null, tint = Color.Red, modifier = Modifier.size(100.dp))
                        else AsyncImage(model = currentFile.uri, contentDescription = null, modifier = Modifier.fillMaxSize().padding(12.dp), contentScale = ContentScale.Fit)
                    } else {
                        Text("点击上方 + 号添加档案", color = TextMuted)
                    }
                }
            }

            // 提交按钮
            Button(
                onClick = { if (selectedFiles.isNotEmpty()) showReportTypeDialog = true else Toast.makeText(context, "请先添加图片", Toast.LENGTH_SHORT).show() },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp).height(52.dp),
                enabled = selectedFiles.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = ThemeBlue),
                shape = RoundedCornerShape(26.dp)
            ) {
                Text("提交", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        if (showPopup) {
            cn.andrew.digitalhealth.presentation.ui.common.component.CameraActionPopup(
                isVisible = showPopup,
                onDismiss = { showPopup = false },
                onTakePhoto = {
                    val uri = createImageUri(context); tempCameraUri = uri; cameraLauncher.launch(
                    uri
                ); showPopup = false
                },
                onPickImage = { imagePickerLauncher.launch("image/*"); showPopup = false },
                onPickPdf = { pdfPickerLauncher.launch("application/pdf"); showPopup = false })
        }

        // 底部网格选择弹窗
        if (showReportTypeDialog) {
            ReportTypeGridDialog(
                onDismiss = { showReportTypeDialog = false },
                onSelect = { type ->
                    showReportTypeDialog = false
                    performUploadAction(type)
                }
            )
        }
    }
}

/**
 * 还原图片样式的底部选择弹窗
 */
@Composable
fun ReportTypeGridDialog(onDismiss: () -> Unit, onSelect: (ReportType) -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f))
                    .clickable { onDismiss() }
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFFF5FAFF),
                                Color(0xFFEAF4FF),
                                Color(0xFFFFFFFF)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.76f),
                        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp)
                    )
                    .clickable(enabled = false) {}
                    .padding(bottom = 40.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(4.dp)
                            .background(
                                color = ThemeBlue.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(999.dp)
                            )
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "请选择报告类型",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "选择后将按对应类型发起解析",
                        fontSize = 13.sp,
                        color = TextMuted,
                        textAlign = TextAlign.Center
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color.White.copy(alpha = 0.8f))
                        .border(
                            width = 1.dp,
                            color = ThemeBlue.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(28.dp)
                        )
                        .padding(vertical = 24.dp)
                ) {
                    val allTypes = ReportType.entries
                    val columns = 4
                    val rows = (allTypes.size + columns - 1) / columns

                    for (row in 0 until rows) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 20.dp),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            for (col in 0 until columns) {
                                val index = row * columns + col
                                if (index < allTypes.size) {
                                    ReportGridItem(allTypes[index], onSelect)
                                } else {
                                    Spacer(modifier = Modifier.width(80.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReportGridItem(type: ReportType, onClick: (ReportType) -> Unit) {
    val accentColor = remember(type) {
        when (type) {
            ReportType.OUTPATIENT -> Color(0xFF4B7BFF)
            ReportType.PRESCRIPTION -> Color(0xFF3F8CFF)
            ReportType.LAB -> Color(0xFF16A085)
            ReportType.EXAMINATION -> Color(0xFFF39C12)
            ReportType.DISCHARGE -> Color(0xFF7E57C2)
            ReportType.PHYSICAL -> Color(0xFF26A69A)
            ReportType.CHILD_CARE -> Color(0xFFFF8A65)
        }
    }
    val icon = remember(type) {
        when (type) {
            ReportType.OUTPATIENT -> Icons.Default.EventNote
            ReportType.PRESCRIPTION -> Icons.Default.Medication
            ReportType.LAB -> Icons.Default.Science
            ReportType.EXAMINATION -> Icons.Default.MonitorHeart
            ReportType.DISCHARGE -> Icons.Default.Description
            ReportType.PHYSICAL -> Icons.Default.MedicalServices
            ReportType.CHILD_CARE -> Icons.Default.ChildCare
        }
    }

    Column(
        modifier = Modifier
            .width(80.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick(type) },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            color = Color.White,
            shadowElevation = 6.dp,
            tonalElevation = 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = type.displayName,
            fontSize = 13.sp,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun ThumbnailItem(file: ArchiveFile, isSelected: Boolean, onSelect: () -> Unit, onDelete: () -> Unit) {
    Box(modifier = Modifier.size(70.dp)) {
        Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).border(2.dp, if (isSelected) ThemeBlue else Color.Transparent, RoundedCornerShape(8.dp)).clickable { onSelect() }) {
            if (file.isPdf) Icon(Icons.Default.PictureAsPdf, null, tint = Color.Red, modifier = Modifier.align(Alignment.Center).size(30.dp))
            else AsyncImage(model = file.uri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Icon(imageVector = Icons.Default.Cancel, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp).align(Alignment.TopEnd).offset(x = 6.dp, y = (-6).dp).background(Color.White, CircleShape).clickable { onDelete() })
    }
}

@Composable
fun AddButton(count: Int, onClick: () -> Unit) {
    Column(modifier = Modifier.size(70.dp).border(1.dp, SurfaceGraySoft, RoundedCornerShape(8.dp)).clickable { onClick() }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Default.Add, null, tint = ThemeBlue, modifier = Modifier.size(28.dp)); Text("$count/15", fontSize = 11.sp, color = TextMuted)
    }
}

fun createImageUri(context: Context): Uri {
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val storageDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
    val file = File.createTempFile("IMG_${timeStamp}_", ".jpg", storageDir)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}


