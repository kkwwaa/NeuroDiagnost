package com.basova.neuroDiagnost.controller

import com.basova.neuroDiagnost.dto.examination.CreateSessionRequest
import com.basova.neuroDiagnost.dto.examination.ProbeParameterResponse
import com.basova.neuroDiagnost.dto.examination.SessionProbeResponse
import com.basova.neuroDiagnost.dto.examination.SessionResponse
import com.basova.neuroDiagnost.dto.examination.SubmitResponsesRequest
import org.springframework.http.ResponseEntity

interface SessionController {
    fun create(request: CreateSessionRequest): ResponseEntity<SessionResponse>

    fun findById(id: Long): ResponseEntity<SessionResponse>

    fun findProbes(sessionId: Long): ResponseEntity<List<SessionProbeResponse>>

    fun findProbeParameters(
        sessionId: Long,
        probeId: Long
    ): ResponseEntity<List<ProbeParameterResponse>>

    fun submitResponses(
        sessionId: Long,
        probeId: Long,
        request: SubmitResponsesRequest
    ): ResponseEntity<Void>
}
