package com.example.carchat.ui.floatpanel

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.cornex.voicekit.VoiceKitManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatOverlayManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val viewModel: FloatingChatViewModel,
    private val voiceKitManager: VoiceKitManager,
) {
    private var windowManager: WindowManager? = null
    private var initialized = false

    private var bubbleView: ChatBubbleView? = null
    private var cardView: ChatCardView? = null

    private var bubbleParams: WindowManager.LayoutParams? = null
    private var cardParams: WindowManager.LayoutParams? = null

    private var lifecycleObserver: DefaultLifecycleObserver? = null

    enum class State {
        HIDDEN,
        BUBBLE_SHOWN,
        CARD_SHOWN,
    }

    private var currentState = State.HIDDEN

    fun init() {
        if (initialized) return
        windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

        if (!Settings.canDrawOverlays(context)) return

        initialized = true

        createBubbleView()
        createCardView()

        val manager = windowManager ?: return
        manager.addView(bubbleView, bubbleParams)
        manager.addView(cardView, cardParams)

        lifecycleObserver = object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                showBubble()
            }

            override fun onStart(owner: LifecycleOwner) {
                hideAll()
            }
        }
        ProcessLifecycleOwner.get().lifecycle.addObserver(lifecycleObserver!!)
    }

    fun release() {
        if (!initialized) return
        initialized = false

        val observer = lifecycleObserver
        if (observer != null) {
            ProcessLifecycleOwner.get().lifecycle.removeObserver(observer)
            lifecycleObserver = null
        }

        cardView?.release()
        val manager = windowManager
        if (manager != null) {
            bubbleView?.takeIf { it.windowToken != null }?.let { manager.removeView(it) }
            cardView?.takeIf { it.windowToken != null }?.let { manager.removeView(it) }
        }
        bubbleView = null
        cardView = null
    }

    private fun showBubble() {
        if (!initialized || currentState == State.BUBBLE_SHOWN) return
        bubbleView?.show()
        cardView?.hide()
        currentState = State.BUBBLE_SHOWN
    }

    private fun showCard() {
        if (!initialized || currentState == State.CARD_SHOWN) return
        viewModel.init()
        bubbleView?.hide()
        cardView?.show()
        currentState = State.CARD_SHOWN
    }

    private fun hideCard() {
        if (!initialized || currentState != State.CARD_SHOWN) return
        cardView?.hide()
        bubbleView?.show()
        currentState = State.BUBBLE_SHOWN
    }

    private fun hideAll() {
        if (!initialized || currentState == State.HIDDEN) return
        cardView?.release()
        bubbleView?.hide()
        cardView?.hide()
        currentState = State.HIDDEN
    }

    private fun createBubbleView() {
        val manager = windowManager ?: return
        bubbleView = ChatBubbleView(context)

        val displayMetrics = context.resources.displayMetrics
        val screenH = displayMetrics.heightPixels
        val size = (56 * displayMetrics.density).toInt()

        bubbleParams = WindowManager.LayoutParams(
            size,
            size,
            getOverlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )
        bubbleParams?.gravity = Gravity.TOP or Gravity.START
        bubbleParams?.x = 0
        bubbleParams?.y = (screenH - size) / 2

        bubbleView?.setWindowParams(manager, bubbleParams)
        bubbleView?.setOnExpandListener { showCard() }
        bubbleView?.hide()
    }

    private fun createCardView() {
        val manager = windowManager ?: return
        cardView = ChatCardView(context)

        val displayMetrics = context.resources.displayMetrics
        val screenW = displayMetrics.widthPixels
        val screenH = displayMetrics.heightPixels
        val cardW = (screenW * 0.3).toInt()
        val cardMaxHeight = (screenH * 0.6).toInt()

        cardParams = WindowManager.LayoutParams(
            cardW,
            cardMaxHeight,
            getOverlayType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )
        cardParams?.gravity = Gravity.TOP or Gravity.START
        cardParams?.x = if (cardW < screenW) screenW - cardW - (8 * displayMetrics.density).toInt() else 0
        cardParams?.y = (screenH - cardMaxHeight) / 2

        val params = cardParams ?: return
        cardView?.init(viewModel, manager, params, voiceKitManager)
        cardView?.setMaxContentHeight(0)
        cardView?.setOnCloseListener { hideCard() }
        cardView?.hide()
    }

    private fun getOverlayType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }
}
