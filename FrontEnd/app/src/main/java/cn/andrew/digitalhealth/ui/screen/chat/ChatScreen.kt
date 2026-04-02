package cn.andrew.digitalhealth.ui.screen.chat

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import cn.andrew.digitalhealth.viewmodel.ChatMessage
import cn.andrew.digitalhealth.viewmodel.ChatViewModel
import cn.andrew.digitalhealth.chat.AudioRecorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.random.Random

// =======================
//   颜 色 与 样 式 规 范
// =======================
private val primaryBlue = Color(0xFF3B7DFF)
private val skyBlue = Color(0xFF5D8BF4)
private val pureSkyBlue = SolidColor(Color(0xFF3B7DFF))
private val surfaceGray = Color(0xFFF2F5F9)
private val bgGradient = listOf(Color(0xFFE8F2FF), Color.White)
private val voiceRed = Color(0xFFFF5252)

// =======================
//   数 据 模 型
// =======================
data class ChatSession(
    val id: String,
    val title: String,
    val dateCategory: String,
    val subtitle: String = "",
    val timeLabel: String = ""
)

// =======================
//   主 界 面
// =======================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    onBack: () -> Unit,
    viewModel: ChatViewModel = viewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val messages = viewModel.messages
    val isAiThinking by viewModel.isAiThinking.collectAsState()
    val currentSessionId = viewModel.currentSessionId
    val persistedSessions by viewModel.sessionSummaries.collectAsState()
    val actualHistorySessions = remember(persistedSessions) {
        persistedSessions.map { session ->
            ChatSession(
                id = session.id,
                title = session.title,
                dateCategory = buildDateCategory(session.updatedAt),
                subtitle = session.lastMessage,
                timeLabel = buildTimeLabel(session.updatedAt)
            )
        }
    }

    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    var showAttachmentSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    // 语音相关状态
    var isVoiceMode by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var isVoiceCancelling by remember { mutableStateOf(false) }
    var recordingDuration by remember { mutableIntStateOf(0) }
    var realTimeVolume by remember { mutableFloatStateOf(0f) }
    val playingMessageId by viewModel.playingMessageId.collectAsState()

    // 录音器
    val audioRecorder = remember { AudioRecorder(context) }

    // 权限申请
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            Toast.makeText(context, "需要录音权限才能使用语音功能", Toast.LENGTH_SHORT).show()
        }
    }

    // 图片查看器状态
    var selectedImageUrl by remember { mutableStateOf<String?>(null) }
    var showImageViewer by remember { mutableStateOf(false) }

    // 模拟历史会话数据
    val historySessions = listOf(
        ChatSession("1", "如何缓解长时间看电脑的眼疲劳？", "今天"),
        ChatSession("2", "解读最新的血常规体检报告", "今天"),
        ChatSession("3", "感冒初期应该吃什么药？", "昨天"),
        ChatSession("4", "血压 140/90 需要吃降压药吗？", "昨天"),
        ChatSession("5", "低糖饮食食谱推荐", "更早")
    )

    // 图片选择器
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.sendImageMessage(context, uri)
        }
    }

    // 录音时更新音量和时长
    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingDuration = 0
            while (isActive && isRecording) {
                delay(100)
                realTimeVolume = audioRecorder.getMaxAmplitude()
                recordingDuration++
            }
        }
    }

    // 自动滚动到底部
    LaunchedEffect(messages.size, isAiThinking) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // 处理返回键
    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }

    BackHandler(enabled = showImageViewer) {
        showImageViewer = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = drawerState.isOpen,
            drawerContent = {
                HistoryDrawerContent(
                    sessions = actualHistorySessions,
                    currentSessionId = currentSessionId,
                    onNewChat = {
                        coroutineScope.launch { drawerState.close() }
                        viewModel.switchSession(welcomeText = ChatViewModel.DEFAULT_WELCOME_TEXT)
                    },
                    onSessionClick = { session ->
                        coroutineScope.launch { drawerState.close() }
                        viewModel.switchSession(sessionId = session.id, welcomeText = session.title)
                    }
                )
            }
        ) {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                modifier = Modifier.fillMaxSize().imePadding(),
                topBar = {
                    ChatTopBar(
                        onBack = onBack,
                        onMenuClick = { coroutineScope.launch { drawerState.open() } }
                    )
                },
                bottomBar = {
                    ChatInputBar(
                        text = inputText,
                        onTextChange = { inputText = it },
                        isVoiceMode = isVoiceMode,
                        onVoiceModeToggle = {
                            isVoiceMode = !isVoiceMode
                            // 检查权限
                            if (isVoiceMode && ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        isRecording = isRecording,
                        recordingDuration = recordingDuration / 10, // 转换为秒
                        onRecordStart = {
                            if (!isAiThinking) {
                                val file = audioRecorder.startRecording()
                                if (file != null) {
                                    isRecording = true
                                    isVoiceCancelling = false
                                } else {
                                    Toast.makeText(context, "录音启动失败", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onRecordMove = { shouldCancel -> isVoiceCancelling = shouldCancel },
                        onRecordEnd = { isCancelled ->
                            isRecording = false
                            if (isCancelled) {
                                audioRecorder.cancelRecording()
                                Toast.makeText(context, "已取消发送", Toast.LENGTH_SHORT).show()
                            } else {
                                val file = audioRecorder.stopRecording()
                                if (file != null && file.exists()) {
                                    viewModel.sendVoiceMessage(context, file, recordingDuration / 10)
                                }
                            }
                        },
                        onSend = {
                            if (inputText.isNotBlank() && !isAiThinking) {
                                viewModel.sendTextMessage(inputText)
                                inputText = ""
                            }
                        },
                        onAddClick = { showAttachmentSheet = true }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(bgGradient))
                        .padding(innerPadding)
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(messages, key = { it.id }) { message ->
                            val isThisPlaying = playingMessageId == message.id
                            ChatBubble(
                                message = message,
                                isPlaying = isThisPlaying,
                                playProgress = if (isThisPlaying) message.playProgress else 0f,
                                onVoiceClick = {
                                    if (message.isVoice) {
                                        viewModel.playVoiceMessage(message)
                                    }
                                },
                                onImageClick = { imageUrl ->
                                    selectedImageUrl = imageUrl
                                    showImageViewer = true
                                }
                            )
                        }

                        if (isAiThinking) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Start,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = primaryBlue,
                                        modifier = Modifier.size(28.dp).padding(end = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.padding(6.dp)
                                        )
                                    }
                                    Text(
                                        text = "数康宝智能助手正在思考...",
                                        fontSize = 13.sp,
                                        color = Color(0xFF8E9299),
                                        modifier = Modifier.padding(start = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 悬浮录音面板
        BottomVoiceRecordPanel(
            isRecording = isRecording,
            isCancelling = isVoiceCancelling,
            volume = realTimeVolume,
            duration = recordingDuration / 10,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // 附件底部菜单
        if (showAttachmentSheet) {
            ModalBottomSheet(
                onDismissRequest = { showAttachmentSheet = false },
                sheetState = sheetState,
                containerColor = Color(0xFFF7F8FA),
                dragHandle = { BottomSheetDefaults.DragHandle() }
            ) {
                AttachmentMenuPanel(
                    onImageClick = {
                        showAttachmentSheet = false
                        imagePickerLauncher.launch("image/*")
                    },
                    onFileClick = {
                        showAttachmentSheet = false
                        Toast.makeText(context, "暂不支持文件上传", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }

        // 图片查看器
        if (showImageViewer && selectedImageUrl != null) {
            FullScreenImageViewer(
                imageUrl = selectedImageUrl!!,
                onDismiss = { showImageViewer = false }
            )
        }
    }
}

// =======================
//   全 屏 图 片 查 看 器
// =======================
@Composable
fun FullScreenImageViewer(
    imageUrl: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f))
                .clickable { onDismiss() }
        ) {
            // 关闭按钮
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .statusBarsPadding()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "关闭",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            // 原图显示
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "查看原图",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 80.dp),
                contentScale = ContentScale.Fit
            )

            // 底部提示
            Text(
                text = "点击任意位置关闭",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp)
                    .navigationBarsPadding()
            )
        }
    }
}

// =======================
//   底 部 语 音 面 板
// =======================
@Composable
fun BottomVoiceRecordPanel(
    isRecording: Boolean,
    isCancelling: Boolean,
    volume: Float,
    duration: Int,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isRecording,
        enter = slideInVertically(
            initialOffsetY = { fullHeight -> fullHeight },
            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
        ) + fadeIn(tween(200)),
        exit = slideOutVertically(
            targetOffsetY = { fullHeight -> fullHeight },
            animationSpec = tween(durationMillis = 250, easing = FastOutLinearInEasing)
        ) + fadeOut(tween(200)),
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp),
            color = Color(0xFFF2F6FE),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(top = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 时长显示
                Text(
                    text = String.format("%02d:%02d", duration / 60, duration % 60),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCancelling) voiceRed else primaryBlue
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (isCancelling) "松开手指，取消发送" else "松手发送，上滑取消",
                    fontSize = 14.sp,
                    color = if (isCancelling) voiceRed else Color(0xFF8E9299),
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(24.dp))

                // 真实音量波形
                RealAudioWaveform(
                    isRecording = isRecording,
                    isCancelling = isCancelling,
                    volume = volume
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 麦克风图标
                AnimatedVisibility(visible = !isCancelling) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = voiceRed,
                        modifier = Modifier
                            .size(48.dp)
                            .background(voiceRed.copy(alpha = 0.1f), CircleShape)
                            .padding(12.dp)
                    )
                }
            }
        }
    }
}

