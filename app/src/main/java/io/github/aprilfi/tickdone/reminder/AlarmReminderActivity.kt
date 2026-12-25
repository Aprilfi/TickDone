package io.github.aprilfi.tickdone.reminder

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import io.github.aprilfi.tickdone.TickDoneApp
import io.github.aprilfi.tickdone.ui.theme.TickDoneTheme
import kotlinx.coroutines.launch

class AlarmReminderActivity : ComponentActivity() {

    private var taskId = 0L
    private var title = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        taskId = intent?.getLongExtra(EXTRA_TASK_ID, 0L) ?: 0L
        title = intent?.getStringExtra(EXTRA_TITLE) ?: "任务提醒"
        setContent {
            TickDoneTheme {
                AlarmContent(
                    title = title,
                    onComplete = {
                        lifecycleScope.launch {
                            (application as TickDoneApp).repository.setCompleted(taskId, true)
                            finish()
                        }
                    },
                    onSnooze = { minutes ->
                        (application as TickDoneApp).scheduler.scheduleAt(
                            taskId,
                            title,
                            System.currentTimeMillis() + minutes * 60_000L
                        )
                        finish()
                    },
                    onClose = {
                        (application as TickDoneApp).scheduler.cancel(taskId)
                        finish()
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_TITLE = "title"
    }
}

@Composable
private fun AlarmContent(
    title: String,
    onComplete: () -> Unit,
    onSnooze: (Int) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("⏰ 任务提醒", style = MaterialTheme.typography.titleLarge)
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 12.dp)
        )
        Button(
            onClick = onComplete,
            modifier = Modifier.fillMaxWidth().padding(top = 32.dp)
        ) {
            Text("完成")
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = { onSnooze(5) }, modifier = Modifier.weight(1f)) { Text("推迟 5 分钟") }
            OutlinedButton(onClick = { onSnooze(10) }, modifier = Modifier.weight(1f)) { Text("推迟 10 分钟") }
        }
        OutlinedButton(
            onClick = onClose,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        ) {
            Text("关闭")
        }
    }
}
