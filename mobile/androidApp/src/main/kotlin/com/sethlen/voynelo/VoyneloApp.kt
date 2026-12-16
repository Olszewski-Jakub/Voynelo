package com.sethlen.voynelo // pragma: allowlist secret

import android.app.Application
import com.sethlen.voynelo.di.androidModule // pragma: allowlist secret
import com.sethlen.voynelo.shared.SharedSdk // pragma: allowlist secret
import com.sethlen.voynelo.shared.startAndroid // pragma: allowlist secret
import org.koin.android.ext.koin.androidContext

class VoyneloApp : Application() { // pragma: allowlist secret
    override fun onCreate() {
        super.onCreate()
        SharedSdk.startAndroid(
            context = this,
            apiBaseUrl = BuildConfig.API_BASE_URL,
        ) { // pragma: allowlist secret
            androidContext(this@VoyneloApp) // pragma: allowlist secret
            modules(androidModule)
        }
    }
}
