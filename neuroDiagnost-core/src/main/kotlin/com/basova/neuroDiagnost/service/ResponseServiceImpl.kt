package com.basova.neuroDiagnost.service

import com.basova.neuroDiagnost.common.DUPLICATE_PARAMETER_IDS
import com.basova.neuroDiagnost.common.EMPTY_RESPONSES
import com.basova.neuroDiagnost.common.NON_FINITE_NUMERIC_VALUE
import com.basova.neuroDiagnost.common.NUMERIC_VALUE_EXPECTED
import com.basova.neuroDiagnost.common.OPTION_ID_EXPECTED
import com.basova.neuroDiagnost.common.exception.InvalidResponseException
import com.basova.neuroDiagnost.common.exception.ProbeNotInSessionException
import com.basova.neuroDiagnost.common.exception.SessionNotFoundException
import com.basova.neuroDiagnost.common.exception.SessionNotInProgressException
import com.basova.neuroDiagnost.common.invalidOption
import com.basova.neuroDiagnost.common.invalidParameterResponse
import com.basova.neuroDiagnost.common.numericValueOutOfRange
import com.basova.neuroDiagnost.common.parameterNotInProbe
import com.basova.neuroDiagnost.dto.examination.ParameterResponseRequest
import com.basova.neuroDiagnost.dto.examination.SubmitResponsesRequest
import com.basova.neuroDiagnost.entity.examination.Parameter
import com.basova.neuroDiagnost.entity.examination.ParameterOption
import com.basova.neuroDiagnost.entity.examination.Response
import com.basova.neuroDiagnost.entity.examination.SessionProbe
import com.basova.neuroDiagnost.enum.ParameterValueType
import com.basova.neuroDiagnost.enum.SessionProbeStatus
import com.basova.neuroDiagnost.enum.SessionStatus
import com.basova.neuroDiagnost.repository.examination.ParameterOptionRepository
import com.basova.neuroDiagnost.repository.examination.ProbeParameterRepository
import com.basova.neuroDiagnost.repository.examination.ResponseRepository
import com.basova.neuroDiagnost.repository.examination.SessionProbeRepository
import com.basova.neuroDiagnost.repository.examination.SessionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ResponseServiceImpl(
    private val sessionRepository: SessionRepository,
    private val sessionProbeRepository: SessionProbeRepository,
    private val probeParameterRepository: ProbeParameterRepository,
    private val parameterOptionRepository: ParameterOptionRepository,
    private val responseRepository: ResponseRepository
) : ResponseService {
    @Transactional
    override fun submitResponses(
        sessionId: Long,
        probeId: Long,
        request: SubmitResponsesRequest
    ) {
        val parameterIds = request.responses.map { it.parameterId }
        validateParameterIds(parameterIds)

        val sessionProbe = getEditableSessionProbe(sessionId, probeId)

        val parametersById =
            probeParameterRepository
                .findAllByProbeIdOrderBySortOrder(probeId)
                .map { it.parameter }
                .associateBy { requireNotNull(it.id) }

        val optionsById = loadOptions(request.responses)

        validateResponses(
            probeId = probeId,
            responses = request.responses,
            parametersById = parametersById,
            optionsById = optionsById
        )

        val existingResponsesByParameterId =
            responseRepository
                .findAllBySessionProbeIdAndParameterIdIn(
                    requireNotNull(sessionProbe.id),
                    parameterIds
                ).associateBy { requireNotNull(it.parameter.id) }

        val responsesToSave =
            request.responses.map { response ->
                val parameter = parametersById.getValue(response.parameterId)
                val option = response.optionId?.let(optionsById::getValue)

                existingResponsesByParameterId[response.parameterId]?.apply {
                    numericValue = response.numericValue
                    this.option = option
                } ?: Response(
                    sessionProbe = sessionProbe,
                    parameter = parameter,
                    numericValue = response.numericValue,
                    option = option
                )
            }

        responseRepository.saveAll(responsesToSave)
    }

    private fun validateParameterIds(parameterIds: List<Long>) {
        if (parameterIds.isEmpty()) {
            throw InvalidResponseException(EMPTY_RESPONSES)
        }

        if (parameterIds.size != parameterIds.toSet().size) {
            throw InvalidResponseException(DUPLICATE_PARAMETER_IDS)
        }
    }

    private fun getEditableSessionProbe(
        sessionId: Long,
        probeId: Long
    ): SessionProbe {
        lockAndCheckSession(sessionId)

        val sessionProbe =
            sessionProbeRepository
                .findBySessionIdAndProbeId(sessionId, probeId)
                ?: throw ProbeNotInSessionException(sessionId, probeId)

        return sessionProbe
    }

    private fun lockAndCheckSession(sessionId: Long) {
        val session =
            sessionRepository.findForUpdateById(sessionId)
                ?: throw SessionNotFoundException(sessionId)

        if (session.status != SessionStatus.IN_PROGRESS) {
            throw SessionNotInProgressException(sessionId)
        }
    }

    private fun loadOptions(responses: List<ParameterResponseRequest>): Map<Long, ParameterOption> {
        val optionIds = responses.mapNotNull { it.optionId }.distinct()

        if (optionIds.isEmpty()) {
            return emptyMap()
        }

        return parameterOptionRepository
            .findAllById(optionIds)
            .associateBy { requireNotNull(it.id) }
    }

    private fun validateResponses(
        probeId: Long,
        responses: List<ParameterResponseRequest>,
        parametersById: Map<Long, Parameter>,
        optionsById: Map<Long, ParameterOption>
    ) {
        responses.forEach { response ->
            val parameter =
                parametersById[response.parameterId]
                    ?: rejectResponse(
                        response.parameterId,
                        parameterNotInProbe(probeId)
                    )

            when (parameter.valueType) {
                ParameterValueType.NUMBER -> {
                    validateNumericResponse(response, parameter)
                }

                ParameterValueType.OPTION -> {
                    validateOptionResponse(response, parameter, optionsById)
                }
            }
        }
    }

    private fun validateNumericResponse(
        response: ParameterResponseRequest,
        parameter: Parameter
    ) {
        val numericValue = response.numericValue

        if (numericValue == null || response.optionId != null) {
            rejectResponse(response.parameterId, NUMERIC_VALUE_EXPECTED)
        }

        if (!numericValue.isFinite()) {
            rejectResponse(response.parameterId, NON_FINITE_NUMERIC_VALUE)
        }

        val minValue = parameter.minValue
        val maxValue = parameter.maxValue

        val belowMinimum = minValue != null && numericValue < minValue
        val aboveMaximum = maxValue != null && numericValue > maxValue

        if (belowMinimum || aboveMaximum) {
            rejectResponse(
                response.parameterId,
                numericValueOutOfRange(minValue, maxValue)
            )
        }
    }

    private fun validateOptionResponse(
        response: ParameterResponseRequest,
        parameter: Parameter,
        optionsById: Map<Long, ParameterOption>
    ) {
        val optionId = response.optionId

        if (optionId == null || response.numericValue != null) {
            rejectResponse(response.parameterId, OPTION_ID_EXPECTED)
        }

        val option = optionsById[optionId]

        if (option == null || option.parameter.id != parameter.id) {
            rejectResponse(response.parameterId, invalidOption(optionId))
        }
    }

    private fun rejectResponse(
        parameterId: Long,
        reason: String
    ): Nothing =
        throw InvalidResponseException(
            invalidParameterResponse(parameterId, reason)
        )
}
