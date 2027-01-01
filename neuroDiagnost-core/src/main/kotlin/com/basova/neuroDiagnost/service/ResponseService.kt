package com.basova.neuroDiagnost.service

import com.basova.neuroDiagnost.dto.examination.SubmitResponsesRequest

interface ResponseService {
    fun submitResponses(
        sessionId: Long,
        probeId: Long,
        request: SubmitResponsesRequest
    )
}
