package com.basova.neuroDiagnost

import com.basova.neuroDiagnost.common.exception.InvalidResponseException
import com.basova.neuroDiagnost.common.exception.ProbeAlreadyCompletedException
import com.basova.neuroDiagnost.common.exception.ProbeNotInSessionException
import com.basova.neuroDiagnost.common.exception.SessionNotFoundException
import com.basova.neuroDiagnost.common.exception.SessionNotInProgressException
import com.basova.neuroDiagnost.dto.examination.ParameterResponseRequest
import com.basova.neuroDiagnost.dto.examination.SubmitResponsesRequest
import com.basova.neuroDiagnost.entity.examination.Parameter
import com.basova.neuroDiagnost.entity.examination.ParameterOption
import com.basova.neuroDiagnost.entity.examination.ProbeParameter
import com.basova.neuroDiagnost.entity.examination.Response
import com.basova.neuroDiagnost.entity.examination.Session
import com.basova.neuroDiagnost.entity.examination.SessionProbe
import com.basova.neuroDiagnost.enum.ParameterDirection
import com.basova.neuroDiagnost.enum.ParameterValueType
import com.basova.neuroDiagnost.enum.SessionProbeStatus
import com.basova.neuroDiagnost.enum.SessionStatus
import com.basova.neuroDiagnost.repository.examination.ParameterOptionRepository
import com.basova.neuroDiagnost.repository.examination.ProbeParameterRepository
import com.basova.neuroDiagnost.repository.examination.ResponseRepository
import com.basova.neuroDiagnost.repository.examination.SessionProbeRepository
import com.basova.neuroDiagnost.repository.examination.SessionRepository
import com.basova.neuroDiagnost.service.ResponseServiceImpl
import io.mockk.CapturingSlot
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.random.Random

class ResponseServiceTest {

    private val sessionRepository = mockk<SessionRepository>()
    private val sessionProbeRepository = mockk<SessionProbeRepository>()
    private val probeParameterRepository = mockk<ProbeParameterRepository>()
    private val parameterOptionRepository = mockk<ParameterOptionRepository>()
    private val responseRepository = mockk<ResponseRepository>()

    private val responseService = ResponseServiceImpl(
        sessionRepository = sessionRepository,
        sessionProbeRepository = sessionProbeRepository,
        probeParameterRepository = probeParameterRepository,
        parameterOptionRepository = parameterOptionRepository,
        responseRepository = responseRepository
    )

    private val sessionId = randomPositiveNumber()
    private val probeId = randomPositiveNumber()
    private val sessionProbeId = randomPositiveNumber()
    private val numberParameterId = randomPositiveNumber()
    private val optionParameterId = randomPositiveNumber()
    private val optionId = randomPositiveNumber()

    private val session = mockk<Session>()
    private val sessionProbe = mockk<SessionProbe>()

    private val numberParameter = createParameter(
        id = numberParameterId,
        type = ParameterValueType.NUMBER,
        minValue = MIN_VALUE,
        maxValue = MAX_VALUE
    )

    private val optionParameter = createParameter(
        id = optionParameterId,
        type = ParameterValueType.OPTION
    )

    private val option = ParameterOption(
        id = optionId,
        parameter = optionParameter,
        value = "Тестовый вариант",
        score = OPTION_SCORE,
        sortOrder = FIRST_SORT_ORDER
    )

    @Test
    fun `Сохраняет числовой ответ и ответ с вариантом`() {
        prepareValidContext(numberParameter, optionParameter)

        every {
            parameterOptionRepository.findAllById(listOf(optionId))
        } returns listOf(option)

        prepareExistingResponses(
            listOf(numberParameterId, optionParameterId)
        )

        val savedResponses = captureSavedResponses()

        submit(
            numericResponse(),
            optionResponse()
        )

        val responses = savedResponses.captured.associateBy {
            it.parameter.id
        }

        assertEquals(
            setOf(numberParameterId, optionParameterId),
            responses.keys
        )

        val numeric = responses.getValue(numberParameterId)
        val selected = responses.getValue(optionParameterId)

        assertNull(numeric.id)
        assertSame(sessionProbe, numeric.sessionProbe)
        assertEquals(VALID_NUMERIC_VALUE, requireNotNull(numeric.numericValue))
        assertNull(numeric.option)

        assertNull(selected.id)
        assertSame(sessionProbe, selected.sessionProbe)
        assertNull(selected.numericValue)
        assertSame(option, selected.option)

        verify(exactly = 1) {
            sessionRepository.findForUpdateById(sessionId)
            sessionProbeRepository.findBySessionIdAndProbeId(
                sessionId,
                probeId
            )
            probeParameterRepository.findAllByProbeIdOrderBySortOrder(probeId)
            parameterOptionRepository.findAllById(listOf(optionId))
            responseRepository.findAllBySessionProbeIdAndParameterIdIn(
                sessionProbeId,
                listOf(numberParameterId, optionParameterId)
            )
            responseRepository.saveAll(any<Iterable<Response>>())
        }
    }

