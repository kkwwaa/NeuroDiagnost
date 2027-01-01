package com.basova.neuroDiagnost.service

import com.basova.neuroDiagnost.dto.examination.CreateSessionRequest
import com.basova.neuroDiagnost.dto.examination.ProbeParameterResponse
import com.basova.neuroDiagnost.dto.examination.SessionProbeResponse
import com.basova.neuroDiagnost.dto.examination.SessionResponse

interface SessionService {
    fun create(request: CreateSessionRequest): SessionResponse

    fun findById(sessionId: Long): SessionResponse

    fun findProbes(sessionId: Long): List<SessionProbeResponse>

    fun findProbeParameters(
        sessionId: Long,
        probeId: Long
    ): List<ProbeParameterResponse>
}
