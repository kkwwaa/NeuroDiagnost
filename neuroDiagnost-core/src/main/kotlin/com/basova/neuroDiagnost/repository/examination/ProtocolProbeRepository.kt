package com.basova.neuroDiagnost.repository.examination

import com.basova.neuroDiagnost.entity.examination.Protocol
import com.basova.neuroDiagnost.entity.examination.ProtocolProbe
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface ProtocolProbeRepository : JpaRepository<ProtocolProbe, Int> {
    fun findAllByProtocolIdOrderBySortOrder(protocolId: Long): List<ProtocolProbe>
}
