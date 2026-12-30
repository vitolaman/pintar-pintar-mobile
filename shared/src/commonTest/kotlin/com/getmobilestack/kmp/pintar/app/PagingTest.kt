package com.getmobilestack.kmp.pintar.app

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class PagingTest {
    @Test fun `a row that moved to the next page is listed once`() {
        assertEquals(listOf("3", "2", "1"), appendPage(listOf("3", "2"), listOf("2", "1")) { it })
        assertEquals(listOf("a"), appendPage(emptyList(), listOf("a", "a")) { it })
    }

    @Test fun `all pages are read in order, and an empty page ends the list`() = runBlocking {
        val asked = mutableListOf<Int>()
        assertEquals(listOf("1", "2", "3"), allPages({ it: String -> it }) { page -> asked += page; listOf(listOf("1", "2"), listOf("2", "3"))[page - 1] to 2 })
        assertEquals(listOf(1, 2), asked)
        assertEquals(emptyList(), allPages({ it: String -> it }) { emptyList<String>() to 9 })
    }
}
