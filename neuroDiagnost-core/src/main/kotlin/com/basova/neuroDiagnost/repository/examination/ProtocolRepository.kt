package com.basova.neuroDiagnost.repository.examination

import com.basova.neuroDiagnost.entity.examination.Protocol
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface ProtocolRepository : JpaRepository<Protocol, Long>
