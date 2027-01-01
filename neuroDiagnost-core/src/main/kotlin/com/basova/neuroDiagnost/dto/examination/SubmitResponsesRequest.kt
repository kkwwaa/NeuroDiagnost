package com.basova.neuroDiagnost.dto.examination

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonSetter
import com.fasterxml.jackson.annotation.Nulls
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import jakarta.validation.constraints.NotEmpty

@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Данные для сохранения ответов пробы")
data class SubmitResponsesRequest(
    @field:NotEmpty
    @field:Valid
    @JsonSetter(contentNulls = Nulls.FAIL)
    @Schema(description = "Список ответов на параметры пробы")
    val responses: List<ParameterResponseRequest>
)
