package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.ApiConfig // pragma: allowlist secret
import com.sethlen.voynelo.shared.di.sharedModule // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCoverageUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.CoverageAction // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.CoverageUiState // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.createCoverageController // pragma: allowlist secret
import at.florianschuster.control.Controller
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.KoinAppDeclaration

object SharedSdk {
    private var started = false // pragma: allowlist secret

    fun start(
        apiBaseUrl: String,
        appDeclaration: KoinAppDeclaration = {},
    ): Koin {
        if (started) {
            stopKoin()
        }
        val koin =
            startKoin {
                appDeclaration()
                modules(sharedModule(ApiConfig(apiBaseUrl)))
            }.koin
        started = true
        return koin
    }

    fun coverageController(
        koin: Koin,
        scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    ): Controller<CoverageAction, CoverageUiState> =
        scope.createCoverageController(koin.get())

    fun getCoverageUseCase(koin: Koin): GetCoverageUseCase = koin.get()
}
