package com.getmobilestack.kmp.pintar.feature.account

import com.getmobilestack.kmp.pintar.account.AccountProfile
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import kotlin.test.Test
import kotlin.test.assertEquals

class AccountRulesTest {
    @Test fun `password strength grows with length and variety`() {
        assertEquals(BadgeTone.Red, passwordStrength("abc").third)
        assertEquals(BadgeTone.Amber, passwordStrength("abcdefg1").third)
        assertEquals(BadgeTone.Green, passwordStrength("Abcdefgh12!x").third)
    }

    @Test fun `notification groups follow the profile roles`() {
        val learner = AccountProfile(id = "u", name = "Ani", email = "a@example.com")
        assertEquals(listOf("Belajar & Akun"), preferenceGroups(learner).map { it.first })
        assertEquals(listOf("Belajar & Akun", "Mentor", "Merchant"), preferenceGroups(learner.copy(isMentor = true, isMerchant = true)).map { it.first })
        assertEquals(listOf("Belajar & Akun"), preferenceGroups(null).map { it.first })
    }
}
