package art.yuletide.antlerpost.platform

import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity

private const val HANDS = "com.picovr.permission.HAND_TRACKING"

// Keep only permission state here. No joint coordinates leave the live stage.
internal val canTrackHands = mutableStateOf(false)

class LaunchActivity : SpatialLaunchActivity() {
    private val askHands = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        canTrackHands.value = granted()
    }

    private fun granted() = checkSelfPermission(HANDS) == PackageManager.PERMISSION_GRANTED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        canTrackHands.value = granted()
        val options = getSharedPreferences("input", MODE_PRIVATE)
        if (!canTrackHands.value && savedInstanceState == null && !options.getBoolean("askedHands", false)) {
            // A denial must not prevent normal system spatial taps, drags or controller input.
            try {
                askHands.launch(HANDS)
                options.edit().putBoolean("askedHands", true).apply()
            } catch (_: RuntimeException) {
                canTrackHands.value = false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        canTrackHands.value = granted()
    }
}
