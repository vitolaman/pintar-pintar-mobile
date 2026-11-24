package com.getmobilestack.kmp.pintar.feature.merchant

import androidx.navigation.NavGraphBuilder
import com.getmobilestack.kmp.pintar.app.*

/** Routes owned by this feature. */
fun NavGraphBuilder.merchantGraph() {
    screen<MerchantDashboardRoute> { PlaceholderScreen("Dashboard", showBack = false) }
    screen<MerchantSalesRoute> { PlaceholderScreen("Penjualan", showBack = false) }
    screen<MerchantProductsRoute> { PlaceholderScreen("Produk", showBack = false) }
    screen<MerchantBalanceRoute> { PlaceholderScreen("Saldo", showBack = false) }
    screen<MerchantMoreRoute> { PlaceholderScreen("Lainnya", showBack = false) }
    screen<MerchantClassRoute> { PlaceholderScreen("Kelola Kelas") }
    screen<MerchantClassEditRoute> { PlaceholderScreen("Kelas") }
    screen<MerchantCustomersRoute> { PlaceholderScreen("Pelanggan") }
    screen<MerchantAnalyticsRoute> { PlaceholderScreen("Analitik") }
}
