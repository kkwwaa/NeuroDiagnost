package com.basova.neuroDiagnost.common

const val ERRORS = "errors"
const val PATIENT_NOT_FOUND = "Patient not found"
const val PROTOCOL_NOT_FOUND = "Protocol not found"
const val SPECIALIST_NOT_FOUND = "Specialist not found"
const val SESSION_NOT_FOUND = "Session not found"
const val PROBE_NOT_IN_SESSION = "Probe not in session"

const val VALIDATION_ERROR = "Validation error"
const val REQUEST_VALIDATION_FAILED = "Request validation failed"
const val INVALID_VALUE = "Invalid value"
const val INVALID_REQUEST_BODY = "Invalid request body"

const val INVALID_RESPONSE = "Invalid response"
const val SESSION_NOT_IN_PROGRESS = "Session is not in progress"
const val PROBE_ALREADY_COMPLETED = "Probe is already completed"

const val EMPTY_RESPONSES = "At least one response is required"
const val DUPLICATE_PARAMETER_IDS = "Duplicate parameter IDs"

const val NUMERIC_VALUE_EXPECTED = "Only numericValue must be provided"
const val OPTION_ID_EXPECTED = "Only optionId must be provided"
const val NON_FINITE_NUMERIC_VALUE = "Numeric value must be finite"

fun patientNotFound(id: Long) = "Patient with id=$id not found"

fun specialistNotFound(id: Long) = "Specialist with id=$id not found"

fun protocolNotFound(id: Long) = "Protocol with id=$id not found"

fun sessionNotFound(id: Long) = "Session with id=$id not found"

fun probeNotInSession(
    sessionId: Long,
    probeId: Long
) = "Probe with id=$probeId not in session with id=$sessionId"

fun sessionNotInProgress(sessionId: Long) = "Session with id=$sessionId is not in progress"

fun probeAlreadyCompleted(
    sessionId: Long,
    probeId: Long
) = "Probe with id=$probeId in session with id=$sessionId is already completed"

fun invalidParameterResponse(
    parameterId: Long,
    reason: String
) = "Invalid response for parameter with id=$parameterId: $reason"

fun parameterNotInProbe(probeId: Long) = "Parameter does not belong to probe with id=$probeId"

fun numericValueOutOfRange(
    minValue: Double?,
    maxValue: Double?
) = "Numeric value is outside the allowed range (min=$minValue, max=$maxValue)"

fun invalidOption(optionId: Long) = "Option with id=$optionId does not exist or does not belong to the parameter"
