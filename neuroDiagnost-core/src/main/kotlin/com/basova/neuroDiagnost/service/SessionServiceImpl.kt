package com.basova.neuroDiagnost.service

import com.basova.neuroDiagnost.common.exception.PatientNotFoundException
import com.basova.neuroDiagnost.common.exception.ProbeNotInSessionException
import com.basova.neuroDiagnost.common.exception.ProtocolNotFoundException
import com.basova.neuroDiagnost.common.exception.SessionNotFoundException
import com.basova.neuroDiagnost.dto.examination.CreateSessionRequest
import com.basova.neuroDiagnost.dto.examination.ProbeParameterResponse
import com.basova.neuroDiagnost.dto.examination.SessionProbeResponse
import com.basova.neuroDiagnost.dto.examination.SessionResponse
import com.basova.neuroDiagnost.entity.examination.Session
import com.basova.neuroDiagnost.entity.examination.SessionProbe
import com.basova.neuroDiagnost.enum.SessionProbeStatus
import com.basova.neuroDiagnost.enum.SessionStatus
import com.basova.neuroDiagnost.mapper.toResponse
import com.basova.neuroDiagnost.repository.PatientRepository
import com.basova.neuroDiagnost.repository.examination.ParameterOptionRepository
import com.basova.neuroDiagnost.repository.examination.ProbeParameterRepository
import com.basova.neuroDiagnost.repository.examination.ProtocolProbeRepository
import com.basova.neuroDiagnost.repository.examination.ProtocolRepository
import com.basova.neuroDiagnost.repository.examination.SessionProbeRepository
import com.basova.neuroDiagnost.repository.examination.SessionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class SessionServiceImpl(
    val sessionRepository: SessionRepository,
    val patientRepository: PatientRepository,
    val protocolRepository: ProtocolRepository,
    val protocolProbeRepository: ProtocolProbeRepository,
    val sessionProbeRepository: SessionProbeRepository,
    val probeParameterRepository: ProbeParameterRepository,
    val parameterOptionRepository: ParameterOptionRepository
) : SessionService {
    @Transactional
    override fun create(request: CreateSessionRequest): SessionResponse {
        val patient =
            patientRepository
                .findById(request.patientId)
                .orElseThrow {
                    PatientNotFoundException(request.patientId)
                }

        val protocol =
            protocolRepository
                .findById(request.protocolId)
                .orElseThrow {
                    ProtocolNotFoundException(request.protocolId)
                }

        val session =
            Session(
                patient = patient,
                protocol = protocol,
                status = SessionStatus.IN_PROGRESS
            )

        val savedSession = sessionRepository.save(session)

        val sessionProbes =
            protocolProbeRepository
                .findAllByProtocolIdOrderBySortOrder(request.protocolId)
                .map { protocolProbe ->
                    SessionProbe(
                        session = savedSession,
                        probe = protocolProbe.probe,
                        sortOrder = protocolProbe.sortOrder,
                        status = SessionProbeStatus.NOT_STARTED
                    )
                }

        sessionProbeRepository.saveAll(sessionProbes)

        return toResponse(savedSession)
    }

    @Transactional(readOnly = true)
    override fun findById(sessionId: Long): SessionResponse {
        val session = getSessionById(sessionId)

        return toResponse(session)
    }

    @Transactional(readOnly = true)
    override fun findProbes(sessionId: Long): List<SessionProbeResponse> {
        checkSessionExists(sessionId)

        val sessionProbes =
            sessionProbeRepository
                .findAllBySessionIdOrderBySortOrder(sessionId)
                .map {
                    toResponse(it)
                }

        return sessionProbes
    }

    @Transactional(readOnly = true)
    override fun findProbeParameters(
        sessionId: Long,
        probeId: Long
    ): List<ProbeParameterResponse> {
        checkSessionExists(sessionId)

        if (!sessionProbeRepository.existsBySessionIdAndProbeId(sessionId, probeId)) {
            throw ProbeNotInSessionException(sessionId, probeId)
        }

        val probeParameters =
            probeParameterRepository
                .findAllByProbeIdOrderBySortOrder(probeId)

        if (probeParameters.isEmpty()) {
            return emptyList()
        }

        val parameterIds =
            probeParameters.map {
                requireNotNull(it.parameter.id)
            }

        val optionsByParameterId =
            parameterOptionRepository
                .findAllByParameterIdInOrderByParameterIdAscSortOrderAsc(parameterIds)
                .groupBy {
                    requireNotNull(it.parameter.id)
                }

        return probeParameters.map { probeParameter ->
            val parameterId = requireNotNull(probeParameter.parameter.id)

            toResponse(
                probeParameter = probeParameter,
                options = optionsByParameterId[parameterId].orEmpty()
            )
        }
    }

    private fun getSessionById(id: Long): Session =
        sessionRepository
            .findById(id)
            .orElseThrow {
                SessionNotFoundException(id)
            }

    private fun checkSessionExists(id: Long) {
        getSessionById(id)
    }
}
