package com.sethlen.voynelo.ui // pragma: allowlist secret

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.sethlen.voynelo.R // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret

@Composable
fun AppError.toUserMessage(): String =
    when (this) {
        is AppError.Network -> stringResource(R.string.error_offline_unreachable, message)
        is AppError.Offline -> stringResource(R.string.error_offline, message)
        is AppError.Http -> stringResource(R.string.error_http, status, message)
        is AppError.NotFound -> localizedKnownCopy(message)
        is AppError.Serialization -> stringResource(R.string.error_parse, message)
        is AppError.Unknown -> localizedKnownCopy(message)
    }

fun AppError.isOffline(): Boolean = this is AppError.Network || this is AppError.Offline
