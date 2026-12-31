package com.leprompt.foundit.ui

import com.leprompt.foundit.ui.screens.notifications.NotificationsViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.leprompt.foundit.AppContainer
import com.leprompt.foundit.FoundItApplication
import com.leprompt.foundit.ui.screens.activity.MyActivityViewModel
import com.leprompt.foundit.ui.screens.auth.AuthViewModel
import com.leprompt.foundit.ui.screens.chat.ChatViewModel
import com.leprompt.foundit.ui.screens.claim.ClaimViewModel
import com.leprompt.foundit.ui.screens.create.CreateReportViewModel
import com.leprompt.foundit.ui.screens.detail.ReportDetailViewModel
import com.leprompt.foundit.ui.screens.feed.FeedViewModel
import com.leprompt.foundit.ui.screens.handover.HandoverViewModel
import com.leprompt.foundit.ui.screens.moderation.ModerationViewModel
import com.leprompt.foundit.ui.screens.profile.ProfileViewModel

private val CreationExtras.container: AppContainer
    get() = (requireNotNull(this[APPLICATION_KEY]) as FoundItApplication).container

object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { AuthViewModel(container.userRepository, container.seeder) }
        initializer { FeedViewModel(container.reportRepository, container.userRepository, container.notificationRepository) }
        initializer {
            CreateReportViewModel(
                createSavedStateHandle(), container.reportRepository, container.userRepository,
                container.photoStore, container.workScheduler,
            )
        }
        initializer {
            ReportDetailViewModel(
                createSavedStateHandle(), container.reportRepository,
                container.claimRepository, container.userRepository,
                container.notificationRepository, container.workScheduler,
            )
        }
        initializer {
            ClaimViewModel(
                createSavedStateHandle(), container.reportRepository, container.claimRepository,
                container.userRepository, container.workScheduler,
            )
        }
        initializer {
            MyActivityViewModel(container.reportRepository, container.claimRepository, container.userRepository, container.workScheduler)
        }
        initializer {
            ChatViewModel(
                createSavedStateHandle(), container.chatRepository, container.claimRepository, container.userRepository,
                container.notificationRepository, container.workScheduler,
            )
        }
        initializer {
            HandoverViewModel(createSavedStateHandle(), container.claimRepository, container.userRepository, container.workScheduler)
        }
        initializer { NotificationsViewModel(container.notificationRepository, container.userRepository) }
        initializer { ProfileViewModel(container.userRepository) }
        initializer { ModerationViewModel(container.reportRepository, container.userRepository) }
    }
}
