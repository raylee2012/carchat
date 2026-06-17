package com.example.carchat.domain.usecase.executors

import com.example.carchat.domain.model.ToolResult
import com.example.carchat.domain.model.VehicleState
import com.example.carchat.domain.usecase.ToolExecutor
import javax.inject.Inject

class QueryRangeStatusExecutor @Inject constructor(
    private val state: VehicleState,
) : ToolExecutor {
    override fun execute(argumentsJson: String): ToolResult = ToolResult(
        null,
        "query_range_status",
        ToolResult.Status.SUCCESS,
        "剩余续航${state.getRange()}km",
    )
}
