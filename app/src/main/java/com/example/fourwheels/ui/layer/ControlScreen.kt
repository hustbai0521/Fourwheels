package com.example.fourwheels.ui.layer

import android.annotation.SuppressLint
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.*
import com.example.fourwheels.data.comlib.dataprocess

@RequiresApi(Build.VERSION_CODES.S)
@SuppressLint("MissingPermission")
@Composable
fun ControlScreen(  viewModel: BluetoothViewModel,
                    onNavigateBack: () -> Unit = {}) {
    var leftAngle by remember { mutableFloatStateOf(0f) }
    var leftPercent by remember { mutableFloatStateOf(0f) }
    var rightAngle by remember { mutableFloatStateOf(0f) }
    var rightPercent by remember { mutableFloatStateOf(0f) }
    Box(modifier = Modifier.fillMaxSize()) {

        // 存储摇杆的屏幕区域（以 Root 坐标系 Rect 表示）
        var buttonBounds by remember { mutableStateOf<Rect?>(null) }

        Button(
            onClick = onNavigateBack,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(16.dp)
                .width(200.dp)
                .onGloballyPositioned {
                    buttonBounds = it.boundsInRoot()
                },
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Blue,
                contentColor = Color.White
            )
        ) {
            Text("返回主页")
        }

        // 左摇杆
        var leftKnob by remember { mutableStateOf(Offset.Zero) }
        var leftCenter by remember { mutableStateOf(Offset.Zero) }
        Joystick(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp),
            knobPosition = leftKnob,
            onKnobChanged = { leftKnob = it },
            onDirectionChanged = { angle, percent ->
                leftAngle = angle
                leftPercent = percent

            },
            onCenterSet = { leftCenter = it },
        )

        // 右摇杆
        var rightKnob by remember { mutableStateOf(Offset.Zero) }
        var rightCenter by remember { mutableStateOf(Offset.Zero) }
        Joystick(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
            knobPosition = rightKnob,
            onKnobChanged = { rightKnob = it },
            onDirectionChanged = { angle, percent ->
                rightAngle = angle
                rightPercent = percent
            },
            onCenterSet = { rightCenter = it },
        )
    }

    LaunchedEffect(Unit) {
        while (true) {
            val leftangleDeg = ((Math.toDegrees(leftAngle.toDouble())+360)%360).toFloat()
            val rightangleDeg = ((Math.toDegrees(rightAngle.toDouble())+360)%360).toFloat()
            var data = byteArrayOf()
            data += dataprocess(leftangleDeg,leftPercent)
            data += dataprocess(rightangleDeg,rightPercent)
            viewModel.sendMessage(data)
            delay(50L)
        }
    }


}

@Composable
fun Joystick(
    modifier: Modifier = Modifier,
    knobPosition: Offset,
    onKnobChanged: (Offset) -> Unit,
    onDirectionChanged: (angleRadians: Float, distancePercent: Float) -> Unit,
    onCenterSet: (Offset) -> Unit,
) {

    val bigRadiusDp = 100.dp
    val knobRadiusDp = 50.dp
    val density = LocalDensity.current
    val bigRadiusPx = with(density) { bigRadiusDp.toPx() }
    val knobRadiusPx = with(density) { knobRadiusDp.toPx() }

    var localKnob by remember { mutableStateOf(knobPosition) }

    Canvas(
        modifier = modifier
            .size(bigRadiusDp * 2f)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val event = awaitPointerEvent()
                    val pointer = event.changes.firstOrNull() ?: return@awaitEachGesture

                    val center = Offset(size.width / 2f, size.height / 2f)
                    val distanceFromCenter = (pointer.position - center).getDistance()

                    // 只在手指按下并且在摇杆大圆内时才响应
                    if (!pointer.pressed || distanceFromCenter > bigRadiusPx) {
                        return@awaitEachGesture
                    }

                   // var prevPos = pointer.position

                    while (true) {
                        val dragEvent = awaitPointerEvent()
                        val dragChange = dragEvent.changes.firstOrNull() ?: break
                        val dragPos = dragChange.position
                        val dragOffset = dragPos - center

                        // 限制偏移在摇杆圆内
                        val maxDistance = bigRadiusPx - knobRadiusPx
                        val limitedOffset = if (dragOffset.getDistance() > maxDistance) {
                            val angle = atan2(dragOffset.y, dragOffset.x)
                            Offset(cos(angle) * maxDistance, sin(angle) * maxDistance)
                        } else dragOffset

                        localKnob = limitedOffset
                        onKnobChanged(limitedOffset)

                        val angle = atan2(limitedOffset.y, limitedOffset.x)//弧度制
                        val distancePercent = (limitedOffset.getDistance() / maxDistance).coerceIn(0f, 1f)
                        onDirectionChanged(angle, distancePercent)

                       // prevPos = dragPos

                        if (!dragChange.pressed) break
                    }

                    // 手指离开时回到圆心
                    localKnob = Offset.Zero
                    onKnobChanged(Offset.Zero)
                    onDirectionChanged(0f, 0f)
                }
            }
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        onCenterSet(center)

        drawCircle(
            color = Color.Gray,
            radius = bigRadiusPx,
            center = center,
            alpha = 0.5f
        )

        drawCircle(
            color = Color.Cyan,
            radius = knobRadiusPx,
            center = center + localKnob
        )
    }

}