    @Test
    fun `Обновляет существующий числовой ответ`() {
        prepareValidContext(numberParameter)

        val existingResponse = Response(
            id = randomPositiveNumber(),
            sessionProbe = sessionProbe,
            parameter = numberParameter,
            numericValue = INITIAL_NUMERIC_VALUE
        )

        prepareExistingResponses(
            listOf(numberParameterId),
            existingResponse
        )

        val savedResponses = captureSavedResponses()

        submit(numericResponse())

        val saved = savedResponses.captured.single()

        assertSame(existingResponse, saved)
        assertEquals(VALID_NUMERIC_VALUE, requireNotNull(saved.numericValue))
        assertNull(saved.option)

        verify(exactly = 1) {
            responseRepository.saveAll(any<Iterable<Response>>())
        }

        verify(exactly = 0) {
            parameterOptionRepository.findAllById(any())
        }
    }

    @Test
    fun `Обновляет существующий ответ с вариантом`() {
        prepareValidContext(optionParameter)

        val previousOption = ParameterOption(
            id = randomPositiveNumber(),
            parameter = optionParameter,
            value = "Предыдущий вариант",
            score = OPTION_SCORE,
            sortOrder = SECOND_SORT_ORDER
        )

        val existingResponse = Response(
            id = randomPositiveNumber(),
            sessionProbe = sessionProbe,
            parameter = optionParameter,
            option = previousOption
        )

        every {
            parameterOptionRepository.findAllById(listOf(optionId))
        } returns listOf(option)

        prepareExistingResponses(
            listOf(optionParameterId),
            existingResponse
        )

        val savedResponses = captureSavedResponses()

        submit(optionResponse())

        val saved = savedResponses.captured.single()

        assertSame(existingResponse, saved)
        assertSame(option, saved.option)
        assertNull(saved.numericValue)

        verify(exactly = 1) {
            responseRepository.saveAll(any<Iterable<Response>>())
        }
    }

    @Test
    fun `Обновляет существующий ответ и создает новый в одном запросе`() {
        prepareValidContext(numberParameter, optionParameter)

        val existingResponse = Response(
            id = randomPositiveNumber(),
            sessionProbe = sessionProbe,
            parameter = numberParameter,
            numericValue = INITIAL_NUMERIC_VALUE
        )

        every {
            parameterOptionRepository.findAllById(listOf(optionId))
        } returns listOf(option)

        prepareExistingResponses(
            listOf(numberParameterId, optionParameterId),
            existingResponse
        )

        val savedResponses = captureSavedResponses()

        submit(numericResponse(), optionResponse())

        val responses = savedResponses.captured.associateBy {
            it.parameter.id
        }

        val updated = responses.getValue(numberParameterId)
        val created = responses.getValue(optionParameterId)

        assertSame(existingResponse, updated)
        assertEquals(VALID_NUMERIC_VALUE, requireNotNull(updated.numericValue))

        assertNull(created.id)
        assertSame(option, created.option)

        verify(exactly = 1) {
            responseRepository.saveAll(any<Iterable<Response>>())
        }
    }

    @Test
    fun `Отклоняет пустой список ответов`() {
        assertThrows(InvalidResponseException::class.java) {
            submit()
        }

        verify(exactly = 0) {
            sessionRepository.findForUpdateById(any())
        }

        verifyNoResponsePersistence()
    }

    @Test
    fun `Отклоняет повторяющиеся идентификаторы параметров`() {
        assertThrows(InvalidResponseException::class.java) {
            submit(numericResponse(), numericResponse())
        }

        verify(exactly = 0) {
            sessionRepository.findForUpdateById(any())
        }

        verifyNoResponsePersistence()
    }

    @Test
    fun `Не сохраняет ответы если сессия не найдена`() {
        every {
            sessionRepository.findForUpdateById(sessionId)
        } returns null

        assertThrows(SessionNotFoundException::class.java) {
            submit(numericResponse())
        }

        verify(exactly = 1) {
            sessionRepository.findForUpdateById(sessionId)
        }

        verifyNoResponsePersistence()
    }

    @Test
    fun `Не сохраняет ответы завершенной сессии`() {
        every {
            sessionRepository.findForUpdateById(sessionId)
        } returns session

        every {
            session.status
        } returns SessionStatus.COMPLETED

        assertThrows(SessionNotInProgressException::class.java) {
            submit(numericResponse())
        }

        verify(exactly = 0) {
            sessionProbeRepository.findBySessionIdAndProbeId(any(), any())
        }

        verifyNoResponsePersistence()
    }

