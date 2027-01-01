package com.basova.neuroDiagnost.controller

import com.basova.neuroDiagnost.dto.patient.CreatePatientRequest
import com.basova.neuroDiagnost.dto.patient.PatientResponse
import com.basova.neuroDiagnost.dto.patient.UpdatePatientRequest
import org.springframework.http.ResponseEntity

interface PatientController {
    fun create(request: CreatePatientRequest): ResponseEntity<PatientResponse>

    fun findById(id: Long): ResponseEntity<PatientResponse>

    fun findBySpecialistId(specialistId: Long): ResponseEntity<List<PatientResponse>>

    fun update(
        id: Long,
        request: UpdatePatientRequest
    ): ResponseEntity<PatientResponse>

    fun delete(id: Long): ResponseEntity<Void>
}
