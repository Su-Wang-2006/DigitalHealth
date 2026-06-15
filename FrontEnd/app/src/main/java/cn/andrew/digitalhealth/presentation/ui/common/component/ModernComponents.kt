package cn.andrew.digitalhealth.presentation.ui.common.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.andrew.digitalhealth.presentation.ui.theme.BrandGreen
import cn.andrew.digitalhealth.presentation.ui.theme.TextPrimary
import cn.andrew.digitalhealth.presentation.ui.theme.TextSoft
import cn.andrew.digitalhealth.presentation.ui.theme.ThemeBlue
import cn.andrew.digitalhealth.presentation.ui.theme.ThemeBlueStrong

private val EnterpriseBackground = Color(0xFFF6F8FB)
private val EnterpriseCardBorder = Color(0xFFE6EBF2)
private val EnterpriseIconSurface = Color(0xFFEEF5FF)

@Composable
fun ModernPageScaffold(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EnterpriseBackground)
    ) {
        ModernAmbientBackground(topWash = animated)
        content()
    }
}

@Composable
fun ModernAmbientBackground(
    modifier: Modifier = Modifier,
    topWash: Boolean = true
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    EnterpriseBackground,
                    Color(0xFFF9FBFE),
                    EnterpriseBackground
                )
            )
        )

        if (topWash) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0x06256BEB),
                        Color(0x0320C7A4),
                        Color.Transparent
                    )
                ),
                topLeft = Offset.Zero,
                size = Size(size.width, size.height * 0.12f)
            )
        }
    }
}

@Composable
fun ModernCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(22.dp),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, EnterpriseCardBorder),
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White, Color(0xFFFBFCFF), Color(0xFFF8FAFE))
                    )
                )
                .padding(contentPadding)
        ) {
            content()
        }
    }
}

@Composable
fun ModernGlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit
) {
    ModernCard(
        modifier = modifier,
        shape = shape,
        contentPadding = contentPadding,
        content = content
    )
}

@Composable
fun ModernIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = ThemeBlueStrong,
    background: Color = EnterpriseIconSurface,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color.White, background)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.48f))
    }
}

@Composable
fun ModernInfoPill(
    text: String,
    modifier: Modifier = Modifier,
    contentColor: Color = ThemeBlueStrong,
    background: Color = EnterpriseIconSurface
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = background,
        border = BorderStroke(1.dp, EnterpriseCardBorder)
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun ModernSectionHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    action: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (icon != null) {
            ModernIconBadge(icon = icon)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, fontSize = 12.sp, color = TextSoft, lineHeight = 17.sp)
            }
        }
        action?.invoke(this)
    }
}

@Composable
fun ModernIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = ThemeBlueStrong,
    background: Color = ThemeBlue.copy(alpha = 0.10f)
) {
    ModernIconTile(
        icon = icon,
        modifier = modifier,
        tint = tint,
        background = background,
        size = 36.dp
    )
}

@Composable
fun ModernGradientAction(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val alpha = if (enabled) 1f else 0.46f
    Surface(
        modifier = modifier
            .heightIn(min = 46.dp)
            .graphicsLayer(
                scaleX = if (isPressed) 0.975f else 1f,
                scaleY = if (isPressed) 0.975f else 1f,
                alpha = alpha
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.36f)),
        shadowElevation = if (enabled) 5.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0E49C8), ThemeBlue, BrandGreen)
                    )
                )
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.size(7.dp))
            }
            Text(text, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ModernEmptyHint(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    ModernCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 24.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ModernIconTile(
                icon = icon,
                size = 76.dp,
                background = EnterpriseIconSurface
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(title, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(subtitle, color = TextSoft, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}
