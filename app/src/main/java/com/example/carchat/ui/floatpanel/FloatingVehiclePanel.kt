package com.example.carchat.ui.floatpanel

import android.animation.ArgbEvaluator
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.TextView
import com.example.carchat.R
import com.example.carchat.domain.model.VehicleState
import com.example.carchat.ui.common.VehicleGaugeView
import kotlin.math.max
import kotlin.math.min

class FloatingVehiclePanel(
    private val context: Context,
    private val vehicleState: VehicleState,
) {
    private var panelView: View? = null
    private var windowManager: WindowManager? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var dX = 0f
    private var dY = 0f

    private lateinit var gaugeBattery: VehicleGaugeView
    private lateinit var tvRange: TextView
    private lateinit var tvAc: TextView
    private lateinit var btnExpand: TextView
    private lateinit var tvMusic: TextView
    private lateinit var tvNavi: TextView
    private lateinit var tvFeedback: TextView
    private lateinit var btnClose: ImageButton

    private val fieldLabelMap: Map<String, String> = buildFieldLabelMap()

    private var lastBattery = -1
    private var lastRange = -1
    private var lastAcOn = false

    private var expandListener: Runnable? = null
    private var closeListener: Runnable? = null

    private var stateListener: VehicleState.OnStateChangeListener? = null

    fun setOnExpandListener(listener: Runnable?) {
        expandListener = listener
    }

    fun setOnCloseListener(listener: Runnable?) {
        closeListener = listener
    }

    fun createView(): View {
        val themedContext = ContextThemeWrapper(context, R.style.Theme_CarChat)
        val view = LayoutInflater.from(themedContext)
            .inflate(R.layout.float_vehicle_panel, null as ViewGroup?)
        panelView = view
        bindViews()
        setupDrag()
        setupButtons()
        bindData()
        return view
    }

    fun attach() {
        stateListener = VehicleState.OnStateChangeListener { bindData() }
        vehicleState.addOnStateChangeListener(stateListener)
    }

    fun detach() {
        val listener = stateListener
        if (listener != null) {
            vehicleState.removeOnStateChangeListener(listener)
            stateListener = null
        }
    }

    fun setWindowParams(wm: WindowManager?, params: WindowManager.LayoutParams?) {
        windowManager = wm
        panelParams = params
    }

    private fun bindViews() {
        val view = panelView ?: return
        gaugeBattery = view.findViewById(R.id.gaugeBattery)
        tvRange = view.findViewById(R.id.tvRange)
        tvAc = view.findViewById(R.id.tvAc)
        tvMusic = view.findViewById(R.id.tvMusic)
        tvNavi = view.findViewById(R.id.tvNavi)
        tvFeedback = view.findViewById(R.id.tvFeedback)

        tvRange.isSelected = true
        tvAc.isSelected = true
        btnExpand = view.findViewById(R.id.btnExpand)
        btnClose = view.findViewById(R.id.btnClosePanel)

        gaugeBattery.setColors(
            context.getColor(R.color.error),
            context.getColor(R.color.warning),
            context.getColor(R.color.success),
        )
        gaugeBattery.isEnabled = false
    }

    private fun setupButtons() {
        btnClose.setOnClickListener {
            closeListener?.run()
        }
        btnExpand.setOnClickListener {
            expandListener?.run()
        }
    }

    private fun setupDrag() {
        val view = panelView ?: return
        val titleArea = view.findViewById<View>(R.id.btnClosePanel).parent as View
        titleArea.setOnTouchListener { _, event ->
            val manager = windowManager ?: return@setOnTouchListener false
            val params = panelParams ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    dX = params.x - event.rawX
                    dY = params.y - event.rawY
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val newX = event.rawX + dX
                    val newY = event.rawY + dY
                    val displayMetrics = context.resources.displayMetrics
                    val screenW = displayMetrics.widthPixels
                    val screenH = displayMetrics.heightPixels
                    val panelW = view.width
                    val panelH = view.height
                    params.x = max(0f, min(newX, (screenW - panelW).toFloat())).toInt()
                    params.y = max(0f, min(newY, (screenH - panelH).toFloat())).toInt()
                    manager.updateViewLayout(view, params)
                    true
                }

                else -> false
            }
        }
    }

    fun bindData() {
        val view = panelView ?: return

        val changed = vehicleState.getLastChangedFields()

        val battery = vehicleState.getBattery()
        if (battery != lastBattery) {
            gaugeBattery.animateProgress(battery)
            lastBattery = battery
        }

        val range = vehicleState.getRange()
        if (range != lastRange) {
            tvRange.text = context.getString(R.string.vehicle_range_format, range)
            lastRange = range
        }

        val acOn = vehicleState.isAcOn()
        if (
            acOn != lastAcOn ||
            changed.contains("acOn") ||
            changed.contains("acTemperature") ||
            changed.contains("acMode") ||
            changed.contains("acFanSpeed")
        ) {
            tvAc.text = vehicleState.getAcText()
            lastAcOn = acOn
        }

        if (vehicleState.hasMusic()) {
            val musicText = vehicleState.getMusicText()
            if (tvMusic.visibility != View.VISIBLE) {
                tvMusic.visibility = View.VISIBLE
            }
            if (musicText != tvMusic.text.toString()) {
                animateTextChange(tvMusic, musicText)
            }
            tvMusic.isSelected = true
        } else {
            if (tvMusic.visibility != View.GONE) {
                tvMusic.visibility = View.GONE
            }
        }

        if (vehicleState.hasNavi()) {
            val naviText = vehicleState.getNaviText()
            if (tvNavi.visibility != View.VISIBLE) {
                tvNavi.visibility = View.VISIBLE
            }
            if (naviText != tvNavi.text.toString()) {
                animateTextChange(tvNavi, naviText)
            }
            tvNavi.isSelected = true
        } else {
            if (tvNavi.visibility != View.GONE) {
                tvNavi.visibility = View.GONE
            }
        }

        for (field in changed) {
            flashViewForField(field)
        }
        showFeedback(view, changed)
    }

    private fun animateTextChange(tv: TextView, newText: String) {
        tv.animate().alpha(0f).setDuration(100).withEndAction {
            tv.text = newText
            tv.animate().alpha(1f).setDuration(100).start()
        }.start()
    }

    private fun flashViewForField(field: String) {
        if (field == "battery") {
            flashBackground(gaugeBattery)
        } else if (field == "range" || field == "tirePressure") {
            flashBackground(tvRange)
        } else if (field.startsWith("ac")) {
            flashBackground(tvAc)
            flashTextColor(tvAc)
        }
    }

    private fun flashBackground(view: View) {
        val primary = context.getColor(R.color.primary)
        val transparent = 0x00FFFFFF
        val animator = ValueAnimator.ofObject(
            ArgbEvaluator(),
            transparent,
            primary and 0x33FFFFFF,
            transparent,
        )
        animator.duration = 500
        animator.addUpdateListener { animation ->
            view.setBackgroundColor(animation.animatedValue as Int)
        }
        animator.start()
    }

    private fun flashTextColor(tv: TextView) {
        val original = tv.currentTextColor
        val primary = context.getColor(R.color.primary)
        val animator = ObjectAnimator.ofArgb(tv, "textColor", original, primary, original)
        animator.duration = 600
        animator.start()
    }

    private fun showFeedback(view: View, changedFields: List<String>) {
        if (view.visibility != View.VISIBLE) return
        if (changedFields.isEmpty()) return

        val labels = HashSet<String>()
        for (field in changedFields) {
            val label = fieldLabelMap[field]
            if (label != null) labels.add(label)
        }
        if (labels.isEmpty()) return

        val text = if (labels.size == 1) {
            labels.iterator().next() + " 已更新"
        } else {
            val builder = StringBuilder()
            for (label in labels) {
                if (builder.isNotEmpty()) builder.append("、")
                builder.append(label)
            }
            "$builder 已更新"
        }

        showToast(text)
    }

    private fun showToast(text: String) {
        tvFeedback.text = text
        tvFeedback.visibility = View.VISIBLE
        tvFeedback.alpha = 0f
        tvFeedback.animate().cancel()
        tvFeedback.animate().alpha(1f).setDuration(200).withEndAction {
            tvFeedback.animate()
                .alpha(0f)
                .setDuration(200)
                .setStartDelay(1600)
                .withEndAction {
                    tvFeedback.visibility = View.GONE
                }
                .start()
        }.start()
    }

    companion object {
        private fun buildFieldLabelMap(): Map<String, String> {
            val map = HashMap<String, String>()
            map["battery"] = "电量"
            map["range"] = "续航"
            map["tirePressure"] = "胎压"
            map["ecoMode"] = "驾驶模式"
            map["acOn"] = "空调"
            map["acTemperature"] = "空调"
            map["acMode"] = "空调"
            map["acFanSpeed"] = "空调"
            map["acAirflow"] = "空调"
            map["door_driver"] = "车门"
            map["door_passenger"] = "车门"
            map["door_rear_left"] = "车门"
            map["door_rear_right"] = "车门"
            map["window_front_left"] = "车窗"
            map["window_front_right"] = "车窗"
            map["window_rear_left"] = "车窗"
            map["window_rear_right"] = "车窗"
            map["seatHeating_driver"] = "座椅"
            map["seatHeating_passenger"] = "座椅"
            map["seatPosition_driver"] = "座椅"
            map["seatPosition_passenger"] = "座椅"
            map["rearLeftSeat"] = "座椅"
            map["rearRightSeat"] = "座椅"
            map["wiper_front"] = "雨刷"
            map["wiper_rear"] = "雨刷"
            map["light_low_beam"] = "灯光"
            map["light_high_beam"] = "灯光"
            map["light_fog"] = "灯光"
            map["light_position_lamp"] = "灯光"
            map["light_interior"] = "灯光"
            map["light_hazard"] = "灯光"
            map["mirrorFold_left"] = "后视镜"
            map["mirrorFold_right"] = "后视镜"
            map["mirrorHeating_left"] = "后视镜"
            map["mirrorHeating_right"] = "后视镜"
            map["ambientColor"] = "氛围灯"
            map["ambientMode"] = "氛围灯"
            map["soundEffect"] = "音效"
            map["ceilingScreenOn"] = "吸顶屏"
            map["songName"] = "音乐"
            map["artist"] = "音乐"
            map["isPlaying"] = "音乐"
            map["destination"] = "导航"
            map["distance"] = "导航"
            map["eta"] = "导航"
            return map
        }
    }
}
