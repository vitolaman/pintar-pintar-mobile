package com.getmobilestack.kmp.pintar.designsystem

import kotlin.test.Test
import kotlin.test.assertEquals

class FormatTest {
    private val now = isoToEpochMillis("2026-11-28T10:00:00.000Z")!!

    @Test
    fun relativeTimesFollowTheWeb() {
        assertEquals("baru saja", formatRelative("2026-11-28T09:59:30.000Z", now))
        assertEquals("5 menit lalu", formatRelative("2026-11-28T09:55:00.000Z", now))
        assertEquals("3 jam lalu", formatRelative("2026-11-28T07:00:00.000Z", now))
        assertEquals("6 hari lalu", formatRelative("2026-11-22T10:00:00.000Z", now))
        assertEquals("21 Nov 2026", formatRelative("2026-11-21T10:00:00.000Z", now))
    }

    @Test
    fun futureTimesAreNowAndUnreadableTimesAreEmpty() {
        assertEquals("baru saja", formatRelative("2026-11-28T10:05:00.000Z", now))
        assertEquals("", formatRelative("kemarin", now))
        assertEquals("", formatRelative(null, now))
    }

    @Test
    fun countBadgesCapAt99() {
        assertEquals("7", formatBadgeCount(7))
        assertEquals("99", formatBadgeCount(99))
        assertEquals("99+", formatBadgeCount(100))
    }

    @Test
    fun bundleSavingLabelFollowsTheWeb() {
        assertEquals(null, bundleSavingLabel(emptyList()))
        assertEquals(null, bundleSavingLabel(listOf(0, 0)))
        assertEquals("Hemat 20%", bundleSavingLabel(listOf(20, 20)))
        assertEquals("Hemat s/d 35%", bundleSavingLabel(listOf(10, 0, 35)))
    }
}
