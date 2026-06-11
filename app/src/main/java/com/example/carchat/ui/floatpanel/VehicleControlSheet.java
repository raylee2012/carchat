package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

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

    public VehicleControlSheet(Context context, VehicleState vehicleState) {
        this.context = context;
        this.vehicleState = vehicleState;
    }

    public void setOnDismissListener(Runnable listener) {
        this.dismissListener = listener;
    }

    public View createView() {
        android.view.ContextThemeWrapper themedCtx = new android.view.ContextThemeWrapper(context, R.style.Theme_CarChat);
        sheetView = LayoutInflater.from(themedCtx)
            .inflate(R.layout.sheet_vehicle_control, null);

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

    public void attach() {
        stateListener = () -> {
            if (powerView != null) powerView.refresh();
            if (comfortView != null) comfortView.refresh();
            if (lightsView != null) lightsView.refresh();
        };
        vehicleState.addOnStateChangeListener(stateListener);
    }

    public void detach() {
        if (stateListener != null) {
            vehicleState.removeOnStateChangeListener(stateListener);
        }
    }
}
