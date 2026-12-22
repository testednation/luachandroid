package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.calendar.CityLocation
import com.example.calendar.ZmanimEngine
import com.example.ui.theme.HebrewTextStyle
import com.example.ui.theme.LocalLuachColors
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Real SensorManager Mizrach (Jerusalem / Western Wall) Prayer Direction Compass.
 * Uses TYPE_ROTATION_VECTOR with TYPE_ACCELEROMETER + TYPE_MAGNETIC_FIELD fallback
 * and remaps axes using DisplayManager rotation across all device orientations.
 */
@Composable
fun MizrachCompassView(location: CityLocation) {
    val context = LocalContext.current
    val luachColors = LocalLuachColors.current

    val targetBearing = remember(location.latitude, location.longitude) {
        ZmanimEngine.bearingToJerusalem(location.latitude, location.longitude).toFloat()
    }
    val distanceKm = remember(location.latitude, location.longitude) {
        ZmanimEngine.distanceToJerusalemKm(location.latitude, location.longitude)
    }

    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var sensorAvailable by remember { mutableStateOf(true) }
    var hasLiveReading by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val displayManager = context.getSystemService(DisplayManager::class.java)

        val rotationVector = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (sensorManager == null || (rotationVector == null && (accelSensor == null || magSensor == null))) {
            sensorAvailable = false
            onDispose { }
        } else {
            val rotationMatrix = FloatArray(9)
            val remappedMatrix = FloatArray(9)
            val orientation = FloatArray(3)
            var lastAccel: FloatArray? = null
            var lastMag: FloatArray? = null

            fun publishFromRotationMatrix() {
                val rot = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
                val (axisX, axisY) = when (rot) {
                    Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                    Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                    Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                    else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
                }
                SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
                SensorManager.getOrientation(remappedMatrix, orientation)
                val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                // Smooth low-pass circular filter
                val diff = ((deg - azimuthDeg + 540f) % 360f) - 180f
                azimuthDeg = (azimuthDeg + diff * 0.25f + 360f) % 360f
                hasLiveReading = true
            }

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                            publishFromRotationMatrix()
                        }
                        Sensor.TYPE_ACCELEROMETER -> {
                            lastAccel = event.values.clone()
                            val m = lastMag
                            if (m != null && SensorManager.getRotationMatrix(rotationMatrix, null, lastAccel, m)) {
                                publishFromRotationMatrix()
                            }
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            lastMag = event.values.clone()
                            val a = lastAccel
                            if (a != null && SensorManager.getRotationMatrix(rotationMatrix, null, a, lastMag)) {
                                publishFromRotationMatrix()
                            }
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            if (rotationVector != null) {
                sensorManager.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_UI)
            } else {
                sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
                sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
            }

            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    val deltaToJerusalem = ((targetBearing - azimuthDeg + 540f) % 360f) - 180f
    val isAligned = hasLiveReading && abs(deltaToJerusalem) <= 6f
    val distanceMiles = (distanceKm * 0.621371).roundToInt()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mizrach_compass_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, if (isAligned) luachColors.goldAccent else luachColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "MIZRACH • PRAYER DIRECTION",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Facing Jerusalem (Kotel)",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "מזרח",
                    style = HebrewTextStyle(22),
                    color = luachColors.goldAccent
                )
            }

            HorizontalDivider(color = luachColors.hairlineRule)

            val dialBorder = luachColors.cardBorder
            val primaryColor = MaterialTheme.colorScheme.primary
            val goldColor = luachColors.goldAccent
            val oliveColor = luachColors.oliveAccent
            val subtleColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)

            Box(
                modifier = Modifier.size(236.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f - 14f

                    // Outer archival compass ring
                    drawCircle(
                        color = if (isAligned) oliveColor else dialBorder,
                        radius = radius,
                        center = center,
                        style = Stroke(width = if (isAligned) 5f else 2.5f)
                    )
                    drawCircle(
                        color = dialBorder.copy(alpha = 0.45f),
                        radius = radius * 0.82f,
                        center = center,
                        style = Stroke(width = 1.5f)
                    )

                    // Rotate dial opposite to device heading so N points to magnetic North
                    rotate(degrees = -azimuthDeg, pivot = center) {
                        for (deg in 0 until 360 step 15) {
                            val rad = Math.toRadians(deg.toDouble() - 90.0)
                            val isMajor = deg % 90 == 0
                            val innerR = if (isMajor) radius * 0.76f else radius * 0.86f
                            val start = Offset(
                                center.x + (innerR * cos(rad)).toFloat(),
                                center.y + (innerR * sin(rad)).toFloat()
                            )
                            val end = Offset(
                                center.x + (radius * 0.96f * cos(rad)).toFloat(),
                                center.y + (radius * 0.96f * sin(rad)).toFloat()
                            )
                            drawLine(
                                color = if (deg == 0) primaryColor else subtleColor,
                                start = start,
                                end = end,
                                strokeWidth = if (isMajor) 4f else 2f,
                                cap = StrokeCap.Round
                            )
                        }

                        // Golden Mizrach / Kotel pointer needle on dial at targetBearing
                        rotate(degrees = targetBearing, pivot = center) {
                            val tipY = center.y - radius * 0.78f
                            val needlePath = Path().apply {
                                moveTo(center.x, tipY)
                                lineTo(center.x + 14f, center.y)
                                lineTo(center.x, center.y + 22f)
                                lineTo(center.x - 14f, center.y)
                                close()
                            }
                            drawPath(
                                path = needlePath,
                                color = if (isAligned) oliveColor else goldColor
                            )
                        }
                    }

                    // Fixed top alignment notch (device forward axis)
                    drawLine(
                        color = primaryColor,
                        start = Offset(center.x, 2f),
                        end = Offset(center.x, 18f),
                        strokeWidth = 5f,
                        cap = StrokeCap.Round
                    )

                    // Center brass pivot
                    drawCircle(color = goldColor, radius = 9f, center = center)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(66.dp))
                    Text(
                        text = "${targetBearing.roundToInt()}°",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Alignment status pill
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isAligned) luachColors.oliveContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Explore,
                        contentDescription = null,
                        tint = if (isAligned) luachColors.oliveAccent else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = when {
                            !sensorAvailable -> "Compass magnetometer not detected on this device. Face ${targetBearing.roundToInt()}° from true North."
                            !hasLiveReading -> "Calibrating compass sensor... hold device flat to face Jerusalem (${targetBearing.roundToInt()}°)."
                            isAligned -> "Aligned with Jerusalem! You are facing the Western Wall."
                            deltaToJerusalem > 0 -> "Turn ${abs(deltaToJerusalem).roundToInt()}° right to face Jerusalem."
                            else -> "Turn ${abs(deltaToJerusalem).roundToInt()}° left to face Jerusalem."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isAligned) luachColors.oliveAccent else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CompassStat("Bearing", "${targetBearing.roundToInt()}° ${cardinalLabel(targetBearing)}")
                CompassStat("Distance", "$distanceKm km ($distanceMiles mi)")
                CompassStat("From", location.name)
            }
        }
    }
}

@Composable
private fun CompassStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
    }
}

private fun cardinalLabel(deg: Float): String {
    val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val idx = (((deg + 22.5f) % 360f) / 45f).toInt().coerceIn(0, 7)
    return dirs[idx]
}
