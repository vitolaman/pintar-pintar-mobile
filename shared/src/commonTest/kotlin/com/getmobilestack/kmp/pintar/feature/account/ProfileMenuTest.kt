package com.getmobilestack.kmp.pintar.feature.account

import com.getmobilestack.kmp.pintar.account.AccountProfile
import com.getmobilestack.kmp.pintar.app.AccountRoute
import com.getmobilestack.kmp.pintar.app.MerchantProfileRoute
import com.getmobilestack.kmp.pintar.app.MerchantRegisterRoute
import com.getmobilestack.kmp.pintar.app.SettingsRoute
import com.getmobilestack.kmp.pintar.app.Workspace
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProfileMenuTest {
    private val learner = AccountProfile(id = "user-1", name = "Ani", email = "a@example.com")

    @Test fun `signed out or not loaded gets only the account entry`() {
        assertEquals(listOf<ProfileMenuEntry>(ProfileMenuEntry.Account), profileMenuEntries(null))
    }

    @Test fun `learner only gets the account, settings and merchant sign-up, like the web`() {
        assertEquals(
            listOf(ProfileMenuEntry.Account, ProfileMenuEntry.Settings, ProfileMenuEntry.MerchantSignUp),
            profileMenuEntries(learner),
        )
    }

    @Test fun `merchant gets their profile, their dashboard and settings`() {
        assertEquals(
            listOf(
                ProfileMenuEntry.Account,
                ProfileMenuEntry.MerchantProfile("merchant-9"),
                ProfileMenuEntry.MerchantDashboard,
                ProfileMenuEntry.Settings,
            ),
            profileMenuEntries(learner.copy(isMerchant = true, merchantId = "merchant-9")),
        )
    }

    @Test fun `merchant without a merchant id gets the dashboard but no profile`() {
        val expected = listOf(ProfileMenuEntry.Account, ProfileMenuEntry.MerchantDashboard, ProfileMenuEntry.Settings)
        assertEquals(expected, profileMenuEntries(learner.copy(isMerchant = true)))
        assertEquals(expected, profileMenuEntries(learner.copy(isMerchant = true, merchantId = " ")))
    }

    @Test fun `a merchant id without the merchant role is ignored`() {
        assertEquals(profileMenuEntries(learner), profileMenuEntries(learner.copy(merchantId = "merchant-9")))
    }

    @Test fun `mentor gets the mentor dashboard, settings and merchant sign-up`() {
        assertEquals(
            listOf(
                ProfileMenuEntry.Account,
                ProfileMenuEntry.MentorDashboard,
                ProfileMenuEntry.Settings,
                ProfileMenuEntry.MerchantSignUp,
            ),
            profileMenuEntries(learner.copy(isMentor = true, mentorId = "mentor-3")),
        )
    }

    @Test fun `merchant and mentor get the web's order`() {
        assertEquals(
            listOf(
                ProfileMenuEntry.Account,
                ProfileMenuEntry.MerchantProfile("merchant-9"),
                ProfileMenuEntry.MerchantDashboard,
                ProfileMenuEntry.MentorDashboard,
                ProfileMenuEntry.Settings,
            ),
            profileMenuEntries(learner.copy(isMerchant = true, merchantId = "merchant-9", isMentor = true)),
        )
    }

    @Test fun `the menu opens in learner mode for every signed-in account, not when signed out`() {
        val all = profileMenuEntries(learner.copy(isMerchant = true, merchantId = "merchant-9", isMentor = true))
        assertTrue(profileMenuAvailable(Workspace.Learner, all))
        assertTrue(profileMenuAvailable(Workspace.Learner, profileMenuEntries(learner)))
        assertFalse(profileMenuAvailable(Workspace.Merchant, all))
        assertFalse(profileMenuAvailable(Workspace.Mentor, all))
        assertFalse(profileMenuAvailable(Workspace.Learner, profileMenuEntries(null)))
    }

    @Test fun `daftar sebagai merchant opens the merchant registration form`() {
        assertEquals(ProfileDestination.Page(MerchantRegisterRoute), destinationOf(ProfileMenuEntry.MerchantSignUp))
    }

    @Test fun `profil pengguna switches to the Akun tab`() {
        assertEquals(ProfileDestination.Tab(AccountRoute), destinationOf(ProfileMenuEntry.Account))
    }

    @Test fun `profil merchant opens the merchant's own profile without changing mode`() {
        assertEquals(
            ProfileDestination.Page(MerchantProfileRoute("merchant-9")),
            destinationOf(ProfileMenuEntry.MerchantProfile("merchant-9")),
        )
    }

    @Test fun `the dashboards switch mode`() {
        assertEquals(ProfileDestination.Mode(Workspace.Merchant), destinationOf(ProfileMenuEntry.MerchantDashboard))
        assertEquals(ProfileDestination.Mode(Workspace.Mentor), destinationOf(ProfileMenuEntry.MentorDashboard))
    }

    @Test fun `pengaturan opens the settings page`() {
        assertEquals(ProfileDestination.Page(SettingsRoute), destinationOf(ProfileMenuEntry.Settings))
    }
}
