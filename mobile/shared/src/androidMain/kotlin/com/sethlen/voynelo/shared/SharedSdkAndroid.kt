package com.sethlen.voynelo.shared // pragma: allowlist secret

import android.content.Context
import com.sethlen.voynelo.shared.data.local.favouritesDatabaseBuilder // pragma: allowlist secret
import org.koin.core.Koin
import org.koin.dsl.KoinAppDeclaration

/**
 * Android entry that wires the local Room database without exposing Room types
 * to the application module classpath.
 */
fun SharedSdk.startAndroid(
    context: Context,
    apiBaseUrl: String,
    appDeclaration: KoinAppDeclaration = {},
): Koin =
    start(
        apiBaseUrl = apiBaseUrl,
        databaseBuilder = favouritesDatabaseBuilder(context),
        appDeclaration = appDeclaration,
    )
