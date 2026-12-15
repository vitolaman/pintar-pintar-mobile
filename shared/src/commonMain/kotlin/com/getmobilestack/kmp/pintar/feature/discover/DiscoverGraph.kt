package com.getmobilestack.kmp.pintar.feature.discover

import androidx.navigation.NavGraphBuilder
import androidx.navigation.toRoute
import com.getmobilestack.kmp.pintar.app.MerchantStoreRoute
import com.getmobilestack.kmp.pintar.app.screen

/** Public merchant profile route (opened from Bursa Karir, public mentor profiles, or Merchant workspace). */
fun NavGraphBuilder.discoverGraph() {
    screen<MerchantStoreRoute> { entry -> MerchantStoreScreen(entry.toRoute()) }
}
