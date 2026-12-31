package com.example.alistmpv.presentation.crash

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** 崩溃展示页（M10）：对应原版 live.alist.mpv.presentation.crash.CrashActivity。 */
class CrashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val message = intent.getStringExtra(EXTRA_MESSAGE).orEmpty()
        setContent {
            MaterialTheme {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(com.example.alistmpv.ui.neoplayer.L("应用发生异常", "The app crashed"), style = MaterialTheme.typography.titleLarge)
                    Text(message, style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = { finishAffinity() }) { Text(com.example.alistmpv.ui.neoplayer.L("退出", "Exit")) }
                }
            }
        }
    }

    companion object {
        const val EXTRA_MESSAGE = "message"
        fun start(context: Context, message: String) {
            context.startActivity(Intent(context, CrashActivity::class.java).putExtra(EXTRA_MESSAGE, message))
        }
    }
}
