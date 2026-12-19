package com.sethlen.voynelo.ui // pragma: allowlist secret

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.sethlen.voynelo.R // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret

@Composable
fun AppError.toUserMessage(): String =
    when (this) {
        is AppError.Network -> stringResource(R.string.error_offline_unreachable, displayNetworkDetail(message))
        is AppError.Offline -> stringResource(R.string.error_offline, displayNetworkDetail(message))
        is AppError.Http -> stringResource(R.string.error_http, status, displayHttpDetail(message))
        is AppError.NotFound -> displayHttpDetail(message)
        is AppError.Serialization -> stringResource(R.string.error_parse, displayParseDetail(message))
        is AppError.Unknown -> localizedKnownCopy(extractPublishedErrorMessage(message))
    }

fun AppError.isOffline(): Boolean = this is AppError.Network || this is AppError.Offline
