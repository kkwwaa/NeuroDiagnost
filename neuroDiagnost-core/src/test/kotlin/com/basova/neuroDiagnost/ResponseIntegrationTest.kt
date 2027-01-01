package com.basova.neuroDiagnost

import com.basova.neuroDiagnost.common.VALIDATION_ERROR
import com.basova.neuroDiagnost.config.TestcontainersConfig
import com.basova.neuroDiagnost.dto.examination.ParameterResponseRequest
import com.basova.neuroDiagnost.dto.examination.SubmitResponsesRequest
import com.basova.neuroDiagnost.service.ResponseService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.random.Random

@SpringBootTest
@Import(TestcontainersConfig::class)
@AutoConfigureMockMvc(addFilters = false)
class ResponseIntegrationTest
    @Autowired
    constructor(
        private val mockMvc: MockMvc,
        private val jdbcTemplate: JdbcTemplate,
        private val responseService: ResponseService,
        private val transactionManager: PlatformTransactionManager
    ) {
        private val sessionId = randomId()
        private val probeId = randomId()
        private val sessionProbeId = randomId()
        private val numberParameterId = randomId()
        private val optionParameterId = randomId()
        private val optionId = randomId()

        @BeforeEach
        fun prepareData() {
            val userId = randomId()
            val patientId = randomId()
            val protocolId = randomId()

            jdbcTemplate.update(
                """
                INSERT INTO users (id, full_name, email, password_hash, role)
                VALUES (?, 'Specialist', ?, 'test', 'SPECIALIST')
                """.trimIndent(),
                userId,
                "test-$userId@example.test"
            )

            jdbcTemplate.update(
                """
                INSERT INTO patients (id, specialist_id, full_name, birth_date)
                VALUES (?, ?, 'Patient', DATE '2000-01-01')
                """.trimIndent(),
                patientId,
                userId
            )

            jdbcTemplate.update(
                "INSERT INTO protocols (id, name) VALUES (?, 'Test protocol')",
                protocolId
            )

            jdbcTemplate.update(
                "INSERT INTO probes (id, name) VALUES (?, 'Test probe')",
                probeId
            )

            jdbcTemplate.update(
                """
                INSERT INTO protocol_probes (id, protocol_id, probe_id, sort_order)
                VALUES (?, ?, ?, 1)
                """.trimIndent(),
                randomId(),
                protocolId,
                probeId
            )

            jdbcTemplate.update(
                """
                INSERT INTO sessions (id, patient_id, protocol_id, status, examination_date)
                VALUES (?, ?, ?, 'IN_PROGRESS', CURRENT_DATE)
                """.trimIndent(),
                sessionId,
                patientId,
                protocolId
            )

            jdbcTemplate.update(
                """
                INSERT INTO session_probes (id, session_id, probe_id, sort_order, status)
                VALUES (?, ?, ?, 1, 'NOT_STARTED')
                """.trimIndent(),
                sessionProbeId,
                sessionId,
                probeId
            )

            prepareParameters()
        }

        @Test
        fun `Создает и частично обновляет ответы без дубликатов`() {
            postResponses(mixedBody())
                .andExpect(status().isNoContent)

            assertEquals(TWO_RESPONSES, countResponses())
            assertEquals(INITIAL_VALUE, readNumericValue())

            val originalId = findResponseId(numberParameterId)

            postResponses(numericBody(UPDATED_VALUE))
                .andExpect(status().isNoContent)

            assertEquals(TWO_RESPONSES, countResponses())
            assertEquals(UPDATED_VALUE, readNumericValue())
            assertEquals(originalId, findResponseId(numberParameterId))

            val actualOptionId =
                jdbcTemplate.queryForObject(
                    """
                    SELECT option_id FROM responses
                    WHERE session_probe_id = ? AND parameter_id = ?
                    """.trimIndent(),
                    Long::class.javaObjectType,
                    sessionProbeId,
                    optionParameterId
                )

            assertEquals(optionId, requireNotNull(actualOptionId))
        }

        @Test
        fun `Не сохраняет часть запроса при невалидном ответе`() {
            postResponses(mixedBody(randomId()))
                .andExpect(status().isBadRequest)

            assertEquals(0, countResponses())
        }

        @ParameterizedTest
        @ValueSource(
            strings = [
                """{"responses":[]}""",
                """{"responses":[null]}""",
                """{"responses":[{"parameterId":0,"numericValue":5}]}""",
                """{"responses":[{"parameterId":1,"optionId":-1}]}"""
            ]
        )
        fun `Отклоняет невалидное тело запроса`(body: String) {
            postResponses(body)
                .andExpect(status().isBadRequest)
                .andExpect(jsonPath("$.title").value(VALIDATION_ERROR))

            assertEquals(0, countResponses())
        }

        @Test
        fun `Возвращает ошибку для завершенной сессии`() {
            jdbcTemplate.update(
                "UPDATE sessions SET status = 'COMPLETED' WHERE id = ?",
                sessionId
            )

            postResponses(numericBody())
                .andExpect(status().isConflict)

            assertEquals(0, countResponses())
        }

        @Test
        fun `Возвращает ошибку для пробы вне сессии`() {
            mockMvc
                .perform(
                    post(ENDPOINT, sessionId, randomId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(numericBody())
                ).andExpect(status().isNotFound)

            assertEquals(0, countResponses())
        }

        @Test
        fun `База данных запрещает создание дубликата ответа`() {
            submitNumericResponse(INITIAL_VALUE)

            assertThrows(DataIntegrityViolationException::class.java) {
                jdbcTemplate.update(
                    """
                    INSERT INTO responses (session_probe_id, parameter_id, numeric_value)
                    VALUES (?, ?, ?)
                    """.trimIndent(),
                    sessionProbeId,
                    numberParameterId,
                    UPDATED_VALUE
                )
            }

            assertEquals(1, countResponses())
        }

        @Test
        fun `База данных запрещает заполнение обоих полей ответа`() {
            assertThrows(DataIntegrityViolationException::class.java) {
                jdbcTemplate.update(
                    """
                    INSERT INTO responses
                        (session_probe_id, parameter_id, numeric_value, option_id)
                    VALUES (?, ?, ?, ?)
                    """.trimIndent(),
                    sessionProbeId,
                    optionParameterId,
                    INITIAL_VALUE,
                    optionId
                )
            }

            assertEquals(0, countResponses())
        }

        @Test
        fun `Откатывает транзакцию при ошибке сохранения второго ответа`() {
            val constraintName = "test_reject_$optionParameterId"

            jdbcTemplate.execute(
                """
                ALTER TABLE responses ADD CONSTRAINT $constraintName
                CHECK (parameter_id <> $optionParameterId)
                """.trimIndent()
            )

            try {
                responseServiceTransactionFailure()

                assertEquals(0, countResponses())
            } finally {
                jdbcTemplate.execute(
                    "ALTER TABLE responses DROP CONSTRAINT $constraintName"
                )
            }
        }

        private fun responseServiceTransactionFailure() {
            assertThrows(DataIntegrityViolationException::class.java) {
                responseService.submitResponses(
                    sessionId,
                    probeId,
                    SubmitResponsesRequest(
                        listOf(
                            ParameterResponseRequest(
                                parameterId = numberParameterId,
                                numericValue = INITIAL_VALUE
                            ),
                            ParameterResponseRequest(
                                parameterId = optionParameterId,
                                optionId = optionId
                            )
                        )
                    )
                )
            }
        }

        @Test
        fun `Конкурентное сохранение ожидает блокировку и обновляет ответ`() {
            val executor = Executors.newFixedThreadPool(2)

            val firstSaved = CountDownLatch(1)
            val secondStarted = CountDownLatch(1)
            val releaseFirst = CountDownLatch(1)

            try {
                val first =
                    executor.submit {
                        TransactionTemplate(transactionManager).executeWithoutResult {
                            submitNumericResponse(INITIAL_VALUE)

                            firstSaved.countDown()

                            check(
                                releaseFirst.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                            )
                        }
                    }

                assertTrue(
                    firstSaved.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                )

                val second =
                    executor.submit {
                        secondStarted.countDown()
                        submitNumericResponse(UPDATED_VALUE)
                    }

                assertTrue(
                    secondStarted.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                )

                assertThrows(TimeoutException::class.java) {
                    second.get(LOCK_WAIT_MILLIS, TimeUnit.MILLISECONDS)
                }

                releaseFirst.countDown()

                first.get(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                second.get(TIMEOUT_SECONDS, TimeUnit.SECONDS)

                assertEquals(1, countResponses())
                assertEquals(UPDATED_VALUE, readNumericValue())
            } finally {
                releaseFirst.countDown()
                executor.shutdownNow()
            }
        }

        private fun prepareParameters() {
            jdbcTemplate.update(
                """
                INSERT INTO parameters
                    (id, name, value_type, direction, min_value, max_value)
                VALUES (?, 'Number parameter', 'NUMBER', 'DIRECT', 0, 10)
                """.trimIndent(),
                numberParameterId
            )

            jdbcTemplate.update(
                """
                INSERT INTO parameters (id, name, value_type, direction)
                VALUES (?, 'Option parameter', 'OPTION', 'DIRECT')
                """.trimIndent(),
                optionParameterId
            )

            jdbcTemplate.update(
                """
                INSERT INTO probe_parameters (id, probe_id, parameter_id, sort_order)
                VALUES (?, ?, ?, 1), (?, ?, ?, 2)
                """.trimIndent(),
                randomId(),
                probeId,
                numberParameterId,
                randomId(),
                probeId,
                optionParameterId
            )

            jdbcTemplate.update(
                """
                INSERT INTO parameter_options
                    (id, parameter_id, value, score, sort_order)
                VALUES (?, ?, 'Test option', 1, 1)
                """.trimIndent(),
                optionId,
                optionParameterId
            )
        }

        private fun submitNumericResponse(value: Double) {
            responseService.submitResponses(
                sessionId,
                probeId,
                SubmitResponsesRequest(
                    listOf(
                        ParameterResponseRequest(
                            parameterId = numberParameterId,
                            numericValue = value
                        )
                    )
                )
            )
        }

        private fun postResponses(body: String) =
            mockMvc.perform(
                post(ENDPOINT, sessionId, probeId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body)
            )

        private fun numericBody(value: Double = INITIAL_VALUE) =
            """
            {
                "responses": [
                    {"parameterId": $numberParameterId, "numericValue": $value}
                ]
            }
            """.trimIndent()

        private fun mixedBody(selectedOptionId: Long = optionId) =
            """
            {
                "responses": [
                    {
                        "parameterId": $numberParameterId,
                        "numericValue": $INITIAL_VALUE
                    },
                    {
                        "parameterId": $optionParameterId,
                        "optionId": $selectedOptionId
                    }
                ]
            }
            """.trimIndent()

        private fun countResponses(): Int =
            requireNotNull(
                jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM responses WHERE session_probe_id = ?",
                    Int::class.javaObjectType,
                    sessionProbeId
                )
            )

        private fun readNumericValue(): Double =
            requireNotNull(
                jdbcTemplate.queryForObject(
                    """
                    SELECT numeric_value FROM responses
                    WHERE session_probe_id = ? AND parameter_id = ?
                    """.trimIndent(),
                    Double::class.javaObjectType,
                    sessionProbeId,
                    numberParameterId
                )
            )

        private fun findResponseId(parameterId: Long): Long =
            requireNotNull(
                jdbcTemplate.queryForObject(
                    """
                    SELECT id FROM responses
                    WHERE session_probe_id = ? AND parameter_id = ?
                    """.trimIndent(),
                    Long::class.javaObjectType,
                    sessionProbeId,
                    parameterId
                )
            )

        private fun randomId() = Random.nextLong(MIN_TEST_ID, Long.MAX_VALUE)

        companion object {
            private const val ENDPOINT =
                "/api/v1/sessions/{sessionId}/probes/{probeId}/responses"

            private const val INITIAL_VALUE = 3.0
            private const val UPDATED_VALUE = 5.0
            private const val TWO_RESPONSES = 2
            private const val MIN_TEST_ID = 1_000_000L
            private const val TIMEOUT_SECONDS = 10L
            private const val LOCK_WAIT_MILLIS = 500L
        }
    }
