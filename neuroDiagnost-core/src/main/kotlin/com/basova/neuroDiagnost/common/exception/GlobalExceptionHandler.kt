package com.basova.neuroDiagnost.common.exception

import com.basova.neuroDiagnost.common.ERRORS
import com.basova.neuroDiagnost.common.INVALID_VALUE
import com.basova.neuroDiagnost.common.PATIENT_NOT_FOUND
import com.basova.neuroDiagnost.common.PROBE_NOT_IN_SESSION
import com.basova.neuroDiagnost.common.PROTOCOL_NOT_FOUND
import com.basova.neuroDiagnost.common.REQUEST_VALIDATION_FAILED
import com.basova.neuroDiagnost.common.SESSION_NOT_FOUND
import com.basova.neuroDiagnost.common.SPECIALIST_NOT_FOUND
import com.basova.neuroDiagnost.common.VALIDATION_ERROR
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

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
}
