package com.basova.neuroDiagnost.common.exception

import com.basova.neuroDiagnost.common.probeAlreadyCompleted

class ProbeAlreadyCompletedException(
    sessionId: Long,
    probeId: Long
) : RuntimeException(probeAlreadyCompleted(sessionId, probeId))
