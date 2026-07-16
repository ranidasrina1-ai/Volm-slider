package com.wave.volumeshaker

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.wave.volumeshaker.databinding.ActivityMainBinding

// ============================================================
// MainActivity: sirf ek Start/Stop toggle hai. Service background
// mein chalti hai, shake detect karti hai, aur turant volume badhati hai.
// ============================================================
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var serviceRunning = false

    // Android 13+ pe notification permission runtime pe maangni padti hai
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startShakeService()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        updateCurrentVolumeDisplay()

        binding.toggleButton.setOnClickListener {
            if (serviceRunning) {
                stopShakeService()
            } else {
                requestPermissionAndStart()
            }
        }
    }

    private fun requestPermissionAndStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        startShakeService()
    }

    private fun startShakeService() {
        val intent = Intent(this, ShakeService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        serviceRunning = true
        binding.toggleButton.text = getString(R.string.stop_shake)
        binding.statusText.text = getString(R.string.status_active)
    }

    private fun stopShakeService() {
        stopService(Intent(this, ShakeService::class.java))
        serviceRunning = false
        binding.toggleButton.text = getString(R.string.start_shake)
        binding.statusText.text = getString(R.string.status_inactive)
    }

    // Current media volume ko screen par percentage ke roop mein dikhata hai
    private fun updateCurrentVolumeDisplay() {
        val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val percent = if (max > 0) (current * 100) / max else 0
        binding.volumeText.text = getString(R.string.current_volume, percent)
    }

    override fun onResume() {
        super.onResume()
        updateCurrentVolumeDisplay()
    }
}
