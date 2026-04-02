package cn.andrew.digitalhealth.presentation.view.component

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
import cn.andrew.digitalhealth.core.network.RetrofitClient.BASE_URL
import java.util.Calendar

// ==========================================
// 1. 鍏ㄥ眬鏍峰紡棰滆壊瀹氫箟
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
// 2. 鍏叡 UI 缁勪欢搴?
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
    // --- 1. 棰滆壊涓庡姩鏁堥厤缃?---
    // 瀹瑰櫒鑳屾櫙锛氶€変腑娣辫摑锛屾湭閫変腑绾櫧
    val containerBgColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFF2D62FF) else Color.White,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "bg"
    )

    // 鏂囧瓧棰滆壊锛氶€変腑绾櫧锛屾湭閫変腑娣辩伆鑹?
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color(0xFF4A5568),
        label = "text"
    )

    // --- 2. 甯冨眬缁撴瀯 ---
    Surface(
        modifier = Modifier
            .height(42.dp)
            .wrapContentWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null, // 鍘绘帀娑熸吉
                onClick = onClick
            ),
        shape = RoundedCornerShape(21.dp), // 瀹岀編鑳跺泭鍦嗚
        color = containerBgColor,
        // 閫変腑鏃舵湁鏄庢樉鐨勬诞鍔ㄦ劅锛屾湭閫変腑鏃舵湁鏋佸叾寰急鐨勮竟鐣屾姇褰?
        shadowElevation = if (isSelected) 6.dp else 2.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // --- 3. 澶村儚妗嗭細鍥哄畾鏍峰紡锛屼笉鍐嶆彁鍙栧姘?---
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF0F5FF)), // 鍥哄畾鐨勬祬钃濆簳鑹?
                contentAlignment = Alignment.Center
            ) {
                if (!avatarUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = "${BASE_URL}$avatarUrl",
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    // 娌℃湁澶村儚鏃讹紝鏄剧ず缁熶竴鐨勯珮绾х敤鎴峰浘鏍?
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = Color(0xFF2D62FF) // 鍥哄畾钃濊壊鍥炬爣
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // 鐩存帴鏄剧ず鍏ㄥ悕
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
 * 銆愭柊澧炪€戜粠鐢熸棩瀛楃涓茶绠楀勾榫?
 * 鏀寔鏍煎紡锛歽yyy骞碝M鏈坉d鏃?鎴?yyyy-MM-dd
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

