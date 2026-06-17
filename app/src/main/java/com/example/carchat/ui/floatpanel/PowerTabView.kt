package com.example.carchat.ui.floatpanel

import android.content.Context
import android.util.TypedValue
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.example.carchat.R
import com.example.carchat.domain.model.VehicleState
import com.example.carchat.ui.common.VehicleGaugeView
import kotlin.math.roundToInt

class PowerTabView(
    context: Context,
    private val vehicleState: VehicleState,
) : LinearLayout(context) {
    private lateinit var gauge: VehicleGaugeView
    private lateinit var tvRange: TextView
    private lateinit var tvTire: TextView
    private lateinit var ecoModeContainer: LinearLayout

    init {
        init()
    }

    private fun init() {
        inflate(context, R.layout.sheet_tab_power, this)
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)

        gauge = findViewById(R.id.gaugeBatteryLarge)
        tvRange = findViewById(R.id.tvRangeLarge)
        tvTire = findViewById(R.id.tvTireLarge)

        ecoModeContainer = findViewById(R.id.ecoModeContainer)
        buildEcoButtons()

        gauge.setColors(
            context.getColor(R.color.error),
            context.getColor(R.color.warning),
            context.getColor(R.color.success),
        )

        gauge.setOnProgressChangeListener(object : VehicleGaugeView.OnProgressChangeListener {
            override fun onProgressChanged(progress: Int) {
                vehicleState.setBattery(progress)
                val range = (progress * RANGE_RATIO).roundToInt()
                vehicleState.setRange(range)
            }

            override fun onProgressConfirmed(progress: Int) {
            }
        })

        refresh()
    }

    private fun buildEcoButtons() {
        buildEcoButtons(vehicleState.isEcoMode())
    }

    private fun buildEcoButtons(eco: Boolean) {
        ecoModeContainer.removeAllViews()
        val btnEco = createSegmentButton("ECO", eco)
        val btnNormal = createSegmentButton("标准", !eco)
        btnEco.setOnClickListener {
            vehicleState.setEcoMode(true)
            buildEcoButtons()
        }
        btnNormal.setOnClickListener {
            vehicleState.setEcoMode(false)
            buildEcoButtons()
        }
        ecoModeContainer.addView(btnEco)
        ecoModeContainer.addView(btnNormal)
    }

    private fun createSegmentButton(text: String, isActive: Boolean): Button {
        val btn = Button(context, null, 0, android.R.style.Widget_Material_Button_Borderless)
        btn.text = text
        btn.textSize = 10f
        btn.isAllCaps = false
        btn.isSingleLine = true
        btn.stateListAnimator = null
        btn.setPadding(0, 0, 0, 0)
        btn.minWidth = dpToPx(36f).toInt()
        btn.minHeight = dpToPx(24f).toInt()
        val params = LayoutParams(LayoutParams.WRAP_CONTENT, dpToPx(24f).toInt())
        params.leftMargin = dpToPx(3f).toInt()
        btn.layoutParams = params
        if (isActive) {
            btn.setBackgroundResource(R.drawable.bg_toggle_active)
            btn.setTextColor(context.getColor(android.R.color.white))
        } else {
            btn.setBackgroundResource(R.drawable.bg_toggle_inactive)
            btn.setTextColor(context.getColor(R.color.text_primary))
        }
        return btn
    }

    private fun dpToPx(dp: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            context.resources.displayMetrics,
        )
    }

    fun refresh() {
        refresh(null)
    }

    fun refresh(displayState: VehicleControlDisplayState?) {
        val battery = displayState?.getBattery() ?: vehicleState.getBattery()
        val range = displayState?.getRange() ?: vehicleState.getRange()
        val tirePressure = displayState?.getTirePressure() ?: vehicleState.getTirePressure()
        val eco = displayState?.isEcoMode() ?: vehicleState.isEcoMode()

        gauge.animateProgress(battery)
        tvRange.text = context.getString(R.string.vehicle_range_format, range)
        tvTire.text = context.getString(R.string.vehicle_tire_format, tirePressure)
        buildEcoButtons(eco)
    }

    fun highlightChangedFields(fields: List<String>?) {
        if (fields.isNullOrEmpty()) return
        if (fields.contains("battery")) {
            VehicleControlHighlightAnimator.play(gauge)
        }
        if (fields.contains("range")) {
            VehicleControlHighlightAnimator.play(tvRange)
        }
        if (fields.contains("tirePressure")) {
            VehicleControlHighlightAnimator.play(tvTire)
        }
        if (fields.contains("ecoMode")) {
            VehicleControlHighlightAnimator.play(ecoModeContainer)
        }
    }

    companion object {
        private const val RANGE_RATIO = 320f / 78f
    }
}
