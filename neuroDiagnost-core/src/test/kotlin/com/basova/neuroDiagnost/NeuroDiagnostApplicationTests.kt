package com.basova.neuroDiagnost

import com.basova.neuroDiagnost.config.TestcontainersConfig
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import

@SpringBootTest
@Import(TestcontainersConfig::class)
class NeuroDiagnostApplicationTests {

    @Test
    @Suppress("EmptyFunctionBlock")
    fun contextLoads() {}
}
