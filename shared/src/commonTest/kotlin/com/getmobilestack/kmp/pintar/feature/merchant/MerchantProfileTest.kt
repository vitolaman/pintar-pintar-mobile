package com.getmobilestack.kmp.pintar.feature.merchant

import com.getmobilestack.kmp.pintar.app.WebConfig
import kotlin.test.Test
import kotlin.test.assertEquals

class MerchantProfileTest {
    @Test fun `landing page link matches the one the web copies`() {
        assertEquals("${WebConfig.BASE_URL}/merchant/merchant-9/link?private=true", landingPageUrl("merchant-9"))
    }

    @Test fun `landing page link keeps an odd merchant id inside its path segment`() {
        assertEquals("${WebConfig.BASE_URL}/merchant/a%2Fb/link?private=true", landingPageUrl("a/b"))
    }
}
