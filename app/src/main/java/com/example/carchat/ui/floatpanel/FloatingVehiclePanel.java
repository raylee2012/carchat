package com.example.carchat.ui.floatpanel;

import android.animation.ArgbEvaluator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.ui.common.VehicleGaugeView;

import java.util.List;

public class FloatingVehiclePanel {

    private final Context context;
    private final VehicleState vehicleState;
    private View panelView;
    private WindowManager windowManager;
    private WindowManager.LayoutParams panelParams;
    private float dX, dY;

    private VehicleGaugeView gaugeBattery;
    private TextView tvRange, tvAc, tvDoor, btnExpand;
    private TextView tvMusic, tvNavi;
    private ImageButton btnClose;

    private int lastBattery = -1;
    private int lastRange = -1;
    private boolean lastAcOn = false;
    private String lastDoorSummary = "";

    private Runnable expandListener;
    private Runnable closeListener;

    private VehicleState.OnStateChangeListener stateListener;

    public FloatingVehiclePanel(Context context, VehicleState vehicleState) {
        this.context = context;
        this.vehicleState = vehicleState;
    }

    public void setOnExpandListener(Runnable listener) {
        this.expandListener = listener;
    }

    public void setOnCloseListener(Runnable listener) {
        this.closeListener = listener;
    }

    public View createView() {
        android.view.ContextThemeWrapper themedCtx = new android.view.ContextThemeWrapper(context, R.style.Theme_CarChat);
        panelView = LayoutInflater.from(themedCtx).inflate(R.layout.float_vehicle_panel, null);
        bindViews();
        setupDrag();
        setupButtons();
        bindData();
        return panelView;
    }

    public void attach() {
        stateListener = this::bindData;
        vehicleState.addOnStateChangeListener(stateListener);
    }

    public void detach() {
        if (stateListener != null) {
            vehicleState.removeOnStateChangeListener(stateListener);
            stateListener = null;
        }
    }

    public void setWindowParams(WindowManager wm, WindowManager.LayoutParams params) {
        this.windowManager = wm;
        this.panelParams = params;
    }

    private void bindViews() {
        gaugeBattery = panelView.findViewById(R.id.gaugeBattery);
        tvRange = panelView.findViewById(R.id.tvRange);
        tvAc = panelView.findViewById(R.id.tvAc);
        tvDoor = panelView.findViewById(R.id.tvDoor);
        tvMusic = panelView.findViewById(R.id.tvMusic);
        tvNavi = panelView.findViewById(R.id.tvNavi);

        tvRange.setSelected(true);
        tvAc.setSelected(true);
        tvDoor.setSelected(true);
        btnExpand = panelView.findViewById(R.id.btnExpand);
        btnClose = panelView.findViewById(R.id.btnClosePanel);

        gaugeBattery.setColors(
            context.getColor(R.color.error),
            context.getColor(R.color.warning),
            context.getColor(R.color.success)
        );
        gaugeBattery.setEnabled(false);
    }

    private void setupButtons() {
        btnClose.setOnClickListener(v -> {
            if (closeListener != null) closeListener.run();
        });
        btnExpand.setOnClickListener(v -> {
            if (expandListener != null) expandListener.run();
        });
    }

