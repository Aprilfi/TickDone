package io.github.aprilfi.tickdone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.aprilfi.tickdone.ui.MainScreen
import io.github.aprilfi.tickdone.ui.theme.TickDoneTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as TickDoneApp
        setContent {
            TickDoneTheme {
                val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(app))
                MainScreen(vm)
            }
        }
    }
}
