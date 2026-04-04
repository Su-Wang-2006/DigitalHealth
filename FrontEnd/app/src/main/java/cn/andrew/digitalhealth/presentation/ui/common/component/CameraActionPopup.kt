package cn.andrew.digitalhealth.presentation.ui.common.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import cn.andrew.digitalhealth.presentation.ui.theme.BrandBlue
import cn.andrew.digitalhealth.presentation.ui.theme.LightBlueHeader
import kotlinx.coroutines.delay

@Composable
fun CameraActionPopup(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickImage: () -> Unit,
    onPickPdf: () -> Unit
) {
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
                    .offset(y = (-100).dp),
                contentAlignment = Alignment.BottomCenter
            ) {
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
    val slideOffset by animateOffsetAsState(
        targetValue = if (visible) Offset(0f, 0f) else slideDirection.initialOffset(),
        animationSpec = tween(
            durationMillis = if (visible) 300 else 250,
            easing = FastOutSlowInEasing
        ),
        label = "slideOffset"
    )

    var scaleTarget by remember { mutableStateOf(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            scaleTarget = 0.9f
            delay(50)
            scaleTarget = 1.15f
            delay(100)
            scaleTarget = 1f
        } else {
            scaleTarget = 0f
        }
    }

    val scale by animateFloatAsState(
        targetValue = scaleTarget,
        animationSpec = if (visible) spring(stiffness = 500f) else tween(200),
        label = "bounceScale"
    )

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(200),
        label = "alpha"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (isPressed) 0.9f else 1f, label = "pressScale")

    Box(
        modifier = modifier
            .graphicsLayer {
                translationX = slideOffset.x
                translationY = slideOffset.y
                scaleX = scale * pressScale
                scaleY = scale * pressScale
                this.alpha = alpha
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                if (visible) onClick()
            }
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color.White, LightBlueHeader))),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
            ) {
                Icon(icon, label, tint = BrandBlue, modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(2.dp))
                Text(label, color = BrandBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private enum class SlideDirection { Left, Right, Bottom }

private fun SlideDirection.initialOffset(): Offset = when (this) {
    SlideDirection.Left -> Offset(-80f, 0f)
    SlideDirection.Right -> Offset(80f, 0f)
    SlideDirection.Bottom -> Offset(0f, 80f)
}
