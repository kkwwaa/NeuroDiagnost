package com.basova.neuroDiagnost.repository.examination

import com.basova.neuroDiagnost.entity.examination.Response
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface ResponseRepository : JpaRepository<Response, Long> {

    fun findAllBySessionProbeIdAndParameterIdIn(
        sessionProbeId: Long,
        parameterIds: Collection<Long>
    ): List<Response>
}
