package com.example.carchat.ui.floatpanel

import android.content.Context
import android.util.TypedValue
import android.widget.Button
import android.widget.LinearLayout
import com.example.carchat.R
import com.example.carchat.domain.model.VehicleState

class LightsTabView(
    context: Context,
    private val vehicleState: VehicleState,
) : LinearLayout(context) {
    private lateinit var ceilingScreenContainer: LinearLayout
    private lateinit var soundEffectContainer: LinearLayout
    private lateinit var ambientColorContainer: LinearLayout
    private lateinit var ambientModeContainer: LinearLayout

    init {
        init()
    }

    private fun init() {
        inflate(context, R.layout.sheet_tab_lights, this)
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)

        ceilingScreenContainer = findViewById(R.id.ceilingScreenContainer)
        soundEffectContainer = findViewById(R.id.soundEffectContainer)
        ambientColorContainer = findViewById(R.id.ambientColorContainer)
        ambientModeContainer = findViewById(R.id.ambientModeContainer)

        refresh()
    }

    fun refresh() {
        refresh(null)
    }

    fun refresh(displayState: VehicleControlDisplayState?) {
        val ceilingScreenOn = displayState?.isCeilingScreenOn() ?: vehicleState.isCeilingScreenOn()
        val sfx = displayState?.getSoundEffect() ?: vehicleState.getSoundEffect()
        val curColor = displayState?.getAmbientColor() ?: vehicleState.getAmbientColor()
        val curMode = displayState?.getAmbientMode() ?: vehicleState.getAmbientMode()

        buildTwoButtons(
            ceilingScreenContainer,
            "关",
            "开",
            !ceilingScreenOn,
            ceilingScreenOn,
            {
                vehicleState.setCeilingScreenOn(false)
                refresh()
            },
            {
                vehicleState.setCeilingScreenOn(true)
                refresh()
            },
        )

        buildThreeButtons(
            soundEffectContainer,
            arrayOf("关闭", "白噪音", "海浪"),
            arrayOf("off", "white_noise", "ocean"),
            booleanArrayOf(sfx == "off", sfx == "white_noise", sfx == "ocean"),
        ) { value ->
            vehicleState.setSoundEffect(value)
            refresh()
        }

        val colors = arrayOf("off", "red", "blue")
        val colorLabels = arrayOf("关闭", "红", "蓝")
        buildThreeButtons(
            ambientColorContainer,
            colorLabels,
            colors,
            booleanArrayOf(curColor == "off", curColor == "red", curColor == "blue"),
        ) { value ->
            vehicleState.setAmbientColor(value)
            refresh()
        }

        val modes = arrayOf("static", "breathing", "gradient")
        val modeLabels = arrayOf("静态", "呼吸", "渐变")
        buildThreeButtons(
            ambientModeContainer,
            modeLabels,
            modes,
            booleanArrayOf(curMode == "static", curMode == "breathing", curMode == "gradient"),
        ) { value ->
            vehicleState.setAmbientMode(value)
            refresh()
        }
    }

    fun highlightChangedFields(fields: List<String>?) {
        if (fields.isNullOrEmpty()) return
        if (fields.contains("ceilingScreenOn")) {
            VehicleControlHighlightAnimator.play(ceilingScreenContainer)
        }
        if (fields.contains("soundEffect")) {
            VehicleControlHighlightAnimator.play(soundEffectContainer)
        }
        if (fields.contains("ambientColor")) {
            VehicleControlHighlightAnimator.play(ambientColorContainer)
        }
        if (fields.contains("ambientMode")) {
            VehicleControlHighlightAnimator.play(ambientModeContainer)
        }
    }

    private fun buildTwoButtons(
        container: LinearLayout,
        label0: String,
        label1: String,
        active0: Boolean,
        active1: Boolean,
        cb0: Runnable,
        cb1: Runnable,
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
        for (i in labels.indices) {
            val value = values[i]
            val btn = createSegmentButton(labels[i], active[i]) { callback(value) }
            container.addView(btn)
        }
    }

    private fun createSegmentButton(text: String, isActive: Boolean, onClick: Runnable): Button {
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
        btn.setOnClickListener { onClick.run() }
        return btn
    }

    private fun dpToPx(dp: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            context.resources.displayMetrics,
        )
    }
}
