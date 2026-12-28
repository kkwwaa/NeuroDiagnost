package com.basova.neuroDiagnost.examination.session.repository

import com.basova.neuroDiagnost.examination.session.entity.SessionProbe
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface SessionProbeRepository : JpaRepository<SessionProbe, Long> {
    fun findAllBySessionIdOrderBySortOrder(sessionId: Long): List<SessionProbe>

    fun existsBySessionIdAndProbeId(
        sessionId: Long,
        probeId: Long
    ): Boolean
}
