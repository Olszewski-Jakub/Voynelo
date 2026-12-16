package com.sethlen.voynelo // pragma: allowlist secret

import android.app.Application
import com.sethlen.voynelo.di.androidModule // pragma: allowlist secret
import com.sethlen.voynelo.shared.SharedSdk // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.favouritesDatabaseBuilder // pragma: allowlist secret
import org.koin.android.ext.koin.androidContext

class VoyneloApp : Application() { // pragma: allowlist secret
    override fun onCreate() {
        super.onCreate()
        SharedSdk.start(
            apiBaseUrl = BuildConfig.API_BASE_URL,
            databaseBuilder = favouritesDatabaseBuilder(this),
        ) { // pragma: allowlist secret
            androidContext(this@VoyneloApp) // pragma: allowlist secret
            modules(androidModule)
        }
    }
}
