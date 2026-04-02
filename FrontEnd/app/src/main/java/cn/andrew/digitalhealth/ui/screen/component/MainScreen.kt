package cn.andrew.digitalhealth.ui.screen.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import cn.andrew.digitalhealth.data.network.RetrofitClient.BASE_URL
import java.util.Calendar

// ==========================================
// 1. 全局样式颜色定义
// ==========================================
val ThemeBlue = Color(0xFF4A80FF)
val ThemeBlueGradient = listOf(Color(0xFF6E9BFF), Color(0xFF4A80FF))
val MembershipGradient = listOf(Color(0xFF6B95FF), Color(0xFF88A9FF))
val TabActiveBg = listOf(Color(0xFFFFFFFF), Color(0xFFF8FAFF))
val TabBarBg = Color(0xFFEDF2F9)
val TextMain = Color(0xFF1D2129)
val TextSub = Color(0xFF86909C)
val PremiumBlueGradient = listOf(Color(0xFF2D62FF), Color(0xFF00C2FF))
val GlowColor = Color(0xFF4A80FF).copy(alpha = 0.4f)

// ==========================================
// 2. 公共 UI 组件库
// ==========================================

@Composable
fun BottomNavItem(title: String, icon: ImageVector, isSelected: Boolean, onClick: () -> Unit) {
    val animatedOffset by animateDpAsState(if (isSelected) (-4).dp else 0.dp)
    val scale by animateFloatAsState(if (isSelected) 1.12f else 1.0f)
    val color by animateColorAsState(if (isSelected) ThemeBlue else TextSub)

    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier
                .size(26.dp)
                .offset(y = animatedOffset)
                .graphicsLayer(scaleX = scale, scaleY = scale)
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = title,
            fontSize = 12.sp,
            color = color,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .width(if (isSelected) 10.dp else 0.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(ThemeBlue)
                .animateContentSize()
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
    // --- 1. 颜色与动效配置 ---
    // 容器背景：选中深蓝，未选中纯白
    val containerBgColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFF2D62FF) else Color.White,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "bg"
    )

    // 文字颜色：选中纯白，未选中深灰色
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color(0xFF4A5568),
        label = "text"
    )

    // --- 2. 布局结构 ---
    Surface(
        modifier = Modifier
            .height(42.dp)
            .wrapContentWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null, // 去掉涟漪
                onClick = onClick
            ),
        shape = RoundedCornerShape(21.dp), // 完美胶囊圆角
        color = containerBgColor,
        // 选中时有明显的浮动感，未选中时有极其微弱的边界投影
        shadowElevation = if (isSelected) 6.dp else 2.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // --- 3. 头像框：固定样式，不再提取姓氏 ---
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF0F5FF)), // 固定的浅蓝底色
                contentAlignment = Alignment.Center
            ) {
                if (!avatarUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = "${BASE_URL}$avatarUrl",
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    // 没有头像时，显示统一的高级用户图标
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = Color(0xFF2D62FF) // 固定蓝色图标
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
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
fun MenuCard(content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White), content = content)
}

@Composable
fun MenuItemRow(icon: ImageVector, title: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().clickable { }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = ThemeBlue, modifier = Modifier.size(24.dp))
        Text("  $title", modifier = Modifier.weight(1f), fontSize = 16.sp)
        if (value.isNotEmpty()) Text(value, fontSize = 14.sp, color = TextSub)
        Icon(Icons.Default.KeyboardArrowRight, null, tint = Color(0xFFD0D0D0))
    }
}

/**
 * 【新增】从生日字符串计算年龄
 * 支持格式：yyyy年MM月dd日 或 yyyy-MM-dd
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