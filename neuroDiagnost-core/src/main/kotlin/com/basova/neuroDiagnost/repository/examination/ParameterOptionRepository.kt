package com.basova.neuroDiagnost.repository.examination

import com.basova.neuroDiagnost.entity.examination.ParameterOption
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface ParameterOptionRepository : JpaRepository<ParameterOption, Long> {
    fun findAllByParameterIdInOrderByParameterIdAscSortOrderAsc(parameterIds: Collection<Long>): List<ParameterOption>
}