    @Test
    fun `Не сохраняет ответы если проба не входит в сессию`() {
        prepareSession()

        every {
            sessionProbeRepository.findBySessionIdAndProbeId(
                sessionId,
                probeId
            )
        } returns null

        assertThrows(ProbeNotInSessionException::class.java) {
            submit(numericResponse())
        }

        verify(exactly = 0) {
            probeParameterRepository.findAllByProbeIdOrderBySortOrder(any())
        }

        verifyNoResponsePersistence()
    }

    @Test
    fun `Не сохраняет ответы завершенной пробы`() {
        prepareSessionProbe(SessionProbeStatus.COMPLETED)

        assertThrows(ProbeAlreadyCompletedException::class.java) {
            submit(numericResponse())
        }

        verify(exactly = 0) {
            probeParameterRepository.findAllByProbeIdOrderBySortOrder(any())
        }

        verifyNoResponsePersistence()
    }

    @Test
    fun `Не сохраняет ответ на параметр другой пробы`() {
        prepareValidContext(optionParameter)

        assertThrows(InvalidResponseException::class.java) {
            submit(numericResponse())
        }

        verifyNoResponsePersistence()
    }

    @ParameterizedTest
    @CsvSource(
        "false, false",
        "false, true",
        "true, true"
    )
    fun `Отклоняет некорректную комбинацию значений для NUMBER`(
        hasNumericValue: Boolean,
        hasOptionId: Boolean
    ) {
        prepareValidContext(numberParameter)

        if (hasOptionId) {
            every {
                parameterOptionRepository.findAllById(listOf(optionId))
            } returns listOf(option)
        }

        val response = ParameterResponseRequest(
            parameterId = numberParameterId,
            numericValue = VALID_NUMERIC_VALUE.takeIf { hasNumericValue },
            optionId = optionId.takeIf { hasOptionId }
        )

        assertThrows(InvalidResponseException::class.java) {
            submit(response)
        }

        verifyNoResponsePersistence()
    }

    @ParameterizedTest
    @ValueSource(
        doubles = [
            BELOW_MIN_VALUE,
            ABOVE_MAX_VALUE,
            Double.NaN,
            Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY
        ]
    )
    fun `Отклоняет недопустимое числовое значение`(value: Double) {
        prepareValidContext(numberParameter)

        assertThrows(InvalidResponseException::class.java) {
            submit(numericResponse(value))
        }

        verifyNoResponsePersistence()
    }

    @ParameterizedTest
    @ValueSource(doubles = [MIN_VALUE, MAX_VALUE])
    fun `Принимает граничное числовое значение`(value: Double) {
        prepareValidContext(numberParameter)
        prepareExistingResponses(listOf(numberParameterId))

        val savedResponses = captureSavedResponses()

        submit(numericResponse(value))

        assertEquals(
            value,
            requireNotNull(savedResponses.captured.single().numericValue)
        )

        verify(exactly = 1) {
            responseRepository.saveAll(any<Iterable<Response>>())
        }
    }

    @Test
    fun `Принимает числовое значение при отсутствии нижней границы`() {
        val parameter = createParameter(
            id = numberParameterId,
            type = ParameterValueType.NUMBER,
            maxValue = MAX_VALUE
        )

        prepareValidContext(parameter)
        prepareExistingResponses(listOf(numberParameterId))

        val savedResponses = captureSavedResponses()

        submit(numericResponse(BELOW_MIN_VALUE))

        assertEquals(
            BELOW_MIN_VALUE,
            requireNotNull(savedResponses.captured.single().numericValue)
        )
    }

    @ParameterizedTest
    @CsvSource(
        "false, false",
        "true, false",
        "true, true"
    )
    fun `Отклоняет некорректную комбинацию значений для OPTION`(
        hasNumericValue: Boolean,
        hasOptionId: Boolean
    ) {
        prepareValidContext(optionParameter)

        if (hasOptionId) {
            every {
                parameterOptionRepository.findAllById(listOf(optionId))
            } returns listOf(option)
        }

        val response = ParameterResponseRequest(
            parameterId = optionParameterId,
            numericValue = VALID_NUMERIC_VALUE.takeIf { hasNumericValue },
            optionId = optionId.takeIf { hasOptionId }
        )

        assertThrows(InvalidResponseException::class.java) {
            submit(response)
        }

        verifyNoResponsePersistence()
    }

