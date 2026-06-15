package cn.andrew.digitalhealth.presentation.ui.common.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import coil.compose.AsyncImage
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.*
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Text
import cn.andrew.digitalhealth.core.network.NetworkConfig.BASE_URL
import cn.andrew.digitalhealth.presentation.ui.theme.BorderLight
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceBlueTint
import cn.andrew.digitalhealth.presentation.ui.theme.TextPrimaryAlt
import cn.andrew.digitalhealth.presentation.ui.theme.TextQuaternary
import cn.andrew.digitalhealth.presentation.ui.theme.TextSecondary
import cn.andrew.digitalhealth.presentation.ui.theme.ThemeBlue as ThemeBlueToken
import cn.andrew.digitalhealth.presentation.ui.theme.ThemeBlueStrong
import cn.andrew.digitalhealth.presentation.ui.theme.BrandGreen
import java.util.Calendar

val ThemeBlue = ThemeBlueToken
val TextMain = TextPrimaryAlt
val TextSub = TextSecondary
val GlowColor = ThemeBlueToken.copy(alpha = 0.4f)

// ==========================================
// 2. 公共 UI 组件
// ==========================================

@Composable
fun BottomNavItem(title: String, icon: ImageVector, isSelected: Boolean, onClick: () -> Unit) {
    val animatedOffset by animateDpAsState(if (isSelected) (-4).dp else 0.dp)
    val color by animateColorAsState(if (isSelected) ThemeBlueToken else TextSub)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.94f
            isSelected -> 1.12f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bottomNavScale"
    )

    Column(
        modifier = Modifier
            .offset(y = animatedOffset)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (isSelected) ThemeBlueToken.copy(alpha = 0.10f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier
                    .size(25.dp)
                    .graphicsLayer(scaleX = scale, scaleY = scale)
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = title,
            fontSize = 12.sp,
            color = color,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun UserAvatarItem(
    name: String,
    isSelected: Boolean,
    avatarUrl: String? = null,
    onClick: () -> Unit = {}
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "avatarPressScale"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else TextQuaternary,
        label = "text"
    )

    // 布局结构
    Surface(
        modifier = Modifier
            .height(42.dp)
            .wrapContentWidth()
            .graphicsLayer(scaleX = pressScale, scaleY = pressScale)
            .clickable(
                interactionSource = interactionSource,
                indication = null, // 去掉涟漪
                onClick = onClick
            ),
        shape = RoundedCornerShape(21.dp), // 胶囊圆角
        color = Color.Transparent,
        border = BorderStroke(1.dp, if (isSelected) Color.Transparent else Color(0xFFE6EBF2)),
        // 选中时提升阴影，未选中时保持轻微层次
        shadowElevation = if (isSelected) 7.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .background(
                    if (isSelected) {
                        Brush.horizontalGradient(listOf(ThemeBlueStrong, ThemeBlueToken, BrandGreen))
                    } else {
                        Brush.horizontalGradient(listOf(Color.White, Color.White))
                    }
                )
                .padding(start = 4.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 头像框：固定样式，不再提取姓名首字
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.White.copy(alpha = 0.92f) else SurfaceBlueTint),
                contentAlignment = Alignment.Center
            ) {
                if (!avatarUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = "${BASE_URL}$avatarUrl",
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    // 没有头像时，显示统一用户图标
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = ThemeBlueStrong // 固定蓝色图标
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // 直接显示全名
            Text(
                text = name,
                fontSize = 15.sp,
                color = contentColor,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = 0.sp
            )
        }
    }
}

@Composable
fun MenuCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE6EBF2)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        content = content
    )
}

@Composable
fun MenuItemRow(icon: ImageVector, title: String, value: String) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "menuRowScale"
    )
    val rowBg by animateColorAsState(
        targetValue = if (isPressed) SurfaceBlueTint.copy(alpha = 0.55f) else Color.Transparent,
        label = "menuRowBg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (rowBg == Color.Transparent) {
                    Brush.horizontalGradient(listOf(Color.White, Color.White))
                } else {
                    Brush.horizontalGradient(listOf(rowBg, Color.White))
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = ThemeBlueToken, modifier = Modifier.size(24.dp))
        Text("  $title", modifier = Modifier.weight(1f), fontSize = 16.sp)
        if (value.isNotEmpty()) Text(value, fontSize = 14.sp, color = TextSub)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = BorderLight)
    }
}

/**
 * 从生日字符串计算年龄。
 * 支持格式：`yyyy年MM月dd日` 或 `yyyy-MM-dd`
 */
fun calculateAge(birthday: String): Int {
    return try {
        val year = birthday.substring(0, 4).toInt()
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        currentYear - year
    } catch (e: Exception) {
        0
    }
}


