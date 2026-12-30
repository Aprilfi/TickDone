package io.github.aprilfi.tickdone

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.aprilfi.tickdone.ui.MainScreen
import io.github.aprilfi.tickdone.ui.theme.Accent
import io.github.aprilfi.tickdone.ui.theme.TickDoneTheme

class MainActivity : ComponentActivity() {

    private var quickAdd by mutableStateOf(false)
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* 结果无需处理 */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as TickDoneApp
        quickAdd = intent?.getBooleanExtra(EXTRA_QUICK_ADD, false) ?: false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationManagerCompat.from(this).areNotificationsEnabled()
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            val theme by app.settings.theme.collectAsState()
            val dark = when (theme.darkMode) {
                0 -> isSystemInDarkTheme()
                1 -> false
                else -> true
            }
            TickDoneTheme(
                accent = Accent.QingLan,
                darkTheme = dark
            ) {
                val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(app))
                MainScreen(
                    vm = vm,
                    quickAddRequested = quickAdd,
                    onQuickAddConsumed = { quickAdd = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        quickAdd = intent.getBooleanExtra(EXTRA_QUICK_ADD, false)
    }

    companion object {
        const val EXTRA_QUICK_ADD = "io.github.aprilfi.tickdone.extra.QUICK_ADD"
    }
}
