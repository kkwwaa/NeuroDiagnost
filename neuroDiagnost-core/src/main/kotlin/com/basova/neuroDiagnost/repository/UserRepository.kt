package com.basova.neuroDiagnost.repository

import com.basova.neuroDiagnost.entity.User
import org.springframework.data.jpa.repository.JpaRepository

interface UserRepository : JpaRepository<User, Long>
