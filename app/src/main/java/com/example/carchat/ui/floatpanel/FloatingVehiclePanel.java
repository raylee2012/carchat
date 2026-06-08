package com.example.carchat.ui.floatpanel;

import android.animation.Animator;
import android.animation.AnimatorSet;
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

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
    private TextView tvFeedback;
    private ImageButton btnClose;

    private final Map<String, String> fieldLabelMap = buildFieldLabelMap();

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
        tvFeedback = panelView.findViewById(R.id.tvFeedback);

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
        showFeedback(changed);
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

    // ===== 振动反馈 + Toast =====

    private static Map<String, String> buildFieldLabelMap() {
        Map<String, String> m = new HashMap<>();
        m.put("battery", "电量");
        m.put("range", "续航");
        m.put("tirePressure", "胎压");
        m.put("ecoMode", "驾驶模式");
        m.put("acOn", "空调");
        m.put("acTemperature", "空调");
        m.put("acMode", "空调");
        m.put("acFanSpeed", "空调");
        m.put("acAirflow", "空调");
        m.put("door_driver", "车门");
        m.put("door_passenger", "车门");
        m.put("door_rear_left", "车门");
        m.put("door_rear_right", "车门");
        m.put("window_front_left", "车窗");
        m.put("window_front_right", "车窗");
        m.put("window_rear_left", "车窗");
        m.put("window_rear_right", "车窗");
        m.put("seatHeating_driver", "座椅");
        m.put("seatHeating_passenger", "座椅");
        m.put("seatPosition_driver", "座椅");
        m.put("seatPosition_passenger", "座椅");
        m.put("rearLeftSeat", "座椅");
        m.put("rearRightSeat", "座椅");
        m.put("wiper_front", "雨刷");
        m.put("wiper_rear", "雨刷");
        m.put("light_low_beam", "灯光");
        m.put("light_high_beam", "灯光");
        m.put("light_fog", "灯光");
        m.put("light_position_lamp", "灯光");
        m.put("light_interior", "灯光");
        m.put("light_hazard", "灯光");
        m.put("mirrorFold_left", "后视镜");
        m.put("mirrorFold_right", "后视镜");
        m.put("mirrorHeating_left", "后视镜");
        m.put("mirrorHeating_right", "后视镜");
        m.put("ambientColor", "氛围灯");
        m.put("ambientMode", "氛围灯");
        m.put("soundEffect", "音效");
        m.put("ceilingScreenOn", "吸顶屏");
        m.put("songName", "音乐");
        m.put("artist", "音乐");
        m.put("isPlaying", "音乐");
        m.put("destination", "导航");
        m.put("distance", "导航");
        m.put("eta", "导航");
        return m;
    }

    private void showFeedback(List<String> changedFields) {
        if (panelView == null || panelView.getVisibility() != View.VISIBLE) return;
        if (changedFields.isEmpty()) return;

        Set<String> labels = new HashSet<>();
        for (String field : changedFields) {
            String label = fieldLabelMap.get(field);
            if (label != null) labels.add(label);
        }
        if (labels.isEmpty()) return;

        String text;
        if (labels.size() == 1) {
            text = labels.iterator().next() + " 已更新";
        } else {
            StringBuilder sb = new StringBuilder();
            for (String l : labels) { if (sb.length() > 0) sb.append("、"); sb.append(l); }
            text = sb + " 已更新";
        }

        startVibrate();
        showToast(text);
    }

    private void startVibrate() {
        panelView.animate().cancel();
        panelView.setTranslationX(0);
        panelView.setTranslationY(0);

        ObjectAnimator shakeX = ObjectAnimator.ofFloat(panelView, "translationX",
            0f, 5f, -4f, 6f, -5f, 4f, -6f, 3f, -3f, 5f, -4f, 2f, 0f);
        shakeX.setDuration(800);

        ObjectAnimator shakeY = ObjectAnimator.ofFloat(panelView, "translationY",
            0f, -4f, 5f, -6f, 4f, -3f, 5f, -4f, 6f, -5f, 3f, -2f, 0f);
        shakeY.setDuration(750);

        panelView.setLayerType(View.LAYER_TYPE_HARDWARE, null);

        AnimatorSet set = new AnimatorSet();
        set.playTogether(shakeX, shakeY);
        set.addListener(new Animator.AnimatorListener() {
            @Override public void onAnimationStart(Animator a) {}
            @Override public void onAnimationEnd(Animator a) {
                panelView.setTranslationX(0);
                panelView.setTranslationY(0);
                panelView.setLayerType(View.LAYER_TYPE_NONE, null);
            }
            @Override public void onAnimationCancel(Animator a) {
                panelView.setTranslationX(0);
                panelView.setTranslationY(0);
                panelView.setLayerType(View.LAYER_TYPE_NONE, null);
            }
            @Override public void onAnimationRepeat(Animator a) {}
        });
        set.start();
    }

    private void showToast(String text) {
        tvFeedback.setText(text);
        tvFeedback.setVisibility(View.VISIBLE);
        tvFeedback.setAlpha(0f);
        tvFeedback.animate().cancel();
        tvFeedback.animate().alpha(1f).setDuration(200).withEndAction(() ->
            tvFeedback.animate().alpha(0f).setDuration(200).setStartDelay(1600).withEndAction(() ->
                tvFeedback.setVisibility(View.GONE)).start()
        ).start();
    }
}
