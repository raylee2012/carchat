package com.example.carchat.ui.common

import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class VehicleGaugeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    private var progress = 0 // 0-100
    private val strokeWidthDp = 3f
    private var colorLow = 0xFFF44336.toInt()
    private var colorMid = 0xFFFFC107.toInt()
    private var colorHigh = 0xFF4CAF50.toInt()
    private var colorTrack = 0xFFE0E0E0.toInt()

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rectF = RectF()
    private var progressAnimator: ObjectAnimator? = null
    private var isDragging = false
    private var progressListener: OnProgressChangeListener? = null

    init {
        val strokePx = strokeWidthDp * resources.displayMetrics.density
        trackPaint.style = Paint.Style.STROKE
        trackPaint.strokeWidth = strokePx
        trackPaint.color = colorTrack
        trackPaint.strokeCap = Paint.Cap.ROUND

        progressPaint.style = Paint.Style.STROKE
        progressPaint.strokeWidth = strokePx
        progressPaint.strokeCap = Paint.Cap.ROUND

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.color = 0xFF212121.toInt()
        textPaint.textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            14f,
            resources.displayMetrics,
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = min(width, height)
        val padding = progressPaint.strokeWidth
        rectF.set(padding, padding, size - padding, size - padding)

        canvas.drawArc(rectF, 135f, 270f, false, trackPaint)

        progressPaint.color = getProgressColor()
        val sweep = 270f * progress / 100f
        canvas.drawArc(rectF, 135f, sweep, false, progressPaint)

        val text = "$progress%"
        val centerX = size / 2f
        val centerY = size / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(text, centerX, centerY, textPaint)
    }

    private fun getProgressColor(): Int {
        if (progress < 20) return colorLow
        if (progress < 50) return colorMid
        return colorHigh
    }

    fun setProgress(progress: Int) {
        this.progress = max(0, min(100, progress))
        invalidate()
    }

    fun animateProgress(target: Int) {
        progressAnimator?.takeIf { it.isRunning }?.cancel()
        progressAnimator = ObjectAnimator.ofInt(this, "progress", progress, target).apply {
            duration = 400
            interpolator = DecelerateInterpolator(1.5f)
            start()
        }
    }

    fun setColors(low: Int, mid: Int, high: Int) {
        colorLow = low
        colorMid = mid
        colorHigh = high
        invalidate()
    }

    fun setTrackColor(color: Int) {
        colorTrack = color
        trackPaint.color = color
        invalidate()
    }

    fun setTextColor(color: Int) {
        textPaint.color = color
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = min(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(heightMeasureSpec))
        setMeasuredDimension(size, size)
    }

    interface OnProgressChangeListener {
        fun onProgressChanged(progress: Int)
        fun onProgressConfirmed(progress: Int)
    }

    fun setOnProgressChangeListener(listener: OnProgressChangeListener?) {
        progressListener = listener
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled) return false

        val centerX = width / 2f
        val centerY = height / 2f
        val x = event.x - centerX
        val y = event.y - centerY

        var angle = Math.toDegrees(atan2(y.toDouble(), x.toDouble()))
        if (angle < 0) angle += 360.0

        // Arc: 135 to 405 (45), subtract 135 offset.
        var arcAngle = angle - 135.0
        if (arcAngle < 0) arcAngle += 360.0
        if (arcAngle > 270 && angle < 135) arcAngle = 0.0
        if (arcAngle > 270) arcAngle = 270.0

        val newProgress = max(0, min(100, (arcAngle / 270.0 * 100.0).toFloat().roundToInt()))

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                isDragging = true
                setProgress(newProgress)
                progressListener?.onProgressChanged(progress)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (isDragging) {
                    setProgress(newProgress)
                    progressListener?.onProgressChanged(progress)
                }
                return true
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL,
            -> {
                if (isDragging) {
                    isDragging = false
                    progressListener?.onProgressConfirmed(progress)
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
