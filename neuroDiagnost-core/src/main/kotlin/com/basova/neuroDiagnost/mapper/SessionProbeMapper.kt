package com.basova.neuroDiagnost.mapper

import com.basova.neuroDiagnost.dto.examination.SessionProbeResponse
import com.basova.neuroDiagnost.entity.examination.SessionProbe

fun toResponse(sessionProbe: SessionProbe): SessionProbeResponse =
    SessionProbeResponse(
        probeId = requireNotNull(sessionProbe.probe.id),
        name = sessionProbe.probe.name,
        instruction = sessionProbe.probe.instruction,
        sortOrder = sessionProbe.sortOrder,
        status = sessionProbe.status,
        note = sessionProbe.note,
        startedAt = sessionProbe.startedAt,
        completedAt = sessionProbe.completedAt
    )
