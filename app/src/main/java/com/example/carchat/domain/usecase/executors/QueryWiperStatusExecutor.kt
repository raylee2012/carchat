package com.example.carchat.domain.usecase.executors

import com.example.carchat.domain.model.ToolResult
import com.example.carchat.domain.model.VehicleState
import com.example.carchat.domain.usecase.ToolExecutor
import javax.inject.Inject

class QueryWiperStatusExecutor @Inject constructor(
    private val state: VehicleState,
) : ToolExecutor {
    override fun execute(argumentsJson: String): ToolResult = ToolResult(
        null,
        "query_wiper_status",
        ToolResult.Status.SUCCESS,
        state.getWiperStatus(),
    )
}
