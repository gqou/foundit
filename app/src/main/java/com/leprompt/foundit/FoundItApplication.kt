package com.leprompt.foundit

import com.leprompt.foundit.data.repository.NotificationRepository
import com.leprompt.foundit.data.repository.LocalNotificationRepository
import com.leprompt.foundit.work.Notifier
import android.app.Application
import android.content.Context
import com.leprompt.foundit.data.DatabaseSeeder
import com.leprompt.foundit.data.local.FoundItDatabase
import com.leprompt.foundit.data.prefs.SessionPreferences
import com.leprompt.foundit.data.remote.MockRemoteDataSource
import com.leprompt.foundit.data.repository.ChatRepository
import com.leprompt.foundit.data.repository.ClaimRepository
import com.leprompt.foundit.data.repository.LocalChatRepository
import com.leprompt.foundit.data.repository.LocalClaimRepository
import com.leprompt.foundit.data.repository.LocalReportRepository
import com.leprompt.foundit.data.repository.LocalUserRepository
import com.leprompt.foundit.data.repository.ReportRepository
import com.leprompt.foundit.data.repository.UserRepository
import com.leprompt.foundit.work.NotificationHelper
import com.leprompt.foundit.work.WorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Dependency injection manual: satu tempat untuk membuat repository dan sumber data. */
class AppContainer(context: Context) {
    val database: FoundItDatabase = FoundItDatabase.get(context)
    val session = SessionPreferences(context)
    val reportRepository: ReportRepository = LocalReportRepository(database.reportDao(), database.userDao())
    val claimRepository: ClaimRepository = LocalClaimRepository(database)
    val chatRepository: ChatRepository = LocalChatRepository(database.messageDao(), database.claimDao())
    val userRepository: UserRepository = LocalUserRepository(database.userDao(), session)
    val notificationRepository: NotificationRepository = LocalNotificationRepository(database.notificationDao())
    val notifier = Notifier(context, notificationRepository, session)
    val seeder = DatabaseSeeder(database, MockRemoteDataSource(context))
    val workScheduler = WorkScheduler(context)
    val photoStore = PhotoStore(context)
}

class FoundItApplication : Application() {
    lateinit var container: AppContainer
        private set

    val appScope = CoroutineScope(SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
        container.workScheduler.schedulePeriodic()
    }
}
