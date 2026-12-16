package com.sethlen.voynelo.ui // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret

fun AppError.toUserMessage(): String =
    when (this) {
        is AppError.Network -> "Offline or unreachable: $message"
        is AppError.Offline -> "Offline: $message"
        is AppError.Http -> "HTTP $status: $message"
        is AppError.NotFound -> message
        is AppError.Serialization -> "Could not parse response: $message"
        is AppError.Unknown -> message
    }

fun AppError.isOffline(): Boolean = this is AppError.Network || this is AppError.Offline
