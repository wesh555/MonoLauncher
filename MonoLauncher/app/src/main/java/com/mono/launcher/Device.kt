package com.mono.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

fun startSafe(ctx: Context, intent: Intent) {
    runCatching { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

data class BatteryInfo(val percent: Int, val charging: Boolean)

@Composable
fun rememberBattery(): State<BatteryInfo> {
    val ctx = LocalContext.current
    val state = remember { mutableStateOf(BatteryInfo(100, false)) }
    DisposableEffect(Unit) {
        fun parse(i: Intent?) {
            if (i == null) return
            val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            if (level >= 0 && scale > 0) {
                state.value = BatteryInfo(
                    level * 100 / scale,
                    status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                )
            }
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                parse(intent)
            }
        }
        val sticky = ContextCompat.registerReceiver(
            ctx,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        parse(sticky)
        onDispose { runCatching { ctx.unregisterReceiver(receiver) } }
    }
    return state
}

/** Phone tilt as a smoothed offset in -1..1, used for the parallax in the backdrop. */
@Composable
fun rememberTilt(enabled: Boolean): State<Offset> {
    val ctx = LocalContext.current
    val tilt = remember { mutableStateOf(Offset.Zero) }
    DisposableEffect(enabled) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val tx = (-e.values[0] / 9.8f).coerceIn(-1f, 1f)
                val ty = (e.values[1] / 9.8f).coerceIn(-1f, 1f)
                val cur = tilt.value
                tilt.value = Offset(cur.x + (tx - cur.x) * 0.08f, cur.y + (ty - cur.y) * 0.08f)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (enabled && sm != null && sensor != null) {
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            tilt.value = Offset.Zero
        }
        onDispose { sm?.unregisterListener(listener) }
    }
    return tilt
}

/** Flashlight state plus a function to switch it. No permission is needed for the torch. */
@Composable
fun rememberTorch(): Pair<State<Boolean>, (Boolean) -> Unit> {
    val ctx = LocalContext.current
    val on = remember { mutableStateOf(false) }
    val cm = remember { ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager }
    DisposableEffect(Unit) {
        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                on.value = enabled
            }
        }
        runCatching { cm.registerTorchCallback(callback, null) }
        onDispose { runCatching { cm.unregisterTorchCallback(callback) } }
    }
    val toggle: (Boolean) -> Unit = { want ->
        runCatching {
            val id = cm.cameraIdList.firstOrNull {
                cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (id != null) cm.setTorchMode(id, want)
        }
    }
    return on to toggle
}
