package com.basova.neuroDiagnost.mapper

import com.basova.neuroDiagnost.dto.examination.SessionResponse
import com.basova.neuroDiagnost.entity.examination.Session
import com.basova.neuroDiagnost.entity.examination.SessionProbe

fun toResponse(session: Session): SessionResponse =
    SessionResponse(
        id = requireNotNull(session.id),
        patientId = requireNotNull(session.patient.id),
        protocolId = requireNotNull(session.protocol.id),
        status = session.status,
        examinationDate = session.examinationDate
    )
