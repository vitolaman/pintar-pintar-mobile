package com.getmobilestack.kmp.pintar.feature.account

import com.getmobilestack.kmp.pintar.account.AccountProfile
import com.getmobilestack.kmp.pintar.app.AccountRoute
import com.getmobilestack.kmp.pintar.app.MentorAccountRoute
import com.getmobilestack.kmp.pintar.app.MerchantMoreRoute
import com.getmobilestack.kmp.pintar.app.MerchantProfileRoute
import com.getmobilestack.kmp.pintar.app.MerchantRegisterRoute
import com.getmobilestack.kmp.pintar.app.SettingsRoute
import com.getmobilestack.kmp.pintar.app.Workspace
import com.getmobilestack.kmp.pintar.feature.account.ProfileMenuEntry.Account
import com.getmobilestack.kmp.pintar.feature.account.ProfileMenuEntry.MentorAccount
import com.getmobilestack.kmp.pintar.feature.account.ProfileMenuEntry.MentorDashboard
import com.getmobilestack.kmp.pintar.feature.account.ProfileMenuEntry.MerchantDashboard
import com.getmobilestack.kmp.pintar.feature.account.ProfileMenuEntry.MerchantMenu
import com.getmobilestack.kmp.pintar.feature.account.ProfileMenuEntry.MerchantProfile
import com.getmobilestack.kmp.pintar.feature.account.ProfileMenuEntry.MerchantSignUp
import com.getmobilestack.kmp.pintar.feature.account.ProfileMenuEntry.Settings
import com.getmobilestack.kmp.pintar.feature.account.ProfileMenuEntry.SignOut
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProfileMenuTest {
    private val learner = AccountProfile(id = "user-1", name = "Ani", email = "a@example.com")
    private val merchant = learner.copy(isMerchant = true, merchantId = "merchant-9")
    private val mentor = learner.copy(isMentor = true, mentorId = "mentor-3")
    private val both = merchant.copy(isMentor = true, mentorId = "mentor-3")

    @Test fun `signed out or not loaded gets only the account entry, so no menu`() {
        assertEquals(listOf<ProfileMenuEntry>(Account), profileMenuEntries(null, Workspace.Learner))
        assertFalse(profileMenuAvailable(profileMenuEntries(null, Workspace.Learner)))
    }

    @Test fun `learner only gets the web's entries for a user`() {
        assertEquals(listOf(Account, Settings, MerchantSignUp, SignOut), profileMenuEntries(learner, Workspace.Learner))
    }

    @Test fun `merchant gets their profile and dashboard`() {
        assertEquals(
            listOf(Account, MerchantProfile("merchant-9"), MerchantDashboard, Settings, SignOut),
            profileMenuEntries(merchant, Workspace.Learner),
        )
    }

    @Test fun `merchant without a merchant id gets the dashboard but no profile`() {
        val expected = listOf(Account, MerchantDashboard, Settings, SignOut)
        assertEquals(expected, profileMenuEntries(learner.copy(isMerchant = true), Workspace.Learner))
        assertEquals(expected, profileMenuEntries(learner.copy(isMerchant = true, merchantId = " "), Workspace.Learner))
    }

    @Test fun `a merchant id without the merchant role is ignored`() {
        assertEquals(profileMenuEntries(learner, Workspace.Learner), profileMenuEntries(learner.copy(merchantId = "merchant-9"), Workspace.Learner))
    }

    @Test fun `mentor gets the mentor dashboard and merchant sign-up`() {
        assertEquals(listOf(Account, MentorDashboard, Settings, MerchantSignUp, SignOut), profileMenuEntries(mentor, Workspace.Learner))
    }

    @Test fun `each mode adds its own page next to its dashboard`() {
        assertEquals(
            listOf(Account, MerchantProfile("merchant-9"), MerchantDashboard, MerchantMenu, MentorDashboard, Settings, SignOut),
            profileMenuEntries(both, Workspace.Merchant),
        )
        assertEquals(
            listOf(Account, MerchantProfile("merchant-9"), MerchantDashboard, MentorDashboard, MentorAccount, Settings, SignOut),
            profileMenuEntries(both, Workspace.Mentor),
        )
    }

    @Test fun `the menu opens for every signed-in account in every mode`() {
        assertTrue(profileMenuAvailable(profileMenuEntries(learner, Workspace.Learner)))
        assertTrue(profileMenuAvailable(profileMenuEntries(both, Workspace.Merchant)))
        assertTrue(profileMenuAvailable(profileMenuEntries(both, Workspace.Mentor)))
    }

    @Test fun `the active mode's dashboard is marked`() {
        assertTrue(isActiveMode(MerchantDashboard, Workspace.Merchant))
        assertTrue(isActiveMode(MentorDashboard, Workspace.Mentor))
        assertFalse(isActiveMode(MerchantDashboard, Workspace.Learner))
        assertFalse(isActiveMode(MentorDashboard, Workspace.Merchant))
        assertFalse(isActiveMode(Account, Workspace.Learner))
    }

    @Test fun `profil pengguna shows the Akun page, from other modes by switching back first`() {
        assertEquals(ProfileDestination.Tab(AccountRoute), destinationOf(Account, Workspace.Learner))
        assertEquals(ProfileDestination.Mode(Workspace.Learner, AccountRoute), destinationOf(Account, Workspace.Merchant))
        assertEquals(ProfileDestination.Mode(Workspace.Learner, AccountRoute), destinationOf(Account, Workspace.Mentor))
    }

    @Test fun `profiles and forms open over the current screen without changing mode`() {
        assertEquals(ProfileDestination.Page(MerchantProfileRoute("merchant-9")), destinationOf(MerchantProfile("merchant-9"), Workspace.Mentor))
        assertEquals(ProfileDestination.Page(SettingsRoute), destinationOf(Settings, Workspace.Merchant))
        assertEquals(ProfileDestination.Page(MerchantRegisterRoute), destinationOf(MerchantSignUp, Workspace.Learner))
    }

    @Test fun `the dashboards switch mode and each mode's page is its tab`() {
        assertEquals(ProfileDestination.Mode(Workspace.Merchant), destinationOf(MerchantDashboard, Workspace.Learner))
        assertEquals(ProfileDestination.Mode(Workspace.Mentor), destinationOf(MentorDashboard, Workspace.Merchant))
        assertEquals(ProfileDestination.Tab(MerchantMoreRoute), destinationOf(MerchantMenu, Workspace.Merchant))
        assertEquals(ProfileDestination.Tab(MentorAccountRoute), destinationOf(MentorAccount, Workspace.Mentor))
    }

    @Test fun `keluar signs out`() {
        assertEquals(ProfileDestination.SignOut, destinationOf(SignOut, Workspace.Learner))
    }
}
