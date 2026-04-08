package cn.andrew.digitalhealth.presentation.ui.auth.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import cn.andrew.digitalhealth.presentation.ui.auth.state.AuthEffect
import cn.andrew.digitalhealth.presentation.ui.theme.BrandBlue
import cn.andrew.digitalhealth.presentation.ui.theme.BrandBlueSoft
import cn.andrew.digitalhealth.presentation.ui.theme.PureBrandBlue
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceCard
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceGraySoft
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceInfoSoft
import cn.andrew.digitalhealth.presentation.ui.theme.TextPrimary
import cn.andrew.digitalhealth.presentation.ui.theme.TextQuaternary
import cn.andrew.digitalhealth.presentation.ui.theme.TextSecondary
import cn.andrew.digitalhealth.presentation.viewmodel.AuthViewModel

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onGoToRegister: () -> Unit,
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val uiState by authViewModel.uiState.collectAsState()

    LaunchedEffect(authViewModel) {
        authViewModel.effect.collect { effect ->
            if (effect is AuthEffect.NavigateToHome) {
                onLoginSuccess()
            }
        }
    }

    AuthScaffold(
        eyebrow = "DIGITAL HEALTH",
        title = "欢迎回来",
        subtitle = "登录后继续查看健康画像、健康档案与实时问答。",
        cardTitle = "账号密码登录",
        footerText = "还没有账号？",
        footerAction = "立即注册",
        onFooterClick = onGoToRegister,
        errorMessage = uiState.errorMessage,
        onDismissError = authViewModel::clearError,
        primaryButton = {
            AuthPrimaryButton(
                text = if (uiState.isLoading) "登录中..." else "登录",
                loading = uiState.isLoading,
                onClick = authViewModel::performLogin
            )
        },
        secondaryRow = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("忘记密码", color = TextSecondary, fontSize = 13.sp)
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(TextSecondary.copy(alpha = 0.4f))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("使用手机号快速登录", color = TextSecondary, fontSize = 13.sp)
            }
        }
    ) {
        AuthInputItem(
            onValueChange = authViewModel::onPhoneChanged,
            text = uiState.phone,
            hint = "请输入手机号",
            label = "手机号",
            icon = Icons.Default.PhoneIphone
        )

        Spacer(Modifier.height(16.dp))

        AuthInputItem(
            onValueChange = authViewModel::onPasswordChanged,
            text = uiState.password,
            hint = "请输入密码",
            label = "密码",
            icon = Icons.Default.Lock,
            isPassword = true
        )
    }
}

@Composable
fun RegisterScreen(
    onRegisterSuccess: () -> Unit,
    onBack: () -> Unit,
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val uiState by authViewModel.uiState.collectAsState()

    LaunchedEffect(authViewModel) {
        authViewModel.effect.collect { effect ->
            if (effect is AuthEffect.NavigateToProfileSetup) {
                onRegisterSuccess()
            }
        }
    }

    AuthScaffold(
        eyebrow = "NEW ACCOUNT",
        title = "创建账号",
        subtitle = "注册后即可录入成员信息，开始建立你的健康档案。",
        cardTitle = "手机号注册",
        footerText = "已经有账号？",
        footerAction = "返回登录",
        onFooterClick = onBack,
        errorMessage = uiState.errorMessage,
        onDismissError = authViewModel::clearError,
        primaryButton = {
            AuthPrimaryButton(
                text = if (uiState.isLoading) "注册中..." else "同意并继续",
                loading = uiState.isLoading,
                onClick = authViewModel::performRegister
            )
        },
        secondaryRow = {
            Surface(
                color = SurfaceInfoSoft,
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = BrandBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "继续即表示你同意基础使用协议与隐私说明",
                        color = TextQuaternary,
                        fontSize = 12.sp
                    )
                }
            }
        }
    ) {
        AuthInputItem(
            onValueChange = authViewModel::onPhoneChanged,
            text = uiState.phone,
            hint = "请输入手机号",
            label = "手机号",
            icon = Icons.Default.PhoneIphone
        )

        Spacer(Modifier.height(16.dp))

        AuthInputItem(
            onValueChange = authViewModel::onPasswordChanged,
            text = uiState.password,
            hint = "设置登录密码",
            label = "密码",
            icon = Icons.Default.Lock,
            isPassword = true
        )

        Spacer(Modifier.height(16.dp))

        AuthInputItem(
            onValueChange = authViewModel::onConfirmPasswordChanged,
            text = uiState.confirmPassword,
            hint = "再次输入密码",
            label = "确认密码",
            icon = Icons.Default.Shield,
            isPassword = true
        )
    }
}

