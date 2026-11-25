package com.getmobilestack.kmp.pintar.feature.discover

import androidx.navigation.NavGraphBuilder
import androidx.navigation.toRoute
import com.getmobilestack.kmp.pintar.app.BundlesRoute
import com.getmobilestack.kmp.pintar.app.CartRoute
import com.getmobilestack.kmp.pintar.app.CheckoutRoute
import com.getmobilestack.kmp.pintar.app.ExploreRoute
import com.getmobilestack.kmp.pintar.app.HomeRoute
import com.getmobilestack.kmp.pintar.app.MerchantStoreRoute
import com.getmobilestack.kmp.pintar.app.OrderPaymentRoute
import com.getmobilestack.kmp.pintar.app.OrdersRoute
import com.getmobilestack.kmp.pintar.app.ProductRoute
import com.getmobilestack.kmp.pintar.app.PromoRoute
import com.getmobilestack.kmp.pintar.app.SearchRoute
import com.getmobilestack.kmp.pintar.app.WishlistRoute
import com.getmobilestack.kmp.pintar.app.screen

/** Routes owned by the discover feature: browsing, detail pages, shopping, orders and order payment. */
fun NavGraphBuilder.discoverGraph() {
    screen<HomeRoute> { HomeScreen() }
    screen<ExploreRoute> { entry -> ExploreScreen(entry.toRoute()) }
    screen<SearchRoute> { SearchScreen() }
    screen<ProductRoute> { entry -> ProductDetailScreen(entry.toRoute()) }
    screen<MerchantStoreRoute> { entry -> MerchantStoreScreen(entry.toRoute()) }
    screen<PromoRoute> { PromoScreen() }
    screen<BundlesRoute> { BundlesScreen() }
    screen<WishlistRoute> { WishlistScreen() }
    screen<CartRoute> { CartScreen() }
    screen<CheckoutRoute> { entry -> CheckoutScreen(entry.toRoute()) }
    screen<OrdersRoute> { OrdersScreen() }
    screen<OrderPaymentRoute> { entry -> OrderPaymentScreen(entry.toRoute()) }
}
