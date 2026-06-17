package com.example.carchat.ui.floatpanel

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.content.Context
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import com.example.carchat.R
import kotlin.math.abs

class ChatBubbleView(context: Context) : FrameLayout(context) {
    private var windowManager: WindowManager? = null
    private var overlayLayoutParams: WindowManager.LayoutParams? = null
    private var onExpandListener: OnClickListener? = null

    private var initialTouchX = 0f
    private var initialTouchY = 0f
    private var initialX = 0f
    private var initialY = 0f
    private var isDragging = false
    private var lastClickTime = 0L

    init {
        init(context)
    }

    fun setWindowParams(wm: WindowManager?, params: WindowManager.LayoutParams?) {
        windowManager = wm
        overlayLayoutParams = params
    }

    fun setOnExpandListener(listener: OnClickListener?) {
        onExpandListener = listener
    }

    override fun getLayoutParams(): WindowManager.LayoutParams? = overlayLayoutParams

    private fun init(context: Context) {
        LayoutInflater.from(context).inflate(R.layout.view_chat_bubble, this, true)

        setOnTouchListener { _, event ->
            val params = overlayLayoutParams ?: return@setOnTouchListener false
            val manager = windowManager ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    initialX = params.x.toFloat()
                    initialY = params.y.toFloat()
                    isDragging = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - initialTouchX
                    val dy = event.rawY - initialTouchY
                    if (abs(dx) > CLICK_THRESHOLD || abs(dy) > CLICK_THRESHOLD) {
                        isDragging = true
                    }
                    if (isDragging) {
                        params.x = (initialX + dx).toInt()
                        params.y = (initialY + dy).toInt()
                        manager.updateViewLayout(this, params)
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (isDragging) {
                        snapToEdge()
                    } else {
                        val now = System.currentTimeMillis()
                        if (now - lastClickTime > DEBOUNCE_MS) {
                            lastClickTime = now
                            onExpandListener?.onClick(this)
                        }
                    }
                    true
                }

                else -> false
            }
        }
    }

    private fun snapToEdge() {
        val params = overlayLayoutParams ?: return
        val manager = windowManager ?: return
        if (width <= 0) return
        val screenW = resources.displayMetrics.widthPixels
        val centerX = params.x + width / 2
        val newX = if (centerX < screenW / 2) 0 else screenW - width

        params.x = newX
        manager.updateViewLayout(this, params)
    }

    fun show() {
        visibility = VISIBLE
        alpha = 1f
        scaleX = 1f
        scaleY = 1f
    }

    fun hide() {
        visibility = GONE
    }

    fun animateOut(onEnd: Runnable?) {
        animate()
            .alpha(0f)
            .scaleX(0.5f)
            .scaleY(0.5f)
            .setDuration(200)
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    visibility = GONE
                    onEnd?.run()
                }
            })
            .start()
    }

    fun animateIn() {
        alpha = 0f
        scaleX = 0.5f
        scaleY = 0.5f
        visibility = VISIBLE
        animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(200)
            .start()
    }

    companion object {
        private const val CLICK_THRESHOLD = 10
        private const val DEBOUNCE_MS = 300L
    }
}
