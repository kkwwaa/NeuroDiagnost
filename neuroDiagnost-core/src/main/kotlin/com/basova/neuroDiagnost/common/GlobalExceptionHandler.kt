package com.basova.neuroDiagnost.common

import com.basova.neuroDiagnost.common.exception.InvalidResponseException
import com.basova.neuroDiagnost.common.exception.PatientNotFoundException
import com.basova.neuroDiagnost.common.exception.ProbeAlreadyCompletedException
import com.basova.neuroDiagnost.common.exception.ProbeNotInSessionException
import com.basova.neuroDiagnost.common.exception.ProtocolNotFoundException
import com.basova.neuroDiagnost.common.exception.SessionNotFoundException
import com.basova.neuroDiagnost.common.exception.SessionNotInProgressException
import com.basova.neuroDiagnost.common.exception.SpecialistNotFoundException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.HandlerMethodValidationException
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException

@RestControllerAdvice
class GlobalExceptionHandler {
    @ExceptionHandler(PatientNotFoundException::class)
    fun handlePatientNotFound(exception: PatientNotFoundException): ProblemDetail =
        ProblemDetail
            .forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.message ?: PATIENT_NOT_FOUND
            ).apply {
                title = PATIENT_NOT_FOUND
            }

    @ExceptionHandler(SpecialistNotFoundException::class)
    fun handleSpecialistNotFound(exception: SpecialistNotFoundException): ProblemDetail =
        ProblemDetail
            .forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.message ?: SPECIALIST_NOT_FOUND
            ).apply {
                title = SPECIALIST_NOT_FOUND
            }

    @ExceptionHandler(ProtocolNotFoundException::class)
    fun handleProtocolNotFound(exception: ProtocolNotFoundException): ProblemDetail =
        ProblemDetail
            .forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.message ?: PROTOCOL_NOT_FOUND
            ).apply {
                title = PROTOCOL_NOT_FOUND
            }

    @ExceptionHandler(SessionNotFoundException::class)
    fun handleSessionNotFound(exception: SessionNotFoundException): ProblemDetail =
        ProblemDetail
            .forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.message ?: SESSION_NOT_FOUND
            ).apply {
                title = SESSION_NOT_FOUND
            }

    @ExceptionHandler(ProbeNotInSessionException::class)
    fun handleProbeNotInSession(exception: ProbeNotInSessionException): ProblemDetail =
        ProblemDetail
            .forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.message ?: PROBE_NOT_IN_SESSION
            ).apply {
                title = PROBE_NOT_IN_SESSION
            }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(exception: MethodArgumentNotValidException): ProblemDetail {
        val errors =
            exception.bindingResult
                .fieldErrors
                .associate {
                    it.field to (it.defaultMessage ?: INVALID_VALUE)
                }

        return ProblemDetail
            .forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                REQUEST_VALIDATION_FAILED
            ).apply {
                title = VALIDATION_ERROR
                setProperty(ERRORS, errors)
            }
    }

    @ExceptionHandler(InvalidResponseException::class)
    fun handleInvalidResponse(
        exception: InvalidResponseException
    ): ProblemDetail = ProblemDetail
        .forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            exception.message ?: INVALID_RESPONSE
        ).apply {
            title = INVALID_RESPONSE
        }

    @ExceptionHandler(SessionNotInProgressException::class)
    fun handleSessionNotInProgress(
        exception: SessionNotInProgressException
    ): ProblemDetail = ProblemDetail
        .forStatusAndDetail(
            HttpStatus.CONFLICT,
            exception.message ?: SESSION_NOT_IN_PROGRESS
        ).apply {
            title = SESSION_NOT_IN_PROGRESS
        }

    @ExceptionHandler(ProbeAlreadyCompletedException::class)
    fun handleProbeAlreadyCompleted(
        exception: ProbeAlreadyCompletedException
    ): ProblemDetail = ProblemDetail
        .forStatusAndDetail(
            HttpStatus.CONFLICT,
            exception.message ?: PROBE_ALREADY_COMPLETED
        ).apply {
            title = PROBE_ALREADY_COMPLETED
        }

    @ExceptionHandler(HandlerMethodValidationException::class)
    fun handleMethodValidation(
        exception: HandlerMethodValidationException
    ): ProblemDetail {
        if (exception.isForReturnValue) {
            return exception.body
        }

        val fieldErrors = exception.beanResults
            .flatMap { it.fieldErrors }
            .associate { it.field to (it.defaultMessage ?: INVALID_VALUE) }

        val parameterErrors = exception.valueResults.associate {
            val parameter = it.methodParameter
            val name = parameter.parameterName ?: "arg${parameter.parameterIndex}"
            val message = it.resolvableErrors.firstOrNull()?.defaultMessage
                ?: INVALID_VALUE

            name to message
        }

        return ProblemDetail
            .forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                REQUEST_VALIDATION_FAILED
            ).apply {
                title = VALIDATION_ERROR
                setProperty(ERRORS, fieldErrors + parameterErrors)
            }
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleMessageNotReadable(): ProblemDetail = ProblemDetail
        .forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            INVALID_REQUEST_BODY
        ).apply {
            title = VALIDATION_ERROR
        }

    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun handleTypeMismatch(
        exception: MethodArgumentTypeMismatchException
    ): ProblemDetail = ProblemDetail
        .forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            REQUEST_VALIDATION_FAILED
        ).apply {
            title = VALIDATION_ERROR
            setProperty(ERRORS, mapOf(exception.name to INVALID_VALUE))
        }
}
