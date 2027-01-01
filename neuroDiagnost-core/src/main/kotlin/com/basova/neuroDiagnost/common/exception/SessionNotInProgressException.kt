package com.basova.neuroDiagnost.common.exception

import com.basova.neuroDiagnost.common.sessionNotInProgress

class SessionNotInProgressException(
    sessionId: Long
) : RuntimeException(sessionNotInProgress(sessionId))
