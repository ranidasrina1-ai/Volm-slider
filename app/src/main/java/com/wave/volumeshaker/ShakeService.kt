package com.wave.volumeshaker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlin.math.sqrt

// ============================================================
// ShakeService: yeh service phone shake hote hi FAURAN (immediately)
// media volume ek step badhata hai, aur Android ka apna system
// volume slider bhi automatically screen par dikha deta hai
// (FLAG_SHOW_UI ki wajah se — koi custom UI banane ki zaroorat nahi).
// Yeh service foreground mein chalti hai taaki app minimize/background
// hone par bhi shake detect hoti rahe.
// ============================================================
class ShakeService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private lateinit var audioManager: AudioManager

    // Shake detect karne ke liye threshold — jitna zyada number,
    // utna tez shake karna padega. 12f ek achha starting point hai.
    private val shakeThreshold = 12f

    // Do consecutive shake-triggers ke beech minimum gap (milliseconds mein),
    // taaki ek hi shake se volume 5-6 baar na badh jaye.
    private val debounceMillis = 600L
    private var lastShakeTime = 0L

    // Gravity ko hata ke sirf "extra" acceleration nikalne ke liye low-pass filter
    private var gravity = floatArrayOf(0f, 0f, 0f)

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        startForeground(NOTIFICATION_ID, buildNotification())

        // SENSOR_DELAY_GAME = fast + responsive, quick response ke liye best
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // START_STICKY: agar Android system ne resource kam hone par service
        // kill ki, to yeh dobara khud start ho jayegi
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        // Low-pass filter: gravity component ko alag karo
        val alpha = 0.8f
        gravity[0] = alpha * gravity[0] + (1 - alpha) * event.values[0]
        gravity[1] = alpha * gravity[1] + (1 - alpha) * event.values[1]
        gravity[2] = alpha * gravity[2] + (1 - alpha) * event.values[2]

        // High-pass: asli motion = total - gravity
        val x = event.values[0] - gravity[0]
        val y = event.values[1] - gravity[1]
        val z = event.values[2] - gravity[2]

        val magnitude = sqrt(x * x + y * y + z * z)

        if (magnitude > shakeThreshold) {
            val now = System.currentTimeMillis()
            if (now - lastShakeTime > debounceMillis) {
                lastShakeTime = now
                increaseVolumeImmediately()
            }
        }
    }

    // Yahi asli kaam hai: media volume ek step badhao, aur FLAG_SHOW_UI
    // ki wajah se Android khud-ba-khud apna volume slider overlay dikha dega
    private fun increaseVolumeImmediately() {
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_RAISE,
            AudioManager.FLAG_SHOW_UI
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Kuch karne ki zaroorat nahi
    }

    override fun onDestroy() {
        super.onDestroy()
        sensorManager.unregisterListener(this)
    }

    // Foreground service ke liye ek chhota persistent notification chahiye hota hai
    private fun buildNotification(): android.app.Notification {
        val channelId = "shake_service_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Shake Volume Service",
                NotificationManager.IMPORTANCE_MIN
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Shake to Volume active hai")
            .setContentText("Phone shake karo, volume badhega")
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val NOTIFICATION_ID = 101
    }
}
