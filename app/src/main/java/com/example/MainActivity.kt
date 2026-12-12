package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.reminder.WorkoutReminderNotificationHelper
import com.example.ui.FitnessCoachApp
import com.example.ui.FitnessCoachViewModel
import com.example.ui.theme.FitnessCoachTheme

class MainActivity : ComponentActivity() {

    private var openTodayNonce by mutableIntStateOf(0)

    private val viewModel: FitnessCoachViewModel by viewModels {
        val app = application as FitnessCoachApplication
        FitnessCoachViewModel.Factory(
            application = app,
            workoutRepository = app.container.workoutRepository,
            reminderPrefs = app.container.reminderPreferencesRepository,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleReminderIntent(intent)

        setContent {
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshDateAndPermissions()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            FitnessCoachTheme {
                FitnessCoachApp(
                    viewModel = viewModel,
                    openTodayNonce = openTodayNonce,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleReminderIntent(intent)
    }

    private fun handleReminderIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(WorkoutReminderNotificationHelper.EXTRA_OPEN_TODAY, false) == true) {
            openTodayNonce += 1
        }
    }
}
