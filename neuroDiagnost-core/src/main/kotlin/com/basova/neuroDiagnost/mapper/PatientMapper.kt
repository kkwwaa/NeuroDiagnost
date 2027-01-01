package com.basova.neuroDiagnost.mapper

import com.basova.neuroDiagnost.dto.patient.PatientResponse
import com.basova.neuroDiagnost.entity.Patient

fun toResponse(patient: Patient): PatientResponse =
    PatientResponse(
        id = requireNotNull(patient.id),
        fullName = patient.fullName,
        birthDate = patient.birthDate,
        sex = patient.sex,
        parentName = patient.parentName,
        phone = patient.phone,
        anamnesis = patient.anamnesis,
        specialistId = requireNotNull(patient.specialist.id),
        createdAt = patient.createdAt
    )
