package com.sethlen.voynelo.api.ops // pragma: allowlist secret

import com.sethlen.voynelo.api.web.CorrelationIdFilter // pragma: allowlist secret
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

/**
 * Structured HTTP access log: method, path (query stripped), status, duration, correlation id.
 * Never logs Authorization/Cookie headers, request bodies, or query strings (credentials risk).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
class StructuredRequestLoggingFilter : OncePerRequestFilter() {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val started = System.nanoTime()
        try {
            filterChain.doFilter(request, response)
        } finally {
            val path = sanitizePath(request.requestURI)
            if (shouldLog(path)) {
                val durationMs = (System.nanoTime() - started) / 1_000_000L
                val correlationId =
                    (request.getAttribute(CorrelationIdFilter.ATTRIBUTE) as? String)
                        ?: response.getHeader(CorrelationIdFilter.HEADER)
                        ?: "-"
                log.info(
                    "http_request method={} path={} status={} durationMs={} correlationId={}",
                    request.method,
                    path,
                    response.status,
                    durationMs,
                    correlationId,
                )
            }
        }
    }

    companion object {
        fun sanitizePath(uri: String?): String {
            if (uri.isNullOrBlank()) return "/"
            val noQuery = uri.substringBefore('?')
            return noQuery.ifBlank { "/" }
        }

        fun shouldLog(path: String): Boolean {
            if (path.startsWith("/actuator/prometheus")) return false // pragma: allowlist secret
            if (path.startsWith("/actuator/health")) return false // pragma: allowlist secret
            if (path.startsWith("/actuator/metrics")) return false // pragma: allowlist secret
            return true
        }
    }
}
