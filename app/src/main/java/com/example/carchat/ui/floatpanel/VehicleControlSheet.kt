package com.example.carchat.ui.floatpanel

import android.content.Context
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import com.example.carchat.R
import com.example.carchat.domain.model.VehicleState

class VehicleControlSheet(
    private val context: Context,
    private val vehicleState: VehicleState,
) {
    private var sheetView: View? = null
    private var powerColumn: LinearLayout? = null
    private var comfortColumn: LinearLayout? = null
    private var lightsColumn: LinearLayout? = null
    private var powerView: PowerTabView? = null
    private var comfortView: ComfortTabView? = null
    private var lightsView: LightsTabView? = null
    private var stateListener: VehicleState.OnStateChangeListener? = null
    private var dismissListener: Runnable? = null
    private var userInteractionListener: Runnable? = null
    private var displayState: VehicleControlDisplayState? = null
    private var latestState: VehicleControlDisplayState? = null

    fun setOnDismissListener(listener: Runnable?) {
        dismissListener = listener
    }

    fun setOnUserInteractionListener(listener: Runnable?) {
        userInteractionListener = listener
    }

    fun createView(): View {
        val themedContext = ContextThemeWrapper(context, R.style.Theme_CarChat)
        val view = LayoutInflater.from(themedContext)
            .inflate(R.layout.sheet_vehicle_control, null)
        sheetView = view

        view.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                userInteractionListener?.run()
            }
            false
        }

        val btnClose = view.findViewById<ImageButton>(R.id.btnCloseSheet)
        btnClose.setOnClickListener {
            dismissListener?.run()
        }

        powerColumn = view.findViewById(R.id.powerColumn)
        comfortColumn = view.findViewById(R.id.comfortColumn)
        lightsColumn = view.findViewById(R.id.lightsColumn)

        powerView = PowerTabView(themedContext, vehicleState)
        powerColumn?.addView(powerView)

        comfortView = ComfortTabView(themedContext, vehicleState)
        comfortColumn?.addView(comfortView)

        lightsView = LightsTabView(themedContext, vehicleState)
        lightsColumn?.addView(lightsView)

        return view
    }

    fun highlightChangedFields(fields: List<String>?) {
        val currentDisplay = displayState
        val currentLatest = latestState
        if (currentDisplay != null && currentLatest != null) {
            currentDisplay.applyFieldsFrom(currentLatest, fields)
            refreshWithDisplayState()
        }
        powerView?.highlightChangedFields(fields)
        comfortView?.highlightChangedFields(fields)
        lightsView?.highlightChangedFields(fields)
    }

    fun beginAutoChangePreview(previousState: VehicleControlDisplayState?) {
        displayState = previousState?.copy()
        latestState = VehicleControlDisplayState.fromVehicleState(vehicleState)
        refreshWithDisplayState()
    }

    fun endAutoChangePreview() {
        displayState = null
        latestState = null
        refresh()
    }

    fun attach() {
        stateListener = VehicleState.OnStateChangeListener {
            if (displayState != null) {
                latestState = VehicleControlDisplayState.fromVehicleState(vehicleState)
                return@OnStateChangeListener
            }
            refresh()
        }
        vehicleState.addOnStateChangeListener(stateListener)
    }

    fun detach() {
        val listener = stateListener
        if (listener != null) {
            vehicleState.removeOnStateChangeListener(listener)
        }
    }

    private fun refresh() {
        powerView?.refresh()
        comfortView?.refresh()
        lightsView?.refresh()
    }

    private fun refreshWithDisplayState() {
        val currentDisplay = displayState
        if (currentDisplay == null) {
            refresh()
            return
        }
        powerView?.refresh(currentDisplay)
        comfortView?.refresh(currentDisplay)
        lightsView?.refresh(currentDisplay)
    }
}
