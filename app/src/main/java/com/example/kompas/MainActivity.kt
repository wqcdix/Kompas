package com.example.kompas

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kompas.ui.theme.KompasTheme
import kotlin.math.roundToInt

class MainActivity : ComponentActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager

    private var gravity = FloatArray(3)
    private var geomagnetic = FloatArray(3)

    private var hasGravity = false
    private var hasGeomagnetic = false

    private var azimuthText by mutableStateOf("Азимут: --°")
    private var directionText by mutableStateOf("Направление: --")
    private var statusText by mutableStateOf("Ожидание данных с датчиков...")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager

        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (accelerometer == null) {
            statusText = "Ошибка: акселерометр не найден"
        }

        if (magnetometer == null) {
            statusText = "Ошибка: магнитометр не найден. Компас работать не будет."
        }

        accelerometer?.also {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }

        magnetometer?.also {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }

        setContent {
            KompasTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Цифровой компас",
                            fontSize = 30.sp
                        )

                        Spacer(modifier = Modifier.height(30.dp))

                        Text(
                            text = azimuthText,
                            fontSize = 34.sp
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = directionText,
                            fontSize = 28.sp
                        )

                        Spacer(modifier = Modifier.height(30.dp))

                        Text(
                            text = statusText,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                gravity = event.values.clone()
                hasGravity = true
            }

            Sensor.TYPE_MAGNETIC_FIELD -> {
                geomagnetic = event.values.clone()
                hasGeomagnetic = true
            }
        }

        if (hasGravity && hasGeomagnetic) {
            val rotationMatrix = FloatArray(9)
            val inclinationMatrix = FloatArray(9)

            val success = SensorManager.getRotationMatrix(
                rotationMatrix,
                inclinationMatrix,
                gravity,
                geomagnetic
            )

            if (success) {
                val orientation = FloatArray(3)
                SensorManager.getOrientation(rotationMatrix, orientation)

                var azimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()

                if (azimuth < 0) {
                    azimuth += 360f
                }

                val roundedAzimuth = azimuth.roundToInt()
                val direction = getDirectionName(azimuth)

                azimuthText = "Азимут: $roundedAzimuth°"
                directionText = "Направление: $direction"
                statusText = "Датчики работают. Поверните телефон."
            } else {
                statusText = "Не удалось рассчитать направление"
            }
        } else {
            statusText = "Ожидание акселерометра и магнитометра..."
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD) {
            statusText = when (accuracy) {
                SensorManager.SENSOR_STATUS_UNRELIABLE ->
                    "Точность низкая. Сделайте телефоном движение восьмёркой."

                SensorManager.SENSOR_STATUS_ACCURACY_LOW ->
                    "Точность низкая. Нужно откалибровать компас."

                SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM ->
                    "Точность средняя."

                SensorManager.SENSOR_STATUS_ACCURACY_HIGH ->
                    "Точность высокая."

                else ->
                    "Калибровка датчика..."
            }
        }
    }

    private fun getDirectionName(azimuth: Float): String {
        return when {
            azimuth >= 337.5 || azimuth < 22.5 -> "Север / N"
            azimuth >= 22.5 && azimuth < 67.5 -> "Северо-восток / NE"
            azimuth >= 67.5 && azimuth < 112.5 -> "Восток / E"
            azimuth >= 112.5 && azimuth < 157.5 -> "Юго-восток / SE"
            azimuth >= 157.5 && azimuth < 202.5 -> "Юг / S"
            azimuth >= 202.5 && azimuth < 247.5 -> "Юго-запад / SW"
            azimuth >= 247.5 && azimuth < 292.5 -> "Запад / W"
            azimuth >= 292.5 && azimuth < 337.5 -> "Северо-запад / NW"
            else -> "--"
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        sensorManager.unregisterListener(this)
    }
}