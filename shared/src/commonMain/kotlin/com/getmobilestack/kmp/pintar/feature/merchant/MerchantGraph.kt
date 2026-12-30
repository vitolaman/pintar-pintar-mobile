package com.getmobilestack.kmp.pintar.feature.merchant

import androidx.navigation.NavGraphBuilder
import androidx.navigation.toRoute
import com.getmobilestack.kmp.pintar.app.MerchantAnalyticsRoute
import com.getmobilestack.kmp.pintar.app.MerchantBalanceRoute
import com.getmobilestack.kmp.pintar.app.MerchantClassEditRoute
import com.getmobilestack.kmp.pintar.app.MerchantClassRoute
import com.getmobilestack.kmp.pintar.app.MerchantCustomersRoute
import com.getmobilestack.kmp.pintar.app.MerchantDashboardRoute
import com.getmobilestack.kmp.pintar.app.MerchantMoreRoute
import com.getmobilestack.kmp.pintar.app.MerchantProductsRoute
import com.getmobilestack.kmp.pintar.app.MerchantProfileRoute
import com.getmobilestack.kmp.pintar.app.MerchantSalesRoute
import com.getmobilestack.kmp.pintar.app.ProSubscriptionRoute
import com.getmobilestack.kmp.pintar.app.screen

/** Merchant workspace routes: five bottom-bar tabs plus the class manager, class form, customers, analytics, Pro and the merchant's own profile. */
fun NavGraphBuilder.merchantGraph() {
    screen<MerchantDashboardRoute> { MerchantDashboardScreen() }
    screen<MerchantSalesRoute> { MerchantSalesScreen() }
    screen<MerchantProductsRoute> { MerchantProductsScreen() }
    screen<MerchantBalanceRoute> { MerchantBalanceScreen() }
    screen<MerchantMoreRoute> { MerchantMoreScreen() }
    screen<MerchantClassRoute> { entry -> MerchantClassScreen(entry.toRoute()) }
    screen<MerchantClassEditRoute> { entry -> MerchantClassEditScreen(entry.toRoute()) }
    screen<MerchantCustomersRoute> { MerchantCustomersScreen() }
    screen<MerchantAnalyticsRoute> { MerchantAnalyticsScreen() }
    screen<MerchantProfileRoute> { entry -> MerchantProfileScreen(entry.toRoute()) }
    screen<ProSubscriptionRoute> { ProSubscriptionScreen() }
}
