package com.getmobilestack.kmp.pintar.feature.merchant

import androidx.navigation.NavGraphBuilder
import androidx.navigation.toRoute
import com.getmobilestack.kmp.pintar.app.*

/** Routes owned by this feature. */
fun NavGraphBuilder.merchantGraph() {
    screen<MerchantDashboardRoute> { MerchantDashboardScreen() }
    screen<MerchantSalesRoute> { MerchantSalesScreen() }
    screen<MerchantProductsRoute> { MerchantProductsScreen() }
    screen<MerchantBalanceRoute> { MerchantBalanceScreen() }
    screen<MerchantMoreRoute> { PlaceholderScreen("Lainnya", showBack = false) }
    screen<MerchantClassRoute> { entry -> MerchantClassScreen(entry.toRoute()) }
    screen<MerchantClassEditRoute> { entry -> MerchantClassEditScreen(entry.toRoute()) }
    screen<MerchantCustomersRoute> { PlaceholderScreen("Pelanggan") }
    screen<MerchantAnalyticsRoute> { PlaceholderScreen("Analitik") }
}
