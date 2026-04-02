package cn.andrew.digitalhealth.presentation.view.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.compose.material3.*
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.ui.text.style.TextAlign
// 记得补充上面这几个 import

@Composable
fun HealthQAContent(navController: NavController) { // 增加 navController 参数
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // 一个漂亮的引导卡片
        Surface(
            modifier = Modifier.fillMaxWidth().clickable {
                // 【核心跳转逻辑】：点击进入 AI 对话界面
                navController.navigate("chat")
            },
            color = Color.White,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 顶部圆形 AI 图标
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF3B7DFF).copy(alpha = 0.15f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFF3B7DFF),
                        modifier = Modifier.padding(16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "数康宝智能健康助手",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black.copy(alpha = 0.8f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "全天候在线，解答您的健康疑问、报告解读与用药建议。",
                    fontSize = 14.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                // 显眼的按钮
                Button(
                    onClick = { navController.navigate("chat") },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B7DFF)),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text("立即提问", fontSize = 16.sp, color = Color.White)
                }
            }
        }
    }
}