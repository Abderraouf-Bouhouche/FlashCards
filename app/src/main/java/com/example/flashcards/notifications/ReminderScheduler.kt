package com.example.flashcards.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** Registers the periodic reminder job. Safe to call on every app start. */
object ReminderScheduler {

    private const val UNIQUE_WORK_NAME = "study_reminders"
    private const val FIRST_RUN_DELAY_MINUTES = 15L

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<ReviewReminderWorker>(1, TimeUnit.HOURS)
            // A short first delay means a fresh install gets a reminder the same day.
            .setInitialDelay(FIRST_RUN_DELAY_MINUTES, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiresBatteryNotLow(true)
                    .build(),
            )
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }
}
