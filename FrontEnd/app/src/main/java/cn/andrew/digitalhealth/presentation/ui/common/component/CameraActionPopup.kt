package cn.andrew.digitalhealth.presentation.ui.common.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.andrew.digitalhealth.presentation.ui.theme.BrandBlue
import cn.andrew.digitalhealth.presentation.ui.theme.BrandGreen

@Composable
fun CameraActionPopup(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickImage: () -> Unit,
    onPickPdf: () -> Unit
) {
    val bgAlpha by animateFloatAsState(
        targetValue = if (isVisible) 0.42f else 0f,
        animationSpec = tween(durationMillis = 240),
        label = "cameraPopupScrim"
    )
    val sheetOffset by animateFloatAsState(
        targetValue = if (isVisible) 0f else 80f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "cameraPopupSheet"
    )

    if (bgAlpha > 0f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = bgAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = sheetOffset
                        alpha = bgAlpha / 0.42f
                    }
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Color.White)
                    .clickable(enabled = false) {}
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 38.dp, height = 4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFE1E7F0))
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "上传健康档案",
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF1A1C1E),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "选择一种方式添加报告，系统会自动解析整理",
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF7A8292),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                UploadActionRow(
                    icon = Icons.Default.CameraAlt,
                    title = "拍照上传",
                    subtitle = "直接拍摄体检单、病历或报告",
                    onClick = {
                        onTakePhoto()
                        onDismiss()
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                UploadActionRow(
                    icon = Icons.Default.PhotoLibrary,
                    title = "选择图片",
                    subtitle = "从相册选择已保存的报告图片",
                    onClick = {
                        onPickImage()
                        onDismiss()
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                UploadActionRow(
                    icon = Icons.Default.PictureAsPdf,
                    title = "选择文档",
                    subtitle = "上传 PDF 文档并进入智能解析",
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
private fun UploadActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (isPressed) 0.985f else 1f, label = "uploadActionPress")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .graphicsLayer(scaleX = pressScale, scaleY = pressScale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE6EBF2)),
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(listOf(Color.White, Color(0xFFF8FAFE))))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(BrandBlue, BrandGreen))),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color(0xFF1A1C1E), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(3.dp))
                Text(subtitle, color = Color(0xFF7A8292), fontSize = 12.sp)
            }
        }
    }
}
