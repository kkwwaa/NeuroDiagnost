package com.basova.neuroDiagnost.repository.examination

import com.basova.neuroDiagnost.entity.examination.Session
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface SessionRepository : JpaRepository<Session, Long>
