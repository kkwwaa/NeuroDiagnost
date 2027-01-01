package com.basova.neuroDiagnost.controller

import com.basova.neuroDiagnost.dto.examination.CreateSessionRequest
import com.basova.neuroDiagnost.dto.examination.ProbeParameterResponse
import com.basova.neuroDiagnost.dto.examination.SessionProbeResponse
import com.basova.neuroDiagnost.dto.examination.SessionResponse
import com.basova.neuroDiagnost.dto.examination.SubmitResponsesRequest
import com.basova.neuroDiagnost.service.ResponseService
import com.basova.neuroDiagnost.service.SessionService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/sessions")
@Tag(name = "Sessions")
class SessionControllerImpl(
    private val sessionService: SessionService,
    private val responseService: ResponseService
) : SessionController {
    @PostMapping
    @ApiResponse(responseCode = "201", description = "Сессия создана")
    override fun create(
        @Valid @RequestBody request: CreateSessionRequest
    ): ResponseEntity<SessionResponse> {
        val session = sessionService.create(request)
        return ResponseEntity.ok(session)
    }

    @GetMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "Сессия найден")
    override fun findById(
        @Parameter(description = "ID сессии", example = "1")
        @PathVariable id: Long
    ): ResponseEntity<SessionResponse> = ResponseEntity.ok(sessionService.findById(id))

    @Operation(
        summary = "Получить пробы сессии",
        description = "Возвращает список проб сессии в порядке их выполнения"
    )
    @GetMapping("/{sessionId}/probes")
    @ApiResponse(responseCode = "200", description = "Пробы сессии найдены")
    override fun findProbes(
        @Parameter(description = "ID сессии", example = "1")
        @PathVariable sessionId: Long
    ): ResponseEntity<List<SessionProbeResponse>> {
        val probes = sessionService.findProbes(sessionId)

        return ResponseEntity.ok(probes)
    }

    @Operation(
        summary = "Получить параметры пробы сессии",
        description = "Возвращает параметры указанной пробы в порядке их отображения"
    )
    @GetMapping("/{sessionId}/probes/{probeId}/parameters")
    @ApiResponse(responseCode = "200", description = "Параметры пробы найдены")
    override fun findProbeParameters(
        @Parameter(description = "ID сессии", example = "1")
        @PathVariable sessionId: Long,
        @Parameter(description = "ID пробы", example = "1")
        @PathVariable probeId: Long
    ): ResponseEntity<List<ProbeParameterResponse>> {
        val parameters = sessionService.findProbeParameters(sessionId, probeId)

        return ResponseEntity.ok(parameters)
    }

    @Operation(
        summary = "Сохранить ответы на параметры пробы",
        description = """
        Сохраняет переданные ответы на параметры указанной пробы.
        Существующие ответы обновляются, новые создаются.
        Непереданные ответы остаются без изменений.
    """
    )
    @PostMapping("/{sessionId}/probes/{probeId}/responses")
    @ApiResponse(
        responseCode = "204",
        description = "Ответы успешно сохранены"
    )
    override fun submitResponses(
        @Parameter(description = "ID сессии", example = "1")
        @PathVariable sessionId: Long,
        @Parameter(description = "ID пробы", example = "1")
        @PathVariable probeId: Long,
        @Valid @RequestBody request: SubmitResponsesRequest
    ): ResponseEntity<Void> {
        responseService.submitResponses(sessionId, probeId, request)
        return ResponseEntity.noContent().build()
    }
}
