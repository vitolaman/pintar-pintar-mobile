package com.getmobilestack.kmp.pintar.app

/**
 * [current] followed by the rows of [next] that are not in it yet. A row added on the server between two page requests
 * moves the last row onto the next page as well, and a list that shows the same key twice crashes.
 */
fun <T> appendPage(current: List<T>, next: List<T>, itemId: (T) -> String): List<T> {
    val seen = current.mapTo(HashSet(), itemId)
    return current + next.filter { seen.add(itemId(it)) }
}

/** Every row of a list whose screen has no "Muat Lebih Banyak". [fetch] returns a page and the number of pages. */
suspend fun <T> allPages(itemId: (T) -> String, fetch: suspend (page: Int) -> Pair<List<T>, Int>): List<T> {
    var rows = emptyList<T>()
    var page = 1
    do {
        val (data, totalPages) = fetch(page)
        rows = appendPage(rows, data, itemId)
        page++
    } while (page <= totalPages && data.isNotEmpty())
    return rows
}
