package com.basova.neuroDiagnost

import com.basova.neuroDiagnost.config.TestcontainersConfig
import com.basova.neuroDiagnost.examination.parameter.repository.ParameterOptionRepository
import com.basova.neuroDiagnost.examination.parameter.repository.ProbeParameterRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.transaction.annotation.Transactional

@SpringBootTest
@Import(TestcontainersConfig::class)
@Transactional
class ParameterRepositoryIntegrationTest
    @Autowired
    constructor(
        private val probeParameterRepository: ProbeParameterRepository,
        private val parameterOptionRepository: ParameterOptionRepository
    ) {
        @Test
        fun `Возвращает параметры указанной пробы в заданном порядке`() {
            val parameters =
                probeParameterRepository
                    .findAllByProbeIdOrderBySortOrder(PROBE_ID)

            assertEquals(
                expectedParameterIds,
                parameters.map { it.parameter.id }
            )

            assertEquals(
                expectedSortOrders,
                parameters.map { it.sortOrder }
            )
        }

        @Test
        fun `Возвращает только связанные опции в заданном порядке`() {
            val options =
                parameterOptionRepository
                    .findAllByParameterIdInOrderByParameterIdAscSortOrderAsc(
                        listOf(NUMBER_PARAMETER_ID, OPTION_PARAMETER_ID)
                    )

            assertEquals(
                expectedOptionIds,
                options.map { it.id }
            )

            assertEquals(
                expectedSortOrders,
                options.map { it.sortOrder }
            )
        }

        private companion object {
            const val PROBE_ID = 203L
            const val NUMBER_PARAMETER_ID = 303L
            const val OPTION_PARAMETER_ID = 312L

            val expectedParameterIds = listOf(303L, 305L, 312L)
            val expectedOptionIds = listOf(405L, 406L, 407L)
            val expectedSortOrders = listOf(1, 2, 3)
        }
    }