// =======================
//   真 实 音 量 波 形
// =======================
@Composable
fun RealAudioWaveform(
    isRecording: Boolean,
    isCancelling: Boolean,
    volume: Float
) {
    val barCount = 40
    val maxBarHeight = 50f
    val minBarHeight = 4f

    val barHeights = remember(volume) {
        List(barCount) { index ->
            val positionFactor = 1f - kotlin.math.abs(index - barCount / 2) / (barCount / 2f)
            val targetHeight = minBarHeight + (maxBarHeight - minBarHeight) * volume * positionFactor
            targetHeight.coerceIn(minBarHeight, maxBarHeight)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        barHeights.forEach { targetHeight ->
            val animatedHeight by animateFloatAsState(
                targetValue = if (isRecording && !isCancelling) targetHeight else minBarHeight,
                animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing),
                label = "waveform_anim"
            )

            Box(
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .width(3.dp)
                    .height(animatedHeight.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isCancelling -> Color(0xFFB0B4BE)
                            volume > 0.7f -> voiceRed
                            else -> primaryBlue
                        }
                    )
            )
        }
    }
}

// =======================
//   顶 部 导 航 栏
// =======================
@Composable
fun ChatTopBar(onBack: () -> Unit, onMenuClick: () -> Unit) {
    Surface(color = Color.Transparent) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(60.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBackIosNew, "返回", tint = Color(0xFF1A1C1E), modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(4.dp))
            Surface(shape = CircleShape, color = skyBlue.copy(alpha = 0.15f), modifier = Modifier.size(38.dp)) {
                Icon(Icons.Default.AutoAwesome, null, tint = primaryBlue, modifier = Modifier.padding(8.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("健康助手", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.Black.copy(alpha = 0.85f))
                Text("实时在线", fontSize = 12.sp, color = primaryBlue, fontWeight = FontWeight.Medium)
            }
            IconButton(onClick = onMenuClick) {
                Icon(Icons.Default.Menu, "历史记录", tint = Color(0xFF1A1C1E), modifier = Modifier.size(26.dp))
            }
        }
    }
}

