package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

public class FloatingVehiclePanel {

    private final Context context;
    private final VehicleState vehicleState;
    private View panelView;
    private ViewGroup parentLayout;
    private boolean isShowing = false;
    private float dX, dY;

    public FloatingVehiclePanel(Context context, VehicleState vehicleState) {
        this.context = context;
        this.vehicleState = vehicleState;
    }

    public void init(ViewGroup parent) {
        this.parentLayout = parent;
        panelView = LayoutInflater.from(context).inflate(R.layout.float_vehicle_panel, parent, false);
        panelView.setVisibility(View.GONE);
        parent.addView(panelView, new ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setupDrag();
        setupCloseButton();
        bindData();
        vehicleState.setOnStateChangeListener(this::bindData);
    }

    public void toggle() {
        if (isShowing) hide(); else show();
    }

    public void show() {
        if (panelView != null) { panelView.setVisibility(View.VISIBLE); isShowing = true; }
    }

    public void hide() {
        if (panelView != null) { panelView.setVisibility(View.GONE); isShowing = false; }
    }

    public boolean isShowing() { return isShowing; }

    private void setupCloseButton() {
        ImageButton btn = panelView.findViewById(R.id.btnClosePanel);
        btn.setOnClickListener(v -> hide());
    }

    private void setupDrag() {
        panelView.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    dX = v.getX() - event.getRawX();
                    dY = v.getY() - event.getRawY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float newX = event.getRawX() + dX;
                    float newY = event.getRawY() + dY;
                    if (parentLayout != null) {
                        int maxX = parentLayout.getWidth() - v.getWidth();
                        int maxY = parentLayout.getHeight() - v.getHeight();
                        newX = Math.max(0, Math.min(newX, maxX));
                        newY = Math.max(0, Math.min(newY, maxY));
                    }
                    v.animate().x(newX).y(newY).setDuration(0).start();
                    return true;
                default:
                    return false;
            }
        });
    }

    private void bindData() {
        if (panelView == null) return;
        LinearLayout container = panelView.findViewById(R.id.contentContainer);
        container.removeAllViews();

        addRow(container, vehicleState.getBatteryText());
        addRow(container, vehicleState.getRangeText());
        addRow(container, vehicleState.getTireText());
        for (int i = 0; i < 4; i++) addRow(container, vehicleState.getDoorText(i));
        for (int i = 0; i < 4; i++) addRow(container, vehicleState.getWindowText(i));
        for (int i = 0; i < 2; i++) addRow(container, vehicleState.getSeatText(i));
        for (int i = 0; i < 2; i++) addRow(container, vehicleState.getWiperText(i));
        for (int i = 0; i < 6; i++) addRow(container, vehicleState.getLightText(i));
        for (int i = 0; i < 2; i++) addRow(container, vehicleState.getMirrorText(i));
        addRow(container, vehicleState.getAcText());
    }

    private void addRow(LinearLayout container, String text) {
        String[] parts = text.split(" ", 2);
        String label = parts[0];
        String value = parts.length > 1 ? parts[1] : "";

        LinearLayout row = new LinearLayout(context);
        row.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, (int) dpToPx(40)));
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);

        TextView labelView = new TextView(context);
        labelView.setText(label);
        labelView.setTextColor(0xFFFFFFFF);
        labelView.setTextSize(14);

        TextView valueView = new TextView(context);
        valueView.setText(value);
        valueView.setTextColor(0xFF0A84FF);
        valueView.setTextSize(14);

        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp1.weight = 1;
        lp2.weight = 2;
        labelView.setLayoutParams(lp1);
        valueView.setLayoutParams(lp2);

        row.addView(labelView);
        row.addView(valueView);
        container.addView(row);
    }

    private float dpToPx(float dp) {
        return dp * context.getResources().getDisplayMetrics().density;
    }
}
