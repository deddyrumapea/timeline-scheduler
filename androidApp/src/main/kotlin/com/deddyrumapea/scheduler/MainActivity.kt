package com.deddyrumapea.scheduler

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.deddyrumapea.scheduler.data.RoomScheduleRepository
import com.deddyrumapea.scheduler.data.db.schedulerDatabase
import com.deddyrumapea.scheduler.presentation.App
import kotlin.time.Clock
import kotlinx.datetime.TimeZone

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val repository = RoomScheduleRepository(
            database = schedulerDatabase(context = this),
            clock = Clock.System,
            timeZone = TimeZone.currentSystemDefault(),
        )
        setContent {
            App(repository = repository)
        }
    }
}