// =======================
//   底 部 输 入 栏
// =======================
@Composable
fun ChatInputBar(
    text: String,
    onTextChange: (String) -> Unit,
    isVoiceMode: Boolean,
    onVoiceModeToggle: () -> Unit,
    isRecording: Boolean,
    recordingDuration: Int,
    onRecordStart: () -> Unit,
    onRecordMove: (Boolean) -> Unit,
    onRecordEnd: (Boolean) -> Unit,
    onSend: () -> Unit,
    onAddClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
        color = Color.White,
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            // 语音/键盘切换按钮
            IconButton(onClick = onVoiceModeToggle, modifier = Modifier.size(44.dp)) {
                Crossfade(targetState = isVoiceMode, label = "input_toggle") { voiceMode ->
                    if (voiceMode) {
                        Icon(
                            Icons.Default.Keyboard,
                            "键盘",
                            tint = Color(0xFF5A5E66),
                            modifier = Modifier.size(28.dp)
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Mic,
                            "语音",
                            tint = Color(0xFF5A5E66),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .animateContentSize(animationSpec = tween(durationMillis = 200))
                    .heightIn(min = 44.dp, max = 120.dp),
                contentAlignment = Alignment.Center
            ) {
                Crossfade(targetState = isVoiceMode, label = "input_mode_switch") { voiceMode ->
                    if (voiceMode) {
                        // 语音按住说话按钮
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        onRecordStart()
                                        var shouldCancel = false
                                        do {
                                            val event = awaitPointerEvent()
                                            val pointer = event.changes.first()
                                            shouldCancel = pointer.position.y < -100f
                                            onRecordMove(shouldCancel)
                                            if (!event.changes.any { it.pressed }) break
                                        } while (true)
                                        onRecordEnd(shouldCancel)
                                    }
                                },
                            color = when {
                                isRecording -> voiceRed.copy(alpha = 0.1f)
                                else -> surfaceGray
                            },
                            shape = RoundedCornerShape(22.dp),
                            border = if (isRecording) {
                                androidx.compose.foundation.BorderStroke(1.dp, voiceRed)
                            } else null
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isRecording) {
                                        Icon(
                                            Icons.Rounded.Mic,
                                            null,
                                            tint = voiceRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = when {
                                            isRecording -> "松开 结束 (${recordingDuration}s)"
                                            else -> "按住 说话"
                                        },
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isRecording) voiceRed else Color(0xFF1A1C1E)
                                    )
                                }
                            }
                        }
                    } else {
                        // 文字输入框
                        Surface(
                            color = surfaceGray,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (text.isEmpty()) {
                                    Text("描述症状或提问...", color = Color(0xFFA0A5B0), fontSize = 15.sp)
                                }
                                BasicTextField(
                                    value = text,
                                    onValueChange = onTextChange,
                                    modifier = Modifier.fillMaxWidth(),
                                    cursorBrush = pureSkyBlue,
                                    textStyle = TextStyle(fontSize = 15.sp, color = Color.Black, lineHeight = 20.sp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // 发送/附件按钮
            Crossfade(
                targetState = !isVoiceMode && text.isNotBlank(),
                animationSpec = tween(durationMillis = 250),
                label = "send_button"
            ) { canSend ->
                if (canSend) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(primaryBlue, CircleShape)
                            .clickable { onSend() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Send,
                            "发送",
                            tint = Color.White,
                            modifier = Modifier
                                .size(20.dp)
                                .offset(x = 2.dp)
                        )
                    }
                } else {
                    IconButton(onClick = onAddClick, modifier = Modifier.size(44.dp)) {
                        Icon(
                            Icons.Default.AddCircleOutline,
                            "附件",
                            tint = Color(0xFF5A5E66),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    }
}

// =======================
//   侧 边 栏 抽 屉
// =======================
@Composable
fun HistoryDrawerContent(
    sessions: List<ChatSession>,
    currentSessionId: String,
    onNewChat: () -> Unit,
    onSessionClick: (ChatSession) -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier.width(310.dp),
        drawerShape = RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp),
        drawerContainerColor = Color(0xFFF9FAFC)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 24.dp)
                    .statusBarsPadding()
            ) {
                Text(
                    "历史会话",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1A1C1E),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(24.dp))
                Surface(
                    onClick = onNewChat,
                    shape = RoundedCornerShape(16.dp),
                    color = primaryBlue.copy(alpha = 0.08f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Add, null, tint = primaryBlue, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("新建健康问答", fontSize = 15.sp, color = primaryBlue, fontWeight = FontWeight.Bold)
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                val groupedSessions = sessions.groupBy { it.dateCategory }
                groupedSessions.forEach { (category, sessionList) ->
                    item {
                        Text(
                            category,
                            fontSize = 12.sp,
                            color = Color(0xFF8E9299),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 12.dp, top = 20.dp, bottom = 10.dp)
                        )
                    }
                    items(sessionList) { session ->
                        HistoryItem(
                            session = session,
                            isActive = session.id == currentSessionId,
                            onClick = { onSessionClick(session) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryItem(session: ChatSession, isActive: Boolean, onClick: () -> Unit) {
    val bgColor = if (isActive) primaryBlue.copy(alpha = 0.08f) else Color.Transparent
    val contentColor = if (isActive) primaryBlue else Color(0xFF333333)
    val iconTint = if (isActive) primaryBlue else Color(0xFF9AA0A6)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        color = bgColor,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Default.ChatBubbleOutline, null, tint = iconTint, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    session.title,
                    fontSize = 14.sp,
                    color = contentColor,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (session.subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        session.subtitle,
                        fontSize = 12.sp,
                        color = Color(0xFF8E9299),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (session.timeLabel.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    session.timeLabel,
                    fontSize = 11.sp,
                    color = Color(0xFF9AA0A6)
                )
            }
        }
    }
}

private fun buildDateCategory(timestamp: Long): String {
    val date = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now()
    return when (date) {
        today -> "今天"
        today.minusDays(1) -> "昨天"
        else -> "更早"
    }
}

private fun buildTimeLabel(timestamp: Long): String {
    return Instant.ofEpochMilli(timestamp)
        .atZone(ZoneId.systemDefault())
        .toLocalTime()
        .format(DateTimeFormatter.ofPattern("HH:mm"))
}

// =======================
//   消 息 气 泡 组 件
// =======================
@Composable
fun ChatBubble(
    message: ChatMessage,
    isPlaying: Boolean = false,        // 新增
    playProgress: Float = 0f,          // 新增
    onVoiceClick: () -> Unit = {},
    onImageClick: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!message.isUser) {
            Surface(
                shape = CircleShape,
                color = primaryBlue,
                modifier = Modifier
                    .size(36.dp)
                    .padding(end = 8.dp)
            ) {
                Icon(
                    Icons.Default.AutoAwesome,
                    null,
                    tint = Color.White,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        Column(
            horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
        ) {
            when {
                // 语音消息
                message.isVoice -> {
                    VoiceBubble(
                        duration = message.voiceDuration,
                        isUser = message.isUser,
                        isPlaying = isPlaying,           // 传递播放状态
                        playProgress = playProgress,      // 传递进度
                        onClick = onVoiceClick            // 点击播放
                    )
                }
                // 图片消息
                message.isImage && message.imageUrl != null -> {
                    ImageBubble(
                        imageUrl = message.imageUrl,
                        text = message.text,
                        isUser = message.isUser,
                        onImageClick = onImageClick
                    )
                }
                // 文字消息
                else -> {
                    TextBubble(text = message.text, isUser = message.isUser)
                }
            }
        }
    }
}

// =======================
//   语 音 气 泡
// =======================
// ChatScreen.kt

@Composable
fun VoiceBubble(
    duration: Int,
    isUser: Boolean,
    isPlaying: Boolean = false,           // 新增：是否正在播放
    playProgress: Float = 0f,             // 新增：播放进度
    onClick: () -> Unit
) {
    val formattedDuration = String.format("%d\"", duration)

    // 播放时的动态颜色
    val waveColor = when {
        isPlaying -> if (isUser) Color.White else Color(0xFF3B7DFF)
        else -> if (isUser) Color.White.copy(alpha = 0.6f) else Color(0xFF3B7DFF).copy(alpha = 0.4f)
    }

    Surface(
        modifier = Modifier
            .widthIn(min = 80.dp, max = 200.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = if (isUser) 20.dp else 4.dp,
            bottomEnd = if (isUser) 4.dp else 20.dp
        ),
        color = if (isUser) Color(0xFF3B7DFF) else Color.White,
        shadowElevation = if (isUser) 0.dp else 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 播放/暂停图标
            Crossfade(targetState = isPlaying, label = "play_icon") { playing ->
                Icon(
                    imageVector = if (playing) Icons.Default.Pause else Icons.Rounded.Mic,
                    contentDescription = if (playing) "暂停" else "播放",
                    tint = if (isUser) Color.White else Color(0xFF3B7DFF),
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // 动态波形 - 播放时根据进度高亮
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val barCount = 20
                val activeBars = if (isPlaying) {
                    (barCount * playProgress).toInt().coerceIn(1, barCount)
                } else 0

                repeat(barCount) { index ->
                    val isActive = isPlaying && index < activeBars
                    val height = remember { Random.nextInt(4, 16).dp }

                    // 播放时的动画效果
                    val animatedHeight by animateDpAsState(
                        targetValue = if (isActive) {
                            // 播放时波动效果
                            (Random.nextInt(6, 20)).dp
                        } else height,
                        animationSpec = tween(durationMillis = 150),
                        label = "wave_anim"
                    )

                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(animatedHeight)
                            .clip(CircleShape)
                            .background(
                                if (isActive) waveColor.copy(alpha = 0.9f)
                                else waveColor.copy(alpha = 0.3f)
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // 时长
            Text(
                text = formattedDuration,
                fontSize = 12.sp,
                color = if (isUser) Color.White.copy(alpha = 0.8f) else Color(0xFF8E9299)
            )
        }
    }
}

// =======================
//   图 片 气 泡
// =======================
@Composable
fun ImageBubble(
    imageUrl: String,
    text: String,
    isUser: Boolean,
    onImageClick: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .widthIn(max = 280.dp)
            .clickable { onImageClick(imageUrl) },
        shape = RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = if (isUser) 20.dp else 4.dp,
            bottomEnd = if (isUser) 4.dp else 20.dp
        ),
        color = if (isUser) primaryBlue else Color.White,
        shadowElevation = if (isUser) 0.dp else 4.dp
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = "聊天图片",
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
                    contentScale = ContentScale.Crop
                )

                Icon(
                    imageVector = Icons.Rounded.ZoomIn,
                    contentDescription = "点击查看大图",
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(20.dp)
                        .background(
                            color = Color.Black.copy(alpha = 0.4f),
                            shape = CircleShape
                        )
                        .padding(4.dp)
                )
            }

            if (text.isNotBlank() && !text.startsWith("[")) {
                Text(
                    text = text,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    color = if (isUser) Color.White else Color.Black.copy(alpha = 0.85f),
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
            }
        }
    }
}

// =======================
//   文 字 气 泡
// =======================
@Composable
fun TextBubble(text: String, isUser: Boolean) {
    Surface(
        modifier = Modifier.widthIn(max = 260.dp),
        shape = RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = if (isUser) 20.dp else 4.dp,
            bottomEnd = if (isUser) 4.dp else 20.dp
        ),
        color = if (isUser) primaryBlue else Color.White,
        shadowElevation = if (isUser) 0.dp else 4.dp
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            color = if (isUser) Color.White else Color.Black.copy(alpha = 0.85f),
            fontSize = 15.sp,
            lineHeight = 22.sp
        )
    }
}

// =======================
//   附 件 菜 单
// =======================
@Composable
fun AttachmentMenuPanel(onImageClick: () -> Unit, onFileClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 48.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        AttachmentItem(Icons.Rounded.Image, "相册/拍照", primaryBlue, onImageClick)
        AttachmentItem(Icons.Rounded.Folder, "上传文件", Color(0xFFF5A623), onFileClick)
    }
}

@Composable
fun AttachmentItem(icon: ImageVector, text: String, color: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
        ) { onClick() }
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            modifier = Modifier.size(60.dp),
            shadowElevation = 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = text, tint = color, modifier = Modifier.size(28.dp))
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(text, fontSize = 12.sp, color = Color(0xFF5A5E66), fontWeight = FontWeight.Medium)
    }
}
