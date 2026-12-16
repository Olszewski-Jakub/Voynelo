package com.sethlen.voynelo.shared.di // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.ApiConfig // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.CoverageRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.HttpClientFactory // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.KtorCoverageRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.FavouritesStore // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.InMemoryFavouritesStore // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCoverageUseCase // pragma: allowlist secret
import org.koin.core.module.Module
import org.koin.dsl.module

fun sharedModule(apiConfig: ApiConfig): Module =
    module {
        single { apiConfig }
        single { HttpClientFactory.create(get()) }
        single<CoverageRepository> { KtorCoverageRepository(get()) }
        single { GetCoverageUseCase(get()) }
        single<FavouritesStore> { InMemoryFavouritesStore() }
    }
