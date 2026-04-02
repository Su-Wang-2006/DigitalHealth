package cn.andrew.digitalhealth.ui.screen.component

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun CameraPopup(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,   // 拍照
    onPickImage: () -> Unit,   // 选图
    onPickPdf: () -> Unit      // 选PDF
) {
    // 背景淡入淡出 (保持 300ms)
    val bgAlpha by animateFloatAsState(
        targetValue = if (isVisible) 0.7f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "bgAlpha"
    )

    if (bgAlpha > 0f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = bgAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .padding(bottom = 100.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                // 拍照：恢复你原本的左侧布局
                SlideButton(
                    visible = isVisible,
                    icon = Icons.Default.CameraAlt,
                    label = "拍照",
                    slideDirection = SlideDirection.Left,
                    modifier = Modifier.offset(x = (-100).dp, y = (-10).dp),
                    onClick = {
                        onTakePhoto()
                        onDismiss()
                    }
                )

                // 图片：恢复你原本的下方布局
                SlideButton(
                    visible = isVisible,
                    icon = Icons.Default.PhotoLibrary,
                    label = "图片",
                    slideDirection = SlideDirection.Bottom,
                    modifier = Modifier.offset(x = 0.dp, y = (-70).dp),
                    onClick = {
                        onPickImage()
                        onDismiss()
                    }
                )

                // 文档：恢复你原本的右侧布局
                SlideButton(
                    visible = isVisible,
                    icon = Icons.Default.PictureAsPdf,
                    label = "文档",
                    slideDirection = SlideDirection.Right,
                    modifier = Modifier.offset(x = 100.dp, y = (-10).dp),
                    onClick = {
                        onPickPdf()
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun SlideButton(
    visible: Boolean,
    icon: ImageVector,
    label: String,
    slideDirection: SlideDirection,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    // 1. 位移动画：恢复最初的小距离位移
    // 修复：把退出时的 duration 从 0 改为 250，这样收回时才丝滑
    val slideOffset by animateOffsetAsState(
        targetValue = if (visible) Offset(0f, 0f) else slideDirection.initialOffset(),
        animationSpec = tween(
            durationMillis = if (visible) 300 else 250,
            easing = FastOutSlowInEasing
        ),
        label = "slideOffset"
    )

    // 2. 抖动逻辑：完全复刻你给的阶梯式动画
    var scaleTarget by remember { mutableStateOf(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            // 这里就是你想要的“点进来抖一下”的灵魂
            scaleTarget = 0.9f
            delay(50)
            scaleTarget = 1.15f
            delay(100)
            scaleTarget = 1f
        } else {
            // 退出时缩小，配合位移收回
            scaleTarget = 0f
        }
    }

    val scale by animateFloatAsState(
        targetValue = scaleTarget,
        animationSpec = if (visible) spring(stiffness = 500f) else tween(200),
        label = "bounceScale"
    )

    // 3. 透明度动画：防止退出时太生硬
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(200)
    )

    // 4. 点击态缩放
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (isPressed) 0.9f else 1f)

    Box(
        modifier = modifier
            .graphicsLayer {
                translationX = slideOffset.x
                translationY = slideOffset.y
                scaleX = scale * pressScale
                scaleY = scale * pressScale
                this.alpha = alpha // 增加透明度变化
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                if (visible) onClick()
            }
    ) {
        // 按钮 UI
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(listOf(Color.White, Color(0xFFE5EEFF)))
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(icon, label, tint = Color(0xFF4A80FF), modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(2.dp))
                Text(label, color = Color(0xFF4A80FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/* ---------------- 恢复最初的小偏移方向 ---------------- */
private enum class SlideDirection { Left, Right, Bottom }

private fun SlideDirection.initialOffset(): Offset = when (this) {
    // 恢复你最开始给的 80f 微调位移
    SlideDirection.Left  -> Offset(-80f, 0f)
    SlideDirection.Right -> Offset(80f, 0f)
    SlideDirection.Bottom -> Offset(0f, 80f)
}