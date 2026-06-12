package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

import java.util.List;

public class VehicleControlSheet {

    private final Context context;
    private final VehicleState vehicleState;
    private View sheetView;
    private LinearLayout powerColumn, comfortColumn, lightsColumn;
    private PowerTabView powerView;
    private ComfortTabView comfortView;
    private LightsTabView lightsView;
    private VehicleState.OnStateChangeListener stateListener;
    private Runnable dismissListener;
    private Runnable userInteractionListener;
    private VehicleControlDisplayState displayState;
    private VehicleControlDisplayState latestState;

    public VehicleControlSheet(Context context, VehicleState vehicleState) {
        this.context = context;
        this.vehicleState = vehicleState;
    }

    public void setOnDismissListener(Runnable listener) {
        this.dismissListener = listener;
    }

    public void setOnUserInteractionListener(Runnable listener) {
        this.userInteractionListener = listener;
    }

    public View createView() {
        android.view.ContextThemeWrapper themedCtx = new android.view.ContextThemeWrapper(context, R.style.Theme_CarChat);
        sheetView = LayoutInflater.from(themedCtx)
            .inflate(R.layout.sheet_vehicle_control, null);
        sheetView.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN && userInteractionListener != null) {
                userInteractionListener.run();
            }
            return false;
        });

        ImageButton btnClose = sheetView.findViewById(R.id.btnCloseSheet);
        btnClose.setOnClickListener(v -> {
            if (dismissListener != null) dismissListener.run();
        });

        powerColumn = sheetView.findViewById(R.id.powerColumn);
        comfortColumn = sheetView.findViewById(R.id.comfortColumn);
        lightsColumn = sheetView.findViewById(R.id.lightsColumn);

        powerView = new PowerTabView(themedCtx, vehicleState);
        powerColumn.addView(powerView);

        comfortView = new ComfortTabView(themedCtx, vehicleState);
        comfortColumn.addView(comfortView);

        lightsView = new LightsTabView(themedCtx, vehicleState);
        lightsColumn.addView(lightsView);

        return sheetView;
    }

    public void highlightChangedFields(List<String> fields) {
        if (displayState != null && latestState != null) {
            displayState.applyFieldsFrom(latestState, fields);
            refreshWithDisplayState();
        }
        if (powerView != null) powerView.highlightChangedFields(fields);
        if (comfortView != null) comfortView.highlightChangedFields(fields);
        if (lightsView != null) lightsView.highlightChangedFields(fields);
    }

    public void beginAutoChangePreview(VehicleControlDisplayState previousState) {
        displayState = previousState != null ? previousState.copy() : null;
        latestState = VehicleControlDisplayState.fromVehicleState(vehicleState);
        refreshWithDisplayState();
    }

    public void endAutoChangePreview() {
        displayState = null;
        latestState = null;
        refresh();
    }

    public void attach() {
        stateListener = () -> {
            if (displayState != null) {
                latestState = VehicleControlDisplayState.fromVehicleState(vehicleState);
                return;
            }
            refresh();
        };
        vehicleState.addOnStateChangeListener(stateListener);
    }

    public void detach() {
        if (stateListener != null) {
            vehicleState.removeOnStateChangeListener(stateListener);
        }
    }

    private void refresh() {
        if (powerView != null) powerView.refresh();
        if (comfortView != null) comfortView.refresh();
        if (lightsView != null) lightsView.refresh();
    }

    private void refreshWithDisplayState() {
        if (displayState == null) {
            refresh();
            return;
        }
        if (powerView != null) powerView.refresh(displayState);
        if (comfortView != null) comfortView.refresh(displayState);
        if (lightsView != null) lightsView.refresh(displayState);
    }
}