    @Test
    fun `Отклоняет ответ с несуществующим вариантом`() {
        prepareValidContext(optionParameter)

        every {
            parameterOptionRepository.findAllById(listOf(optionId))
        } returns emptyList()

        assertThrows(InvalidResponseException::class.java) {
            submit(optionResponse())
        }

        verifyNoResponsePersistence()
    }

    @Test
    fun `Отклоняет вариант принадлежащий другому параметру`() {
        prepareValidContext(optionParameter)

        val otherOptionParameter = createParameter(
            id = randomPositiveNumber(),
            type = ParameterValueType.OPTION
        )

        val otherOption = ParameterOption(
            id = optionId,
            parameter = otherOptionParameter,
            value = "Чужой вариант",
            score = OPTION_SCORE,
            sortOrder = FIRST_SORT_ORDER
        )

        every {
            parameterOptionRepository.findAllById(listOf(optionId))
        } returns listOf(otherOption)

        assertThrows(InvalidResponseException::class.java) {
            submit(optionResponse())
        }

        verifyNoResponsePersistence()
    }

    @Test
    fun `Не сохраняет корректный ответ если другой ответ невалиден`() {
        prepareValidContext(numberParameter, optionParameter)

        every {
            parameterOptionRepository.findAllById(listOf(optionId))
        } returns emptyList()

        assertThrows(InvalidResponseException::class.java) {
            submit(numericResponse(), optionResponse())
        }

        verifyNoResponsePersistence()
    }

    private fun submit(vararg responses: ParameterResponseRequest) {
        responseService.submitResponses(
            sessionId = sessionId,
            probeId = probeId,
            request = SubmitResponsesRequest(responses.toList())
        )
    }

    private fun numericResponse(
        value: Double = VALID_NUMERIC_VALUE
    ) = ParameterResponseRequest(
        parameterId = numberParameterId,
        numericValue = value
    )

    private fun optionResponse() = ParameterResponseRequest(
        parameterId = optionParameterId,
        optionId = optionId
    )

    private fun prepareSession() {
        every {
            sessionRepository.findForUpdateById(sessionId)
        } returns session

        every {
            session.status
        } returns SessionStatus.IN_PROGRESS
    }

    private fun prepareSessionProbe(
        status: SessionProbeStatus = SessionProbeStatus.NOT_STARTED
    ) {
        prepareSession()

        every {
            sessionProbeRepository.findBySessionIdAndProbeId(
                sessionId,
                probeId
            )
        } returns sessionProbe

        every { sessionProbe.id } returns sessionProbeId
        every { sessionProbe.status } returns status
    }

    private fun prepareValidContext(vararg parameters: Parameter) {
        prepareSessionProbe()

        val probeParameters = parameters.map { parameter ->
            val probeParameter = mockk<ProbeParameter>()

            every {
                probeParameter.parameter
            } returns parameter

            probeParameter
        }

        every {
            probeParameterRepository.findAllByProbeIdOrderBySortOrder(probeId)
        } returns probeParameters
    }

    private fun prepareExistingResponses(
        parameterIds: List<Long>,
        vararg responses: Response
    ) {
        every {
            responseRepository.findAllBySessionProbeIdAndParameterIdIn(
                sessionProbeId,
                parameterIds
            )
        } returns responses.toList()
    }

    private fun captureSavedResponses(): CapturingSlot<Iterable<Response>> {
        val savedResponses = slot<Iterable<Response>>()

        every {
            responseRepository.saveAll(capture(savedResponses))
        } answers {
            savedResponses.captured.toList()
        }

        return savedResponses
    }

    private fun verifyNoResponsePersistence() {
        verify(exactly = 0) {
            responseRepository.findAllBySessionProbeIdAndParameterIdIn(
                any(),
                any()
            )
            responseRepository.saveAll(any<Iterable<Response>>())
        }
    }

    private fun createParameter(
        id: Long,
        type: ParameterValueType,
        minValue: Double? = null,
        maxValue: Double? = null
    ) = Parameter(
        id = id,
        name = "Тестовый параметр",
        valueType = type,
        direction = ParameterDirection.DIRECT,
        minValue = minValue,
        maxValue = maxValue
    )

    private fun randomPositiveNumber() =
        Random.nextLong(1, Long.MAX_VALUE)

    companion object {
        private const val MIN_VALUE = 0.0
        private const val MAX_VALUE = 10.0
        private const val BELOW_MIN_VALUE = -1.0
        private const val ABOVE_MAX_VALUE = 11.0
        private const val INITIAL_NUMERIC_VALUE = 2.0
        private const val VALID_NUMERIC_VALUE = 5.0
        private const val OPTION_SCORE = 0.0
        private const val FIRST_SORT_ORDER = 1
        private const val SECOND_SORT_ORDER = 2
    }
}
