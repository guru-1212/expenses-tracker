package com.paisatrack

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paisatrack.ui.AppRoot
import com.paisatrack.ui.AppViewModel
import com.paisatrack.ui.LockScreen
import com.paisatrack.ui.PaisaTheme
import com.paisatrack.ui.authenticate

// FragmentActivity (not ComponentActivity) because the fingerprint prompt needs it.
class MainActivity : FragmentActivity() {
    private val vm: AppViewModel by viewModels()
    private var unlocked by mutableStateOf(false)
    private var stoppedAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Stay unlocked across screen rotation; start locked only if the lock was already on.
        unlocked = savedInstanceState?.getBoolean(KEY_UNLOCKED) ?: !vm.lockEnabled.value
        enableEdgeToEdge()
        setContent {
            val theme by vm.theme.collectAsStateWithLifecycle()
            val lockEnabled by vm.lockEnabled.collectAsStateWithLifecycle()
            PaisaTheme(theme) {
                if (lockEnabled && !unlocked) {
                    LockScreen(onUnlock = { showUnlockPrompt() })
                } else {
                    AppRoot(vm)
                }
            }
        }
    }

    private fun showUnlockPrompt() {
        authenticate(this, title = "Unlock PaisaTrack", onSuccess = { unlocked = true }, onError = { })
    }

    override fun onStart() {
        super.onStart()
        // Lock again if the app was in the background for more than a minute.
        if (stoppedAt != 0L && System.currentTimeMillis() - stoppedAt > 60_000) unlocked = false
    }

    override fun onStop() {
        super.onStop()
        stoppedAt = System.currentTimeMillis()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_UNLOCKED, unlocked)
    }

    private companion object {
        const val KEY_UNLOCKED = "unlocked"
    }
}
