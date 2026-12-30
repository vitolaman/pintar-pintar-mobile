package com.getmobilestack.kmp.pintar.text

/**
 * The longest texts the backend accepts (`src/common/text-limits.ts`, raised 2026-12-29). Forms cap at the same length
 * that their repository checks, so a long text is never refused after it was typed.
 */
object TextLimits {
    /** Class and chapter descriptions. */
    const val LONG_CONTENT = 50_000

    /** Quiz answers, discussion topics and community posts. */
    const val TEACHING_TEXT = 20_000

    /** Replies in discussions and communities. */
    const val REPLY = 10_000

    /** Bios and reviews. */
    const val PROFILE_TEXT = 5_000

    /** Not raised: session feedback (`CheckInDto`) and the store description at sign-up (`RegisterMerchantDto`). */
    const val SHORT_FORM_TEXT = 2_000
}
