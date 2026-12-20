package com.sethlen.voynelo.api.error // pragma: allowlist secret

import com.sethlen.voynelo.api.web.CorrelationIdFilter // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleNotFoundException // pragma: allowlist secret
import com.sethlen.voynelo.regionconfig.RegionManifestValidationException // pragma: allowlist secret
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.ConstraintViolationException
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.resource.NoResourceFoundException

@RestControllerAdvice
class GlobalExceptionHandler {
    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(NoResourceFoundException::class, ScheduleNotFoundException::class)
    fun notFound(
        ex: Exception,
        request: HttpServletRequest,
    ): ResponseEntity<ApiError> = build(HttpStatus.NOT_FOUND, "Not Found", ex.message ?: "Resource not found", request)

    @ExceptionHandler(
        MethodArgumentNotValidException::class,
        ConstraintViolationException::class,
        MissingServletRequestParameterException::class,
        MethodArgumentTypeMismatchException::class,
        HttpMessageNotReadableException::class,
        IllegalArgumentException::class,
        RegionManifestValidationException::class,
    )
    fun badRequest(
        ex: Exception,
        request: HttpServletRequest,
    ): ResponseEntity<ApiError> {
        val details =
            when (ex) {
                is MethodArgumentNotValidException ->
                    ex.bindingResult.fieldErrors.map { "${it.field}: ${it.defaultMessage}" }
                is ConstraintViolationException ->
                    ex.constraintViolations.map { "${it.propertyPath}: ${it.message}" }
                is RegionManifestValidationException -> ex.errors
                else -> emptyList()
            }
        return build(HttpStatus.BAD_REQUEST, "Bad Request", ex.message ?: "Invalid request", request, details)
    }

    @ExceptionHandler(Exception::class)
    fun generic(
        ex: Exception,
        request: HttpServletRequest,
    ): ResponseEntity<ApiError> {
        log.error("Unhandled error on {}", request.requestURI, ex)
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error", "Unexpected server error", request)
    }

    private fun build(
        status: HttpStatus,
        error: String,
        message: String,
        request: HttpServletRequest,
        details: List<String> = emptyList(),
    ): ResponseEntity<ApiError> {
        val correlationId = request.getAttribute(CorrelationIdFilter.ATTRIBUTE)?.toString()
            ?: request.getHeader(CorrelationIdFilter.HEADER)
        return ResponseEntity.status(status).body(
            ApiError(
                status = status.value(),
                error = error,
                message = message,
                path = request.requestURI,
                correlationId = correlationId,
                details = details,
            ),
        )
    }
}
