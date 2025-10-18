package com.example.fourwheels.ui.layer
import android.annotation.SuppressLint
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

// 路由常量
object Routes {
    const val BLUETOOTH: String = "bluetooth"
    const val CONTROL: String = "control"
}

@RequiresApi(Build.VERSION_CODES.S)
@SuppressLint("MissingPermission")
@Composable
fun AppNavigation(viewModel: BluetoothViewModel) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,

        startDestination = Routes.CONTROL
    ) {
        // 主页
        composable(Routes.BLUETOOTH) {
            BluetoothScreen(
                onNavigateBack = {navController.popBackStack(Routes.CONTROL,inclusive = false)  },
                viewModel = viewModel
            )
        }


        composable(Routes.CONTROL) {
            ControlScreen(
                onNavigateBack = {
                    // 返回主页
                    navController.navigate(Routes.BLUETOOTH)
                },
                viewModel = viewModel
            )
        }
    }
}

