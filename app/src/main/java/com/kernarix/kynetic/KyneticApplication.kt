package com.kernarix.kynetic

import android.app.Application
import com.kernarix.kynetic.core.common.DispatcherProvider
import com.kernarix.kynetic.core.domain.CatalogueSeeder
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class KyneticApplication : Application() {

    @Inject
    lateinit var catalogueSeeder: CatalogueSeeder

    @Inject
    lateinit var dispatcherProvider: DispatcherProvider

    private val appScope by lazy {
        CoroutineScope(SupervisorJob() + dispatcherProvider.io)
    }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            catalogueSeeder.seedIfNeeded()
        }
    }
}
