package com.basova.neuroDiagnost.repository.examination

import com.basova.neuroDiagnost.entity.examination.SessionProbe
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface SessionProbeRepository : JpaRepository<SessionProbe, Long> {
    fun findAllBySessionIdOrderBySortOrder(sessionId: Long): List<SessionProbe>

    fun existsBySessionIdAndProbeId(
        sessionId: Long,
        probeId: Long
    ): Boolean

    fun findBySessionIdAndProbeId(
        sessionId: Long,
        probeId: Long
    ): SessionProbe?
}
