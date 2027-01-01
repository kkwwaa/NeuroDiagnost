package com.basova.neuroDiagnost.dto.examination

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Positive

@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Ответ на параметр пробы")
data class ParameterResponseRequest(
    @field:Positive
    @Schema(
        description = "ID параметра",
        example = "10",
        required = true
    )
    val parameterId: Long,

    @Schema(
        description = "Числовое значение для параметра типа NUMBER",
        example = "5.0"
    )
    val numericValue: Double? = null,

    @field:Positive
    @Schema(
        description = "ID выбранного варианта для параметра типа OPTION",
        example = "23"
    )
    val optionId: Long? = null
)
