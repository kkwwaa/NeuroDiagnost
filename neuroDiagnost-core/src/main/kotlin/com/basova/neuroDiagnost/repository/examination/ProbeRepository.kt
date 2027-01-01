package com.basova.neuroDiagnost.repository.examination

import com.basova.neuroDiagnost.entity.examination.Probe
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface ProbeRepository : JpaRepository<Probe, Long>
