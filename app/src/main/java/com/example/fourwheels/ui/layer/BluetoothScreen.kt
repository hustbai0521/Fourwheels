package com.example.fourwheels.ui.layer

import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat


@RequiresApi(Build.VERSION_CODES.S)
@SuppressLint("MissingPermission")
@Composable
fun BluetoothScreen(   viewModel: BluetoothViewModel,
                        onNavigateBack: () -> Unit = {}) {
    val context = LocalContext.current
    val devices by viewModel.devices.collectAsState()
    val messages by viewModel.messages.collectAsState()
    var input by remember { mutableStateOf("") }

    // 判断是否有 BLUETOOTH_CONNECT 权限
    val hasConnectPermission = ContextCompat.checkSelfPermission(
        context, android.Manifest.permission.BLUETOOTH_CONNECT
    ) == PackageManager.PERMISSION_GRANTED
    Box(modifier = Modifier.fillMaxSize()) {

        Button(
            onClick = {},
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(10.dp)
                .width(200.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Blue,      // 按钮背景色
                contentColor = Color.White        // 文字和图标颜色
            )
        ) {
            Text("配对列表")
        }

        Button(
            onClick = onNavigateBack,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .width(120.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Blue,      // 按钮背景色
                contentColor = Color.White        // 文字和图标颜色
            )
        ) {
            Text("返回")
        }
        Button(
            onClick = { viewModel.enableBluetooth() },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
                .width(120.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Blue,      // 按钮背景色
                contentColor = Color.White        // 文字和图标颜色
            )
        ) {
            Text("打开蓝牙")
        }
        Button(
            onClick = { viewModel.startDiscovery() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
                .width(120.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Blue,      // 按钮背景色
                contentColor = Color.White        // 文字和图标颜色
            )
        ) {
            Text("搜索设备")
        }

        Row(
            modifier = Modifier
                .height(285.dp)
                .fillMaxWidth()
                .offset(y = 60.dp)
                .padding(horizontal = 8.dp)
        ) {
            // 左边：设备列表
            LazyColumn(
                modifier = Modifier
                    .weight(0.4f)
                    .fillMaxHeight()
                    .padding(8.dp)
            ) {
                items(devices) { device ->
                    val name = if (hasConnectPermission) device.name ?: "未知设备" else "需要权限"
                    val addr = if (hasConnectPermission) device.address ?: "" else ""

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.connect(device) }
                            .padding(8.dp)
                    ) {
                        Text("$name - $addr")
                        Divider()
                    }
                }
            }

            // 中间分界线
            Divider(
                color = Color.Gray,
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
            )

            // 右边：上下两部分
            Column(
                modifier = Modifier
                    .weight(0.4f)
                    .fillMaxHeight()
                    .padding(8.dp)
            ) {
                // 上方：接收的消息
                Box(
                    modifier = Modifier
                        .weight(0.6f)
                        .fillMaxWidth()
                        .background(Color.LightGray, RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Text("接收消息: $messages")
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 下方：输入框 + 发送按钮
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("发送消息") }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { viewModel.sendText(input) }) {
                        Text("发送")
                    }
                }
            }
        }

    }
}

