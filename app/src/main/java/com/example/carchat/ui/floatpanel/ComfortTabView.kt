package com.example.carchat.ui.floatpanel

import android.content.Context
import android.util.TypedValue
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.example.carchat.R
import com.example.carchat.domain.model.VehicleState

class ComfortTabView(
    context: Context,
    private val vehicleState: VehicleState,
) : LinearLayout(context) {
    private lateinit var tvTemp: TextView
    private lateinit var acSwitchContainer: LinearLayout
    private lateinit var acModeContainer: LinearLayout
    private lateinit var acFanContainer: LinearLayout
    private lateinit var driverHeatContainer: LinearLayout
    private lateinit var passengerHeatContainer: LinearLayout

    init {
        init()
    }

    private fun init() {
        inflate(context, R.layout.sheet_tab_comfort, this)
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)

        tvTemp = findViewById(R.id.tvTemp)
        val btnTempDown = findViewById<Button>(R.id.btnTempDown)
        val btnTempUp = findViewById<Button>(R.id.btnTempUp)

        acSwitchContainer = findViewById(R.id.acSwitchContainer)
        acModeContainer = findViewById(R.id.acModeContainer)
        acFanContainer = findViewById(R.id.acFanContainer)
        driverHeatContainer = findViewById(R.id.driverHeatContainer)
        passengerHeatContainer = findViewById(R.id.passengerHeatContainer)

        btnTempDown.setOnClickListener {
            val temperature = vehicleState.getAcTemperature()
            if (temperature > 16) vehicleState.setAcTemperature(temperature - 1)
            refresh()
        }
        btnTempUp.setOnClickListener {
            val temperature = vehicleState.getAcTemperature()
            if (temperature < 30) vehicleState.setAcTemperature(temperature + 1)
            refresh()
        }

        refresh()
    }

    fun refresh() {
        refresh(null)
    }

    fun refresh(displayState: VehicleControlDisplayState?) {
        val acTemperature = displayState?.getAcTemperature() ?: vehicleState.getAcTemperature()
        val acOn = displayState?.isAcOn() ?: vehicleState.isAcOn()
        val mode = displayState?.getAcMode() ?: vehicleState.getAcMode()
        val fan = displayState?.getAcFanSpeed() ?: vehicleState.getAcFanSpeed()
        val driverHeat = displayState?.getDriverSeatHeating() ?: getDriverHeat()
        val passengerHeat = displayState?.getPassengerSeatHeating() ?: getPassengerHeat()

        tvTemp.text = "$acTemperature°C"

        buildTwoButtons(
            acSwitchContainer,
            "关",
            "开",
            !acOn,
            acOn,
            {
                vehicleState.setAcOn(false)
                refresh()
            },
            {
                vehicleState.setAcOn(true)
                refresh()
            },
        )

        buildThreeButtons(
            acModeContainer,
            arrayOf("自动", "制冷", "制热"),
            arrayOf("auto", "cooling", "heating"),
            booleanArrayOf(mode == "auto", mode == "cooling", mode == "heating"),
        ) { value ->
            vehicleState.setAcMode(value)
            refresh()
        }

        buildThreeButtons(
            acFanContainer,
            arrayOf("低", "中", "高"),
            arrayOf("1", "4", "7"),
            booleanArrayOf(fan <= 2, fan in 3..5, fan >= 6),
        ) { value ->
            vehicleState.setAcFanSpeed(value.toInt())
            refresh()
        }

        buildThreeButtons(
            driverHeatContainer,
            arrayOf("关", "低", "高"),
            arrayOf("0", "1", "3"),
            booleanArrayOf(driverHeat == 0, driverHeat == 1, driverHeat >= 2),
        ) { value ->
            vehicleState.setSeatHeating("driver", value.toInt())
            refresh()
        }

        buildThreeButtons(
            passengerHeatContainer,
            arrayOf("关", "低", "高"),
            arrayOf("0", "1", "3"),
            booleanArrayOf(passengerHeat == 0, passengerHeat == 1, passengerHeat >= 2),
        ) { value ->
            vehicleState.setSeatHeating("passenger", value.toInt())
            refresh()
        }
    }

    fun highlightChangedFields(fields: List<String>?) {
        if (fields.isNullOrEmpty()) return
        if (fields.contains("acOn")) {
            VehicleControlHighlightAnimator.play(acSwitchContainer)
        }
        if (fields.contains("acTemperature")) {
            VehicleControlHighlightAnimator.play(tvTemp)
        }
        if (fields.contains("acMode")) {
            VehicleControlHighlightAnimator.play(acModeContainer)
        }
        if (fields.contains("acFanSpeed") || fields.contains("acAirflow")) {
            VehicleControlHighlightAnimator.play(acFanContainer)
        }
        if (fields.contains("seatHeating_driver")) {
            VehicleControlHighlightAnimator.play(driverHeatContainer)
        }
        if (fields.contains("seatHeating_passenger")) {
            VehicleControlHighlightAnimator.play(passengerHeatContainer)
        }
    }

    private fun buildTwoButtons(
        container: LinearLayout,
        label0: String,
        label1: String,
        active0: Boolean,
        active1: Boolean,
        cb0: () -> Unit,
        cb1: () -> Unit,
    ) {
        container.removeAllViews()
        container.addView(createSegmentButton(label0, active0, cb0))
        container.addView(createSegmentButton(label1, active1, cb1))
    }

    private fun buildThreeButtons(
        container: LinearLayout,
        labels: Array<String>,
        values: Array<String>,
        active: BooleanArray,
        callback: (String) -> Unit,
    ) {
        container.removeAllViews()
        for (i in 0..2) {
            val value = values[i]
            val btn = createSegmentButton(labels[i], active[i]) { callback(value) }
            container.addView(btn)
        }
    }

    private fun createSegmentButton(text: String, isActive: Boolean, onClick: () -> Unit): Button {
        val btn = Button(context, null, 0, android.R.style.Widget_Material_Button_Borderless)
        btn.text = text
        btn.textSize = 10f
        btn.isAllCaps = false
        btn.isSingleLine = true
        btn.setPadding(0, 0, 0, 0)
        btn.minWidth = dpToPx(44f).toInt()
        btn.minHeight = dpToPx(28f).toInt()
        val params = LayoutParams(LayoutParams.WRAP_CONTENT, dpToPx(28f).toInt())
        params.leftMargin = dpToPx(3f).toInt()
        btn.layoutParams = params

        if (isActive) {
            btn.setBackgroundResource(R.drawable.bg_toggle_active)
            btn.setTextColor(context.getColor(android.R.color.white))
        } else {
            btn.setBackgroundResource(R.drawable.bg_toggle_inactive)
            btn.setTextColor(context.getColor(R.color.text_secondary))
        }
        btn.setOnClickListener { onClick() }
        return btn
    }

    private fun dpToPx(dp: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            context.resources.displayMetrics,
        )
    }

    private fun getDriverHeat(): Int {
        return getSeatHeat("主驾座椅")
    }

    private fun getPassengerHeat(): Int {
        return getSeatHeat("副驾座椅")
    }

    private fun getSeatHeat(marker: String): Int {
        val status = vehicleState.getSeatStatus()
        val idx = status.indexOf(marker)
        if (idx < 0) return 0
        val heatIdx = status.indexOf("加热:", idx)
        if (heatIdx < 0) return 0
        val sub = status.substring(heatIdx + 3).trim()
        if (sub.startsWith("关闭") || sub.startsWith("0")) return 0
        return try {
            sub.substring(0, 1).toInt()
        } catch (e: NumberFormatException) {
            0
        }
    }
}
