package com.example.carchat.ui.floatpanel

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import com.example.carchat.R
import com.example.carchat.domain.model.VehicleState
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
open class WindowOverlayManager @Inject constructor(
    private val vehicleState: VehicleState,
) {
    private var windowManager: WindowManager? = null
    private var context: Context? = null
    private var initialized = false
    private var isAnimating = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private var sheetAnimator: ObjectAnimator? = null
    private var autoShowPreviousState = State.HIDDEN

    private var panelView: View? = null
    private var maskView: View? = null
    private var sheetContainer: FrameLayout? = null
    private var sheetContentView: View? = null

    private var panelParams: WindowManager.LayoutParams? = null
    private var maskParams: WindowManager.LayoutParams? = null
    private var sheetParams: WindowManager.LayoutParams? = null

    private var floatingPanel: FloatingVehiclePanel? = null
    private var controlSheet: VehicleControlSheet? = null
    private var autoShowPreviousVehicleState: VehicleControlDisplayState? = null

    private val autoShowCoordinator: VehicleChangeAutoShowCoordinator
    private val autoShowStateListener: VehicleState.OnStateChangeListener

    enum class State {
        HIDDEN,
        PANEL_SHOWN,
        SHEET_SHOWN,
    }

    private var currentState = State.HIDDEN

    init {
        autoShowCoordinator = VehicleChangeAutoShowCoordinator(
            VehicleChangeAutoShowCoordinator.Scheduler { runnable, delayMillis ->
                mainHandler.postDelayed(runnable, delayMillis)
                VehicleChangeAutoShowCoordinator.Cancellable {
                    mainHandler.removeCallbacks(runnable)
                }
            },
            object : VehicleChangeAutoShowCoordinator.Actions {
                override fun isSheetShowing(): Boolean = currentState == State.SHEET_SHOWN

                override fun showSheetForAutoChange() {
                    controlSheet?.beginAutoChangePreview(autoShowPreviousVehicleState)
                    showSheet(true)
                }

                override fun highlightChangedFields(fields: List<String>) {
                    controlSheet?.highlightChangedFields(fields)
                }

                override fun hideAutoShownSheet() {
                    hideSheet(autoShowPreviousState)
                }
            },
        )
        autoShowStateListener = VehicleState.OnStateChangeListener {
            val changedFields = vehicleState.getLastChangedFields()
            mainHandler.post {
                if (autoShowCoordinator.onVehicleStateChanged(changedFields)) {
                    vehicleState.clearLastChangedFields()
                }
            }
        }
    }

    open fun init(context: Context) {
        if (initialized) return
        this.context = context
        windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

        if (!Settings.canDrawOverlays(context)) return

        initialized = true
        createPanelView()
        createMaskView()
        createSheetView()
        vehicleState.addOnStateChangeListener(autoShowStateListener)

        val manager = windowManager ?: return
        manager.addView(panelView, panelParams)
        manager.addView(maskView, maskParams)
        manager.addView(sheetContainer, sheetParams)
    }

    open fun reinit() {
        if (initialized) return
        val context = context ?: return
        if (!Settings.canDrawOverlays(context)) return
        if (windowManager == null) {
            windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        }

        initialized = true
        createPanelView()
        createMaskView()
        createSheetView()
        vehicleState.addOnStateChangeListener(autoShowStateListener)

        val manager = windowManager ?: return
        manager.addView(panelView, panelParams)
        manager.addView(maskView, maskParams)
        manager.addView(sheetContainer, sheetParams)
    }

    open fun release() {
        if (!initialized) return
        initialized = false

        floatingPanel?.detach()
        controlSheet?.detach()
        vehicleState.removeOnStateChangeListener(autoShowStateListener)
        autoShowCoordinator.onSheetHidden()
        autoShowPreviousVehicleState = null
        sheetAnimator?.cancel()
        sheetAnimator = null
        isAnimating = false
        currentState = State.HIDDEN
        autoShowPreviousState = State.HIDDEN

        val manager = windowManager
        if (manager != null) {
            panelView?.takeIf { it.windowToken != null }?.let { manager.removeView(it) }
            maskView?.takeIf { it.windowToken != null }?.let { manager.removeView(it) }
            sheetContainer?.takeIf { it.windowToken != null }?.let { manager.removeView(it) }
        }

        panelView = null
        maskView = null
        sheetContainer = null
    }

    open fun togglePanel() {
        if (!initialized) {
            reinit()
            if (!initialized) return
        }
        when (currentState) {
            State.HIDDEN -> showPanel()
            State.PANEL_SHOWN -> hidePanel()
            State.SHEET_SHOWN -> hideSheet()
        }
    }

    open fun beginAutoShowVehicleChanges() {
        runOnMain {
            autoShowPreviousVehicleState = VehicleControlDisplayState.fromVehicleState(vehicleState)
            autoShowCoordinator.beginAutoShowVehicleChanges()
        }
    }

    open fun endAutoShowVehicleChanges() {
        runOnMain {
            autoShowCoordinator.endAutoShowVehicleChanges()
        }
    }

    open fun showSheet() {
        showSheet(false)
    }

    private fun showSheet(fromAutoShow: Boolean) {
        if (!initialized || currentState == State.SHEET_SHOWN || isAnimating) return
        val context = context ?: return
        val maskView = maskView ?: return
        val sheetContainer = sheetContainer ?: return
        if (fromAutoShow) {
            autoShowPreviousState = currentState
        }

        bringToFront(maskView, maskParams)
        bringToFront(sheetContainer, sheetParams)
        panelView?.visibility = View.GONE
        maskView.visibility = View.VISIBLE
        sheetContainer.visibility = View.VISIBLE

        val sheetHeight = context.resources.displayMetrics.heightPixels * 65 / 100
        sheetContainer.translationY = sheetHeight.toFloat()

        val anim = ObjectAnimator.ofFloat(sheetContainer, "translationY", sheetHeight.toFloat(), 0f)
        anim.duration = 250
        anim.interpolator = DecelerateInterpolator(1.5f)
        anim.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (sheetAnimator !== animation) return
                sheetAnimator = null
                isAnimating = false
            }

            override fun onAnimationCancel(animation: Animator) {
                if (sheetAnimator === animation) {
                    sheetAnimator = null
                    isAnimating = false
                }
            }
        })
        isAnimating = true
        sheetAnimator = anim
        anim.start()

        currentState = State.SHEET_SHOWN
    }

    open fun hideSheet() {
        hideSheet(State.PANEL_SHOWN)
    }

    private fun hideSheet(nextState: State) {
        if (!initialized || currentState != State.SHEET_SHOWN || isAnimating) return
        val context = context ?: return
        autoShowCoordinator.onSheetHidden()
        controlSheet?.endAutoChangePreview()
        autoShowPreviousVehicleState = null

        val sheetHeight = context.resources.displayMetrics.heightPixels * 65 / 100
        val hidingSheet = sheetContainer
        val hidingMask = maskView
        val hidingPanel = panelView

        val anim = ObjectAnimator.ofFloat(hidingSheet, "translationY", 0f, sheetHeight.toFloat())
        anim.duration = 250
        anim.interpolator = AccelerateInterpolator(1.5f)
        anim.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (sheetAnimator !== animation) return
                sheetAnimator = null
                hidingSheet?.visibility = View.GONE
                hidingMask?.visibility = View.GONE
                hidingPanel?.visibility = if (nextState == State.PANEL_SHOWN) View.VISIBLE else View.GONE
                isAnimating = false
            }

            override fun onAnimationCancel(animation: Animator) {
                if (sheetAnimator === animation) {
                    sheetAnimator = null
                    isAnimating = false
                }
            }
        })
        isAnimating = true
        sheetAnimator = anim
        anim.start()

        currentState = nextState
    }

    open fun isPanelShowing(): Boolean = currentState == State.PANEL_SHOWN

    open fun getState(): State = currentState

    private fun showPanel() {
        val panelView = panelView ?: return
        bringToFront(panelView, panelParams)
        panelView.visibility = View.VISIBLE
        currentState = State.PANEL_SHOWN
    }

    private fun hidePanel() {
        val panelView = panelView ?: return
        panelView.visibility = View.GONE
        currentState = State.HIDDEN
    }

    private fun createPanelView() {
        val context = context ?: return
        val manager = windowManager ?: return
        floatingPanel = FloatingVehiclePanel(context, vehicleState)
        panelView = floatingPanel?.createView()

        floatingPanel?.setOnExpandListener(Runnable { showSheet() })
        floatingPanel?.setOnCloseListener(Runnable { hidePanel() })

        val overlayType = getOverlayType()

        val displayMetrics = context.resources.displayMetrics
        val screenW = displayMetrics.widthPixels
        val screenH = displayMetrics.heightPixels
        val panelW = (280 * displayMetrics.density).toInt()

        panelParams = WindowManager.LayoutParams(
            panelW,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )
        panelParams?.gravity = Gravity.TOP or Gravity.START
        panelParams?.x = screenW - panelW - 32
        panelParams?.y = screenH / 3

        floatingPanel?.setWindowParams(manager, panelParams)
        floatingPanel?.attach()

        panelView?.visibility = View.GONE
    }

    private fun createMaskView() {
        val context = context ?: return
        maskView = View(context)
        maskView?.setBackgroundColor(0x80000000.toInt())
        maskView?.visibility = View.GONE
        maskView?.setOnClickListener { hideSheet() }

        maskParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            getOverlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        )
    }

    private fun createSheetView() {
        val context = context ?: return
        controlSheet = VehicleControlSheet(context, vehicleState)
        sheetContentView = controlSheet?.createView()

        val sheetHeight = context.resources.displayMetrics.heightPixels * 50 / 100

        sheetContainer = FrameLayout(context)
        sheetContainer?.setBackgroundResource(R.drawable.sheet_rounded_top)
        sheetContainer?.addView(
            sheetContentView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        sheetContainer?.visibility = View.GONE
        sheetContainer?.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                autoShowCoordinator.onSheetTouchedByUser()
            }
            false
        }

        controlSheet?.setOnDismissListener(Runnable { hideSheet() })
        controlSheet?.setOnUserInteractionListener(Runnable { autoShowCoordinator.onSheetTouchedByUser() })

        sheetParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            sheetHeight,
            getOverlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )
        sheetParams?.gravity = Gravity.BOTTOM
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            sheetParams?.fitInsetsTypes = 0
        }

        controlSheet?.attach()
    }

    private fun bringToFront(view: View?, params: WindowManager.LayoutParams?) {
        if (view == null || params == null) return
        val manager = windowManager ?: return
        if (view.windowToken != null) {
            manager.removeView(view)
        }
        manager.addView(view, params)
    }

    private fun runOnMain(runnable: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runnable()
        } else {
            mainHandler.post { runnable() }
        }
    }

    private fun getOverlayType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }
}
