package com.basova.neuroDiagnost.repository.examination

import com.basova.neuroDiagnost.entity.examination.ProbeParameter
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface ProbeParameterRepository : JpaRepository<ProbeParameter, Long> {
    @EntityGraph(attributePaths = ["parameter"])
    fun findAllByProbeIdOrderBySortOrder(probeId: Long): List<ProbeParameter>
}
