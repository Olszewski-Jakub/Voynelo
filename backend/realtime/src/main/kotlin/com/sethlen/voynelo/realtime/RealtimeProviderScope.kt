package com.sethlen.voynelo.realtime // pragma: allowlist secret

/**
 * Preferred realtime providers for the default region.
 * Empty means every loaded feed is in scope.
 */
fun interface RealtimeProviderScope {
    fun preferredProviderIds(): List<String>
}
