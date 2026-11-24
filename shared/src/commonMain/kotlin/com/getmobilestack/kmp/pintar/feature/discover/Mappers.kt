package com.getmobilestack.kmp.pintar.feature.discover

import com.getmobilestack.kmp.pintar.app.ProductRoute
import com.getmobilestack.kmp.pintar.catalog.CatalogItem
import com.getmobilestack.kmp.pintar.designsystem.ProductCardData
import com.getmobilestack.kmp.pintar.detail.ProductKind
import com.getmobilestack.kmp.pintar.detail.ProductReference

fun CatalogItem.toCard() = ProductCardData(
    id = id,
    type = type,
    title = title,
    merchantName = merchant.name,
    price = price,
    originalPrice = originalPrice.takeIf { it > price },
    rating = rating,
    imageUrl = imageUrl,
)

/** Route to a product's detail page; `type` is the API item type (kelas, bootcamp, digital). */
fun productRoute(id: String, type: String) = ProductRoute(id, type)

fun ProductRoute.reference(): ProductReference? = ProductKind.fromApiType(kind)?.let { ProductReference(id, it) }
