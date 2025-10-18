package com.example.fourwheels

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import com.example.fourwheels.data.Bluetooth.BluetoothService
import com.example.fourwheels.ui.layer.AppNavigation
import com.example.fourwheels.ui.layer.BluetoothViewModel
import com.example.fourwheels.ui.layer.BluetoothViewModelFactory
import com.example.fourwheels.ui.theme.FourwheelsTheme

@RequiresApi(Build.VERSION_CODES.S)
@SuppressLint("MissingPermission")
class MainActivity : ComponentActivity() {
    private val viewModel: BluetoothViewModel by viewModels {
        BluetoothViewModelFactory(BluetoothService(this))
    }
    // 广播接收器
    private val deviceReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE) as? BluetoothDevice
                    }
                    device?.let { viewModel.addDevice(it) }
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val device =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        else
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE) as? BluetoothDevice

                    when (device?.bondState) {
                        BluetoothDevice.BOND_BONDING -> Toast.makeText(context, "正在配对 ${device.name}", Toast.LENGTH_SHORT).show()
                        BluetoothDevice.BOND_BONDED -> Toast.makeText(context, "配对成功 ${device.name}", Toast.LENGTH_SHORT).show()
                        BluetoothDevice.BOND_NONE -> Toast.makeText(context, "配对取消 ${device.name}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val denied = permissions.entries.filter { !it.value }.map { it.key }
        if (denied.isEmpty()) {
            Toast.makeText(applicationContext, "权限已全部获取", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(applicationContext, "缺少权限：$denied", Toast.LENGTH_LONG).show()
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.insetsController?.apply {    //这里传入的是Window类的方法
            // 隐藏系统栏（状态栏和导航栏）
            hide(WindowInsets.Type.systemBars())

            // 设置系统栏行为，允许用户通过滑动手势暂时显示系统栏
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        // 强制横屏
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        requestBluetoothPermissions()


        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        registerReceiver(deviceReceiver, filter)
        setContent {
            FourwheelsTheme {
                AppNavigation(viewModel = viewModel)
            }
        }
    }
    private fun requestBluetoothPermissions() {
        val permissions = mutableListOf<String>()

            permissions += Manifest.permission.BLUETOOTH_SCAN
            permissions += Manifest.permission.BLUETOOTH_CONNECT
            permissions += Manifest.permission.ACCESS_FINE_LOCATION
            // BLUETOOTH_ADVERTISE 仅在做外围广播时需要
        permissionLauncher.launch(permissions.toTypedArray())
    }

    override fun onDestroy() {
        super.onDestroy()
        try { unregisterReceiver(deviceReceiver) } catch (_: Exception) {}
        viewModel.cancelDiscovery()
        viewModel.close()
    }
}




