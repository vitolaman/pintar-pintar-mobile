package com.getmobilestack.kmp.pintar.feature.account

import com.getmobilestack.kmp.pintar.account.AccountProfile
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

    @Test fun `mentor gets their public profile by user id, not mentor id`() {
        assertEquals(
            listOf(ProfileMenuEntry.Account, ProfileMenuEntry.Mentor("user-1")),
            profileMenuEntries(learner.copy(isMentor = true, mentorId = "mentor-3")),
        )
    }

    @Test fun `merchant and mentor get all three in order`() {
        assertEquals(
            listOf(ProfileMenuEntry.Account, ProfileMenuEntry.Merchant("merchant-9"), ProfileMenuEntry.Mentor("user-1")),
            profileMenuEntries(learner.copy(isMerchant = true, merchantId = "merchant-9", isMentor = true)),
        )
    }
}
