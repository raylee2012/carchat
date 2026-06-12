package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.util.TypedValue;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

import java.util.List;

public class ComfortTabView extends LinearLayout {
    private final VehicleState vehicleState;
    private TextView tvTemp;
    private LinearLayout acSwitchContainer, acModeContainer, acFanContainer;
    private LinearLayout driverHeatContainer, passengerHeatContainer;

    public ComfortTabView(Context context, VehicleState vehicleState) {
        super(context);
        this.vehicleState = vehicleState;
        init();
    }

    private void init() {
        inflate(getContext(), R.layout.sheet_tab_comfort, this);
        setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        tvTemp = findViewById(R.id.tvTemp);
        Button btnTempDown = findViewById(R.id.btnTempDown);
        Button btnTempUp = findViewById(R.id.btnTempUp);

        acSwitchContainer = findViewById(R.id.acSwitchContainer);
        acModeContainer = findViewById(R.id.acModeContainer);
        acFanContainer = findViewById(R.id.acFanContainer);
        driverHeatContainer = findViewById(R.id.driverHeatContainer);
        passengerHeatContainer = findViewById(R.id.passengerHeatContainer);

        btnTempDown.setOnClickListener(v -> {
            int t = vehicleState.getAcTemperature();
            if (t > 16) vehicleState.setAcTemperature(t - 1);
            refresh();
        });
        btnTempUp.setOnClickListener(v -> {
            int t = vehicleState.getAcTemperature();
            if (t < 30) vehicleState.setAcTemperature(t + 1);
            refresh();
        });

        refresh();
    }

    public void refresh() {
        refresh(null);
    }

    public void refresh(VehicleControlDisplayState displayState) {
        int acTemperature = displayState != null ? displayState.getAcTemperature() : vehicleState.getAcTemperature();
        boolean acOn = displayState != null ? displayState.isAcOn() : vehicleState.isAcOn();
        String mode = displayState != null ? displayState.getAcMode() : vehicleState.getAcMode();
        int fan = displayState != null ? displayState.getAcFanSpeed() : vehicleState.getAcFanSpeed();
        int dh = displayState != null ? displayState.getDriverSeatHeating() : getDriverHeat();
        int ph = displayState != null ? displayState.getPassengerSeatHeating() : getPassengerHeat();

        tvTemp.setText(acTemperature + "°C");

        buildTwoButtons(acSwitchContainer,
            "关", "开",
            !acOn, acOn,
            () -> { vehicleState.setAcOn(false); refresh(); },
            () -> { vehicleState.setAcOn(true); refresh(); });

        buildThreeButtons(acModeContainer,
            new String[]{"自动", "制冷", "制热"},
            new String[]{"auto", "cooling", "heating"},
            new boolean[]{mode.equals("auto"), mode.equals("cooling"), mode.equals("heating")},
            m -> { vehicleState.setAcMode(m); refresh(); });

        buildThreeButtons(acFanContainer,
            new String[]{"低", "中", "高"},
            new String[]{"1", "4", "7"},
            new boolean[]{fan <= 2, fan >= 3 && fan <= 5, fan >= 6},
            v -> { vehicleState.setAcFanSpeed(Integer.parseInt(v)); refresh(); });

        buildThreeButtons(driverHeatContainer,
            new String[]{"关", "低", "高"},
            new String[]{"0", "1", "3"},
            new boolean[]{dh == 0, dh == 1, dh >= 2},
            v -> { vehicleState.setSeatHeating("driver", Integer.parseInt(v)); refresh(); });

        buildThreeButtons(passengerHeatContainer,
            new String[]{"关", "低", "高"},
            new String[]{"0", "1", "3"},
            new boolean[]{ph == 0, ph == 1, ph >= 2},
            v -> { vehicleState.setSeatHeating("passenger", Integer.parseInt(v)); refresh(); });
    }
    public void highlightChangedFields(List<String> fields) {
        if (fields == null || fields.isEmpty()) return;
        if (fields.contains("acOn")) {
            VehicleControlHighlightAnimator.play(acSwitchContainer);
        }
        if (fields.contains("acTemperature")) {
            VehicleControlHighlightAnimator.play(tvTemp);
        }
        if (fields.contains("acMode")) {
            VehicleControlHighlightAnimator.play(acModeContainer);
        }
        if (fields.contains("acFanSpeed") || fields.contains("acAirflow")) {
            VehicleControlHighlightAnimator.play(acFanContainer);
        }
        if (fields.contains("seatHeating_driver")) {
            VehicleControlHighlightAnimator.play(driverHeatContainer);
        }
        if (fields.contains("seatHeating_passenger")) {
            VehicleControlHighlightAnimator.play(passengerHeatContainer);
        }
    }

    private void buildTwoButtons(LinearLayout container,
            String label0, String label1,
            boolean active0, boolean active1,
            Runnable cb0, Runnable cb1) {
        container.removeAllViews();
        container.addView(createSegmentButton(label0, active0, cb0));
        container.addView(createSegmentButton(label1, active1, cb1));
    }

    private void buildThreeButtons(LinearLayout container,
            String[] labels, String[] values, boolean[] active,
            java.util.function.Consumer<String> callback) {
        container.removeAllViews();
        for (int i = 0; i < 3; i++) {
            final String val = values[i];
            Button btn = createSegmentButton(labels[i], active[i], () -> callback.accept(val));
            container.addView(btn);
        }
    }

    private Button createSegmentButton(String text, boolean isActive, Runnable onClick) {
        Button btn = new Button(getContext(), null, 0, android.R.style.Widget_Material_Button_Borderless);
        btn.setText(text);
        btn.setTextSize(10);
        btn.setAllCaps(false);
        btn.setSingleLine(true);
        btn.setPadding(0, 0, 0, 0);
        btn.setMinWidth((int) dpToPx(44));
        btn.setMinHeight((int) dpToPx(28));
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, (int) dpToPx(28));
        lp.leftMargin = (int) dpToPx(3);
        btn.setLayoutParams(lp);

        if (isActive) {
            btn.setBackgroundResource(R.drawable.bg_toggle_active);
            btn.setTextColor(getContext().getColor(android.R.color.white));
        } else {
            btn.setBackgroundResource(R.drawable.bg_toggle_inactive);
            btn.setTextColor(getContext().getColor(R.color.text_secondary));
        }
        btn.setOnClickListener(v -> onClick.run());
        return btn;
    }

    private float dpToPx(float dp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getContext().getResources().getDisplayMetrics());
    }

    private int getDriverHeat() {
        String s = vehicleState.getSeatStatus();
        int idx = s.indexOf("主驾座椅");
        if (idx < 0) return 0;
        int hi = s.indexOf("加热:", idx);
        if (hi < 0) return 0;
        String sub = s.substring(hi + 3).trim();
        if (sub.startsWith("关闭") || sub.startsWith("0")) return 0;
        try { return Integer.parseInt(sub.substring(0, 1)); } catch (NumberFormatException e) { return 0; }
    }

    private int getPassengerHeat() {
        String s = vehicleState.getSeatStatus();
        int idx = s.indexOf("副驾座椅");
        if (idx < 0) return 0;
        int hi = s.indexOf("加热:", idx);
        if (hi < 0) return 0;
        String sub = s.substring(hi + 3).trim();
        if (sub.startsWith("关闭") || sub.startsWith("0")) return 0;
        try { return Integer.parseInt(sub.substring(0, 1)); } catch (NumberFormatException e) { return 0; }
    }
}
