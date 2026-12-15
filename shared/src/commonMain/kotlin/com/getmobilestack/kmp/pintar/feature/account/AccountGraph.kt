package com.getmobilestack.kmp.pintar.feature.account

import androidx.navigation.NavGraphBuilder
import androidx.navigation.toRoute
import com.getmobilestack.kmp.pintar.app.AccountRoute
import com.getmobilestack.kmp.pintar.app.BlockedUsersRoute
import com.getmobilestack.kmp.pintar.app.CertificatesRoute
import com.getmobilestack.kmp.pintar.app.DeleteAccountRoute
import com.getmobilestack.kmp.pintar.app.HelpRoute
import com.getmobilestack.kmp.pintar.app.LearningHistoryRoute
import com.getmobilestack.kmp.pintar.app.MentorRegisterRoute
import com.getmobilestack.kmp.pintar.app.MerchantRegisterRoute
import com.getmobilestack.kmp.pintar.app.NotificationSettingsRoute
import com.getmobilestack.kmp.pintar.app.NotificationsRoute
import com.getmobilestack.kmp.pintar.app.ProfileEditRoute
import com.getmobilestack.kmp.pintar.app.PublicProfileRoute
import com.getmobilestack.kmp.pintar.app.SecuritySettingsRoute
import com.getmobilestack.kmp.pintar.app.SettingsRoute
import com.getmobilestack.kmp.pintar.app.ThemeSettingsRoute
import com.getmobilestack.kmp.pintar.app.screen

/** Routes owned by the account feature. */
fun NavGraphBuilder.accountGraph() {
    screen<AccountRoute> { AccountScreen() }
    screen<NotificationsRoute> { NotificationsScreen() }
    screen<ProfileEditRoute> { ProfileEditScreen() }
    screen<SettingsRoute> { SettingsScreen() }
    screen<NotificationSettingsRoute> { NotificationSettingsScreen() }
    screen<SecuritySettingsRoute> { SecuritySettingsScreen() }
    screen<BlockedUsersRoute> { BlockedUsersScreen() }
    screen<ThemeSettingsRoute> { ThemeSettingsScreen() }
    screen<DeleteAccountRoute> { DeleteAccountScreen() }
    screen<HelpRoute> { HelpScreen() }
    screen<MerchantRegisterRoute> { MerchantRegisterScreen() }
    screen<MentorRegisterRoute> { MentorRegisterScreen() }
    screen<CertificatesRoute> { CertificatesScreen() }
    screen<LearningHistoryRoute> { LearningHistoryScreen() }
    screen<PublicProfileRoute> { entry -> PublicProfileScreen(entry.toRoute()) }
}