@Composable
private fun AuthScaffold(
    eyebrow: String,
    title: String,
    subtitle: String,
    cardTitle: String,
    footerText: String,
    footerAction: String,
    onFooterClick: () -> Unit,
    errorMessage: String?,
    onDismissError: () -> Unit,
    primaryButton: @Composable () -> Unit,
    secondaryRow: @Composable () -> Unit,
    formContent: @Composable () -> Unit
) {
    AuthErrorDialog(
        errorMessage = errorMessage,
        onDismiss = onDismissError
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF4F8FF),
                        Color(0xFFE6F0FF),
                        Color(0xFFFFFFFF)
                    )
                )
            )
    ) {
        AuthBackgroundArtwork()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp)
        ) {
            AuthHero(
                eyebrow = eyebrow,
                title = title,
                subtitle = subtitle
            )

            Spacer(modifier = Modifier.height(22.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(32.dp),
                color = SurfaceCard.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.75f)),
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 24.dp)
                ) {
                    Text(
                        text = cardTitle,
                        color = TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "为保护你的健康数据，认证后才可继续访问。",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    formContent()

                    Spacer(modifier = Modifier.height(24.dp))

                    primaryButton()

                    Spacer(modifier = Modifier.height(16.dp))

                    secondaryRow()
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = footerText,
                    color = TextSecondary,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = footerAction,
                    color = BrandBlue,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onFooterClick() }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun AuthHero(
    eyebrow: String,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.White.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.9f))
        ) {
            Text(
                text = eyebrow,
                color = BrandBlue,
                fontSize = 11.sp,
                letterSpacing = 1.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = title,
            color = TextPrimary,
            fontSize = 34.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = subtitle,
            color = TextQuaternary,
            fontSize = 15.sp,
            lineHeight = 24.sp
        )
    }
}

@Composable
private fun AuthBackgroundArtwork() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    BrandBlueSoft.copy(alpha = 0.30f),
                    Color.Transparent
                )
            ),
            radius = size.width * 0.55f,
            center = Offset(size.width * 0.12f, size.height * 0.10f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF96D8FF).copy(alpha = 0.24f),
                    Color.Transparent
                )
            ),
            radius = size.width * 0.60f,
            center = Offset(size.width * 0.95f, size.height * 0.22f)
        )

        drawCircle(
            color = Color.White.copy(alpha = 0.65f),
            radius = 24.dp.toPx(),
            center = Offset(size.width * 0.82f, size.height * 0.15f)
        )

        drawCircle(
            color = Color.White.copy(alpha = 0.40f),
            radius = 10.dp.toPx(),
            center = Offset(size.width * 0.16f, size.height * 0.30f)
        )
    }
}

@Composable
private fun AuthPrimaryButton(
    text: String,
    loading: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp),
        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
        shape = RoundedCornerShape(22.dp),
        enabled = !loading
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
        }

        Text(
            text = text,
            fontSize = 17.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun AuthErrorDialog(errorMessage: String?, onDismiss: () -> Unit) {
    if (errorMessage == null) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("提示") },
        text = { Text(errorMessage) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("确定", color = BrandBlue)
            }
        }
    )
}

@Composable
fun AuthInputItem(
    onValueChange: (String) -> Unit,
    text: String,
    hint: String,
    label: String,
    icon: ImageVector,
    isPassword: Boolean = false
) {
    var passwordVisible by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = TextQuaternary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            color = SurfaceGraySoft,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFFDCE7FA))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BrandBlue.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = BrandBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (text.isEmpty()) {
                        Text(hint, color = TextSecondary.copy(alpha = 0.85f), fontSize = 15.sp)
                    }

                    BasicTextField(
                        value = text,
                        singleLine = true,
                        onValueChange = onValueChange,
                        modifier = Modifier.fillMaxWidth(),
                        cursorBrush = PureBrandBlue,
                        textStyle = TextStyle(
                            fontSize = 15.sp,
                            color = TextPrimary,
                            fontWeight = FontWeight.Medium
                        ),
                        visualTransformation = if (isPassword && !passwordVisible) {
                            PasswordVisualTransformation()
                        } else {
                            VisualTransformation.None
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Phone
                        )
                    )
                }

                if (isPassword) {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) {
                                Icons.Default.Visibility
                            } else {
                                Icons.Default.VisibilityOff
                            },
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
