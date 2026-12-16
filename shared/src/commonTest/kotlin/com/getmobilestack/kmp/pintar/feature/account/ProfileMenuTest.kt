package com.getmobilestack.kmp.pintar.feature.account

import com.getmobilestack.kmp.pintar.account.AccountProfile
import com.getmobilestack.kmp.pintar.app.AccountRoute
import com.getmobilestack.kmp.pintar.app.MentorProfileRoute
import com.getmobilestack.kmp.pintar.app.MerchantProfileRoute
import com.getmobilestack.kmp.pintar.app.Workspace
import kotlin.test.Test
import kotlin.test.assertEquals

class ProfileMenuTest {
    private val learner = AccountProfile(id = "user-1", name = "Ani", email = "a@example.com")

    @Test fun `learner only, signed out or not loaded gets only the account entry`() {
        assertEquals(listOf<ProfileMenuEntry>(ProfileMenuEntry.Account), profileMenuEntries(learner))
        assertEquals(listOf<ProfileMenuEntry>(ProfileMenuEntry.Account), profileMenuEntries(null))
    }

    @Test fun `merchant gets their own merchant page`() {
        assertEquals(
            listOf(ProfileMenuEntry.Account, ProfileMenuEntry.Merchant("merchant-9")),
            profileMenuEntries(learner.copy(isMerchant = true, merchantId = "merchant-9")),
        )
    }

    @Test fun `merchant without a merchant id gets no merchant entry`() {
        assertEquals(listOf<ProfileMenuEntry>(ProfileMenuEntry.Account), profileMenuEntries(learner.copy(isMerchant = true)))
        assertEquals(listOf<ProfileMenuEntry>(ProfileMenuEntry.Account), profileMenuEntries(learner.copy(isMerchant = true, merchantId = " ")))
    }

    @Test fun `a merchant id without the merchant role is ignored`() {
        assertEquals(listOf<ProfileMenuEntry>(ProfileMenuEntry.Account), profileMenuEntries(learner.copy(merchantId = "merchant-9")))
    }

    @Test fun `mentor gets the mentor entry`() {
        assertEquals(
            listOf(ProfileMenuEntry.Account, ProfileMenuEntry.Mentor),
            profileMenuEntries(learner.copy(isMentor = true, mentorId = "mentor-3")),
        )
    }

    @Test fun `merchant and mentor get all three in order`() {
        assertEquals(
            listOf(ProfileMenuEntry.Account, ProfileMenuEntry.Merchant("merchant-9"), ProfileMenuEntry.Mentor),
            profileMenuEntries(learner.copy(isMerchant = true, merchantId = "merchant-9", isMentor = true)),
        )
    }

    @Test fun `profil akun stays in learner mode on the Akun tab`() {
        assertEquals(ProfileDestination(null, AccountRoute), destinationOf(ProfileMenuEntry.Account))
    }

    @Test fun `profil merchant switches to merchant mode and opens the merchant's own profile`() {
        assertEquals(
            ProfileDestination(Workspace.Merchant, MerchantProfileRoute("merchant-9")),
            destinationOf(ProfileMenuEntry.Merchant("merchant-9")),
        )
    }

    @Test fun `profil mentor switches to mentor mode and opens the mentor profile`() {
        assertEquals(ProfileDestination(Workspace.Mentor, MentorProfileRoute), destinationOf(ProfileMenuEntry.Mentor))
    }
}