    private void setupDrag() {
        View titleArea = (View) panelView.findViewById(R.id.btnClosePanel).getParent();
        titleArea.setOnTouchListener((v, event) -> {
            if (windowManager == null || panelParams == null) return false;
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    dX = panelParams.x - event.getRawX();
                    dY = panelParams.y - event.getRawY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float newX = event.getRawX() + dX;
                    float newY = event.getRawY() + dY;
                    int screenW = context.getResources().getDisplayMetrics().widthPixels;
                    int screenH = context.getResources().getDisplayMetrics().heightPixels;
                    int panelW = panelView.getWidth();
                    int panelH = panelView.getHeight();
                    panelParams.x = (int) Math.max(0, Math.min(newX, screenW - panelW));
                    panelParams.y = (int) Math.max(0, Math.min(newY, screenH - panelH));
                    windowManager.updateViewLayout(panelView, panelParams);
                    return true;
                default:
                    return false;
            }
        });
    }

    public void bindData() {
        if (panelView == null) return;

        List<String> changed = vehicleState.getLastChangedFields();

        int battery = vehicleState.getBattery();
        if (battery != lastBattery) {
            gaugeBattery.animateProgress(battery);
            lastBattery = battery;
        }

        int range = vehicleState.getRange();
        if (range != lastRange) {
            tvRange.setText(context.getString(R.string.vehicle_range_format, range));
            lastRange = range;
        }

        boolean acOn = vehicleState.isAcOn();
        if (acOn != lastAcOn || changed.contains("acOn") || changed.contains("acTemperature")
                || changed.contains("acMode") || changed.contains("acFanSpeed")) {
            tvAc.setText(vehicleState.getAcText());
            lastAcOn = acOn;
        }

        String doorSummary = vehicleState.getDoorLockStatus();
        if (!doorSummary.equals(lastDoorSummary)) {
            tvDoor.setText(summarizeDoors(doorSummary));
            lastDoorSummary = doorSummary;
        }

        if (vehicleState.hasMusic()) {
            String musicText = vehicleState.getMusicText();
            if (tvMusic.getVisibility() != View.VISIBLE) {
                tvMusic.setVisibility(View.VISIBLE);
            }
            if (!musicText.equals(tvMusic.getText().toString())) {
                animateTextChange(tvMusic, musicText);
            }
            tvMusic.setSelected(true);
        } else {
            if (tvMusic.getVisibility() != View.GONE) {
                tvMusic.setVisibility(View.GONE);
            }
        }

        if (vehicleState.hasNavi()) {
            String naviText = vehicleState.getNaviText();
            if (tvNavi.getVisibility() != View.VISIBLE) {
                tvNavi.setVisibility(View.VISIBLE);
            }
            if (!naviText.equals(tvNavi.getText().toString())) {
                animateTextChange(tvNavi, naviText);
            }
            tvNavi.setSelected(true);
        } else {
            if (tvNavi.getVisibility() != View.GONE) {
                tvNavi.setVisibility(View.GONE);
            }
        }

        for (String field : changed) {
            flashViewForField(field);
        }
        vehicleState.clearLastChangedFields();
    }

    private String summarizeDoors(String fullStatus) {
        if (fullStatus.contains("关闭已锁") && !fullStatus.contains("关闭解锁")) {
            return context.getString(R.string.vehicle_door_all_locked);
        }
        if (fullStatus.contains("关闭解锁") && !fullStatus.contains("关闭已锁")) {
            return context.getString(R.string.vehicle_door_all_unlocked);
        }
        return context.getString(R.string.vehicle_door_partial);
    }

    private void animateTextChange(TextView tv, String newText) {
        tv.animate().alpha(0f).setDuration(100).withEndAction(() -> {
            tv.setText(newText);
            tv.animate().alpha(1f).setDuration(100).start();
        }).start();
    }

    private void flashViewForField(String field) {
        if (field.equals("battery")) {
            flashBackground(gaugeBattery);
        } else if (field.equals("range") || field.equals("tirePressure")) {
            flashBackground(tvRange);
        } else if (field.startsWith("ac")) {
            flashBackground(tvAc);
            flashTextColor(tvAc);
        } else if (field.startsWith("door") || field.startsWith("window")) {
            flashBackground(tvDoor);
            flashTextColor(tvDoor);
        }
    }

    private void flashBackground(View view) {
        int primary = context.getColor(R.color.primary);
        int transparent = 0x00FFFFFF;
        ValueAnimator animator = ValueAnimator.ofObject(new ArgbEvaluator(),
            transparent, primary & 0x33FFFFFF, transparent);
        animator.setDuration(500);
        animator.addUpdateListener(animation ->
            view.setBackgroundColor((Integer) animation.getAnimatedValue()));
        animator.start();
    }

    private void flashTextColor(TextView tv) {
        int original = tv.getCurrentTextColor();
        int primary = context.getColor(R.color.primary);
        ObjectAnimator animator = ObjectAnimator.ofArgb(tv, "textColor", original, primary, original);
        animator.setDuration(600);
        animator.start();
    }
}
