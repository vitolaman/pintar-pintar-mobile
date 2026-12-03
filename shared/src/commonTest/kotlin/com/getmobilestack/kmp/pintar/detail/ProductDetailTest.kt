package com.getmobilestack.kmp.pintar.detail

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProductDetailTest {
    @Test
    fun `maps api types to product kinds and website urls`() {
        assertEquals("classes", ProductKind.CLASS.apiPath)
        assertEquals("classes", ProductKind.BOOTCAMP.apiPath)
        assertEquals("digital-products", ProductKind.DIGITAL.apiPath)
        assertEquals(com.getmobilestack.kmp.pintar.app.WebConfig.BASE_URL + "/bootcamp/123", ProductReference("123", ProductKind.BOOTCAMP).websiteUrl())
        assertEquals(ProductKind.CLASS, ProductKind.fromApiType("kelas"))
        assertEquals(ProductKind.DIGITAL, ProductKind.fromApiType("digital"))
        assertNull(ProductKind.fromApiType("unknown"))
    }
}
