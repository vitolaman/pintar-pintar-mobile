package com.getmobilestack.kmp.pintar.feature.account

import androidx.navigation.NavGraphBuilder
import com.getmobilestack.kmp.pintar.app.*

/** Routes owned by this feature. */
fun NavGraphBuilder.accountGraph() {
    screen<AccountRoute> { PlaceholderScreen("Akun", showBack = false) }
    screen<ProfileEditRoute> { PlaceholderScreen("Edit Profil") }
    screen<SettingsRoute> { PlaceholderScreen("Pengaturan") }
    screen<NotificationSettingsRoute> { PlaceholderScreen("Notifikasi") }
    screen<SecuritySettingsRoute> { PlaceholderScreen("Keamanan") }
    screen<ThemeSettingsRoute> { PlaceholderScreen("Tampilan") }
    screen<DeleteAccountRoute> { PlaceholderScreen("Hapus Akun") }
    screen<HelpRoute> { PlaceholderScreen("Pusat Bantuan") }
    screen<MerchantRegisterRoute> { PlaceholderScreen("Daftar Merchant") }
    screen<MentorRegisterRoute> { PlaceholderScreen("Daftar Mentor") }
}
