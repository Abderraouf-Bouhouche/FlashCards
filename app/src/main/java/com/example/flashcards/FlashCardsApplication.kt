package com.example.flashcards

import android.app.Application
import android.content.Context
import com.example.flashcards.data.AuthRepository
import com.example.flashcards.data.DeckRepository
import com.example.flashcards.data.FlashCardsDatabase
import com.example.flashcards.data.SessionManager
import com.example.flashcards.data.StatsRepository
import com.example.flashcards.data.StudyRepository
import com.example.flashcards.notifications.Notifications
import com.example.flashcards.notifications.ReminderScheduler

/**
 * Hand rolled dependency container. The app is small enough that a single graph built once in
 * [Application.onCreate] is clearer (and faster) than a DI framework.
 */
class AppContainer(context: Context) {
    private val database = FlashCardsDatabase(context)

    val sessionManager = SessionManager(context)
    val authRepository = AuthRepository(database)
    val deckRepository = DeckRepository(database)
    val studyRepository = StudyRepository(database)
    val statsRepository = StatsRepository(database)
}

class FlashCardsApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Notifications.ensureChannel(this)
        ReminderScheduler.schedule(this)
    }
}
