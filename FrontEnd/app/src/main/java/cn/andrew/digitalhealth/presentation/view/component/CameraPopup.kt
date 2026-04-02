package cn.andrew.digitalhealth.presentation.view.component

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
    onTakePhoto: () -> Unit,   // 鎷嶇収
    onPickImage: () -> Unit,   // 閫夊浘
    onPickPdf: () -> Unit      // 閫塒DF
) {
    // 鑳屾櫙娣″叆娣″嚭 (淇濇寔 300ms)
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
                // 鎷嶇収锛氭仮澶嶄綘鍘熸湰鐨勫乏渚у竷灞€
                SlideButton(
                    visible = isVisible,
                    icon = Icons.Default.CameraAlt,
                    label = "鎷嶇収",
                    slideDirection = SlideDirection.Left,
                    modifier = Modifier.offset(x = (-100).dp, y = (-10).dp),
                    onClick = {
                        onTakePhoto()
                        onDismiss()
                    }
                )

                // 鍥剧墖锛氭仮澶嶄綘鍘熸湰鐨勪笅鏂瑰竷灞€
                SlideButton(
                    visible = isVisible,
                    icon = Icons.Default.PhotoLibrary,
                    label = "鍥剧墖",
                    slideDirection = SlideDirection.Bottom,
                    modifier = Modifier.offset(x = 0.dp, y = (-70).dp),
                    onClick = {
                        onPickImage()
                        onDismiss()
                    }
                )

                // 鏂囨。锛氭仮澶嶄綘鍘熸湰鐨勫彸渚у竷灞€
                SlideButton(
                    visible = isVisible,
                    icon = Icons.Default.PictureAsPdf,
                    label = "鏂囨。",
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
    // 1. 浣嶇Щ鍔ㄧ敾锛氭仮澶嶆渶鍒濈殑灏忚窛绂讳綅绉?
    // 淇锛氭妸閫€鍑烘椂鐨?duration 浠?0 鏀逛负 250锛岃繖鏍锋敹鍥炴椂鎵嶄笣婊?
    val slideOffset by animateOffsetAsState(
        targetValue = if (visible) Offset(0f, 0f) else slideDirection.initialOffset(),
        animationSpec = tween(
            durationMillis = if (visible) 300 else 250,
            easing = FastOutSlowInEasing
        ),
        label = "slideOffset"
    )

    // 2. 鎶栧姩閫昏緫锛氬畬鍏ㄥ鍒讳綘缁欑殑闃舵寮忓姩鐢?
    var scaleTarget by remember { mutableStateOf(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            // 杩欓噷灏辨槸浣犳兂瑕佺殑鈥滅偣杩涙潵鎶栦竴涓嬧€濈殑鐏甸瓊
            scaleTarget = 0.9f
            delay(50)
            scaleTarget = 1.15f
            delay(100)
            scaleTarget = 1f
        } else {
            // 閫€鍑烘椂缂╁皬锛岄厤鍚堜綅绉绘敹鍥?
            scaleTarget = 0f
        }
    }

    val scale by animateFloatAsState(
        targetValue = scaleTarget,
        animationSpec = if (visible) spring(stiffness = 500f) else tween(200),
        label = "bounceScale"
    )

    // 3. 閫忔槑搴﹀姩鐢伙細闃叉閫€鍑烘椂澶敓纭?
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(200)
    )

    // 4. 鐐瑰嚮鎬佺缉鏀?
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
                this.alpha = alpha // 澧炲姞閫忔槑搴﹀彉鍖?
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                if (visible) onClick()
            }
    ) {
        // 鎸夐挳 UI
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

/* ---------------- 鎭㈠鏈€鍒濈殑灏忓亸绉绘柟鍚?---------------- */
private enum class SlideDirection { Left, Right, Bottom }

private fun SlideDirection.initialOffset(): Offset = when (this) {
    // 鎭㈠浣犳渶寮€濮嬬粰鐨?80f 寰皟浣嶇Щ
    SlideDirection.Left  -> Offset(-80f, 0f)
    SlideDirection.Right -> Offset(80f, 0f)
    SlideDirection.Bottom -> Offset(0f, 80f)
}

