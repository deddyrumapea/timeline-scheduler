package com.deddyrumapea.scheduler

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.deddyrumapea.scheduler.data.db.RoomSchedulerStore
import com.deddyrumapea.scheduler.data.db.schedulerDatabase

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val store = RoomSchedulerStore(schedulerDatabase(this))
        setContent {
            App(store)
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}