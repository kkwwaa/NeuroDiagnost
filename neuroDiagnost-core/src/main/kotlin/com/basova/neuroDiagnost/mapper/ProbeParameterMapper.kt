package com.basova.neuroDiagnost.mapper

import com.basova.neuroDiagnost.dto.examination.ParameterOptionResponse
import com.basova.neuroDiagnost.dto.examination.ProbeParameterResponse
import com.basova.neuroDiagnost.entity.examination.ParameterOption
import com.basova.neuroDiagnost.entity.examination.ProbeParameter

fun toResponse(
    probeParameter: ProbeParameter,
    options: List<ParameterOption>
): ProbeParameterResponse {
    val parameter = probeParameter.parameter

    return ProbeParameterResponse(
        parameterId = requireNotNull(parameter.id),
        name = parameter.name,
        valueType = parameter.valueType,
        direction = parameter.direction,
        minValue = parameter.minValue,
        maxValue = parameter.maxValue,
        weight = parameter.weight,
        sortOrder = probeParameter.sortOrder,
        options =
            options.map {
                toResponse(it)
            }
    )
}

fun toResponse(option: ParameterOption): ParameterOptionResponse =
    ParameterOptionResponse(
        optionId = requireNotNull(option.id),
        value = option.value,
        sortOrder = option.sortOrder
    )
