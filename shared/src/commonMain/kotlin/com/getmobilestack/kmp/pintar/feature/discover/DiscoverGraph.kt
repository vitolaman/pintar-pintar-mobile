package com.getmobilestack.kmp.pintar.feature.discover

import androidx.navigation.NavGraphBuilder
import androidx.navigation.toRoute
import com.getmobilestack.kmp.pintar.app.*

/** Routes owned by this feature. */
fun NavGraphBuilder.discoverGraph() {
    screen<HomeRoute> { HomeScreen() }
    screen<ExploreRoute> { PlaceholderScreen("Jelajahi", showBack = false) }
    screen<SearchRoute> { PlaceholderScreen("Pencarian") }
    screen<ProductRoute> { entry -> ProductDetailScreen(entry.toRoute()) }
    screen<MerchantStoreRoute> { PlaceholderScreen("Toko Merchant") }
    screen<PromoRoute> { PlaceholderScreen("Promo") }
    screen<BundlesRoute> { PlaceholderScreen("Paket Bundling") }
    screen<WishlistRoute> { PlaceholderScreen("Wishlist") }
    screen<CartRoute> { PlaceholderScreen("Keranjang") }
    screen<CheckoutRoute> { PlaceholderScreen("Checkout") }
    screen<OrdersRoute> { PlaceholderScreen("Riwayat Pesanan") }
}
