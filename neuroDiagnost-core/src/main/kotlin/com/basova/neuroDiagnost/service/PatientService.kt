package com.basova.neuroDiagnost.service

import com.basova.neuroDiagnost.dto.patient.CreatePatientRequest
import com.basova.neuroDiagnost.dto.patient.PatientResponse
import com.basova.neuroDiagnost.dto.patient.UpdatePatientRequest

interface PatientService {
    fun create(request: CreatePatientRequest): PatientResponse

    fun findById(patientId: Long): PatientResponse

    fun findAllBySpecialistId(specialistId: Long): List<PatientResponse>

    fun update(
        id: Long,
        request: UpdatePatientRequest
    ): PatientResponse

    fun delete(id: Long)
}
