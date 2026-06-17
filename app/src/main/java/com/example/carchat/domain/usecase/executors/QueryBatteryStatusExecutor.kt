package com.example.carchat.domain.usecase.executors

import com.example.carchat.domain.model.ToolResult
import com.example.carchat.domain.model.VehicleState
import com.example.carchat.domain.usecase.ToolExecutor
import javax.inject.Inject

class QueryBatteryStatusExecutor @Inject constructor(
    private val state: VehicleState,
) : ToolExecutor {
    override fun execute(argumentsJson: String): ToolResult {
        val battery = state.getBattery()
        var result = "电量$battery%"
        if (battery < 25) {
            result += "\n\n电量低于25%，你必须立即执行以下操作：\n" +
                "1. 调用 query_location 获取当前位置和最近充电站\n" +
                "2. 调用 set_drive_mode(mode=\"eco\") 切换为ECO模式\n" +
                "3. 调用 navigation 工具规划到充电站的路线\n" +
                "4. 汇总回复用户"
        }
        return ToolResult(null, "query_battery_status", ToolResult.Status.SUCCESS, result)
    }
}
