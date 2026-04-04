package cn.andrew.digitalhealth.presentation.ui.auth.screen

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import cn.andrew.digitalhealth.presentation.ui.auth.state.AuthEffect
import cn.andrew.digitalhealth.presentation.ui.theme.BrandBlue
import cn.andrew.digitalhealth.presentation.ui.theme.BrandBlueSoft
import cn.andrew.digitalhealth.presentation.ui.theme.HeadGradient
import cn.andrew.digitalhealth.presentation.ui.theme.PureBrandBlue
import cn.andrew.digitalhealth.presentation.ui.theme.SurfaceGraySoft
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

    AuthErrorDialog(
        errorMessage = uiState.errorMessage,
        onDismiss = authViewModel::clearError
    )

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        HeadDecoration()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .offset(y = (-30).dp)
        ) {
            Text(
                text = "账号/密码登录",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 30.dp)
            )

            AuthInputItem(
                onValueChange = authViewModel::onPhoneChanged,
                text = uiState.phone,
                hint = "请输入手机号",
                icon = Icons.Default.PhoneIphone
            )

            Spacer(Modifier.height(16.dp))

            AuthInputItem(
                onValueChange = authViewModel::onPasswordChanged,
                text = uiState.password,
                hint = "请输入密码",
                icon = Icons.Default.Lock,
                isPassword = true
            )

            Spacer(Modifier.height(40.dp))

            Button(
                onClick = authViewModel::performLogin,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                shape = RoundedCornerShape(28.dp),
                enabled = !uiState.isLoading
            ) {
                Text(
                    text = if (uiState.isLoading) "登录中..." else "登录",
                    fontSize = 18.sp,
                    color = Color.White
                )
            }

            Spacer(Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Text(
                    text = "立即注册",
                    color = Color.Gray,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onGoToRegister() }
                )

                Text(" | ", color = Color.LightGray, fontSize = 14.sp)

                Text(
                    text = "忘记密码",
                    color = Color.Gray,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onGoToRegister() }
                )
            }
        }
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

    AuthErrorDialog(
        errorMessage = uiState.errorMessage,
        onDismiss = authViewModel::clearError
    )

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        HeadDecoration()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .offset(y = (-30).dp)
        ) {
            Text(
                text = "注册账号",
                fontSize = 22.sp,
                color = Color.Black,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 30.dp)
            )

            AuthInputItem(
                onValueChange = authViewModel::onPhoneChanged,
                text = uiState.phone,
                hint = "请输入手机号",
                icon = Icons.Default.PhoneIphone
            )

            Spacer(Modifier.height(16.dp))

            AuthInputItem(
                onValueChange = authViewModel::onPasswordChanged,
                text = uiState.password,
                hint = "请输入密码",
                icon = Icons.Default.Lock,
                isPassword = true
            )

            Spacer(Modifier.height(16.dp))

            AuthInputItem(
                onValueChange = authViewModel::onConfirmPasswordChanged,
                text = uiState.confirmPassword,
                hint = "请再次输入密码",
                icon = Icons.Default.Shield,
                isPassword = true
            )

            Spacer(Modifier.height(40.dp))

            Button(
                onClick = authViewModel::performRegister,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                shape = RoundedCornerShape(28.dp),
                enabled = !uiState.isLoading
            ) {
                Text(
                    text = if (uiState.isLoading) "注册中..." else "同意并继续",
                    fontSize = 18.sp,
                    color = Color.White
                )
            }

            Spacer(Modifier.height(20.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Text("已有账号？", color = Color.Gray, fontSize = 14.sp)

                Text(
                    text = "前往登录",
                    color = BrandBlue,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onBack() }
                )
            }
        }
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
                Text("确定")
            }
        }
    )
}

@Composable
fun HeadDecoration() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .background(Brush.verticalGradient(HeadGradient))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = BrandBlueSoft.copy(alpha = 0.08f),
                radius = 420f,
                center = Offset(size.width * 0.92f, size.height * 0.35f)
            )

            drawCircle(
                color = BrandBlueSoft.copy(alpha = 0.12f),
                radius = 180f,
                center = Offset(size.width * 0.82f, size.height * 0.75f)
            )

            drawCircle(
                color = BrandBlueSoft.copy(alpha = 0.05f),
                radius = 60f,
                center = Offset(size.width * 0.15f, size.height * 0.2f)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 32.dp, top = 40.dp)
        ) {
            Text(
                text = "HELLO,",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.Black.copy(alpha = 0.8f)
            )

            Spacer(Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "欢迎使用",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.Black.copy(alpha = 0.8f)
                )

                Spacer(Modifier.width(8.dp))

                Surface(
                    color = BrandBlueSoft,
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = "数康智汇",
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun AuthInputItem(
    onValueChange: (String) -> Unit,
    text: String,
    hint: String,
    icon: ImageVector,
    isPassword: Boolean = false
) {
    var passwordVisible by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth().height(56.dp),
        color = SurfaceGraySoft,
        shape = RoundedCornerShape(28.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = Color.Gray, modifier = Modifier.size(20.dp))

            Spacer(Modifier.width(12.dp))

            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (text.isEmpty()) {
                    Text(hint, color = Color.LightGray, fontSize = 15.sp)
                }

                BasicTextField(
                    value = text,
                    singleLine = true,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    cursorBrush = PureBrandBlue,
                    textStyle = TextStyle(fontSize = 15.sp, color = Color.Black),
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
                        tint = Color.LightGray,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
