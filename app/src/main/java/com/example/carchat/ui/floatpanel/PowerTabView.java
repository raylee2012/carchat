package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.ui.common.VehicleGaugeView;

import java.util.List;

public class PowerTabView extends LinearLayout {
    private final VehicleState vehicleState;
    private VehicleGaugeView gauge;
    private TextView tvRange, tvTire;
    private LinearLayout ecoModeContainer;
    private static final float RANGE_RATIO = 320f / 78f;

    public PowerTabView(Context context, VehicleState vehicleState) {
        super(context);
        this.vehicleState = vehicleState;
        init();
    }

    private void init() {
        inflate(getContext(), R.layout.sheet_tab_power, this);
        setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        gauge = findViewById(R.id.gaugeBatteryLarge);
        tvRange = findViewById(R.id.tvRangeLarge);
        tvTire = findViewById(R.id.tvTireLarge);

        ecoModeContainer = findViewById(R.id.ecoModeContainer);
        buildEcoButtons();

        gauge.setColors(
            getContext().getColor(R.color.error),
            getContext().getColor(R.color.warning),
            getContext().getColor(R.color.success)
        );

        gauge.setOnProgressChangeListener(new VehicleGaugeView.OnProgressChangeListener() {
            @Override
            public void onProgressChanged(int progress) {
                vehicleState.setBattery(progress);
                int range = Math.round(progress * RANGE_RATIO);
                vehicleState.setRange(range);
            }

            @Override
            public void onProgressConfirmed(int progress) {
            }
        });

        refresh();
    }

    private void buildEcoButtons() {
        buildEcoButtons(vehicleState.isEcoMode());
    }

    private void buildEcoButtons(boolean eco) {
        ecoModeContainer.removeAllViews();
        Button btnEco = createSegmentButton("ECO", eco);
        Button btnNormal = createSegmentButton("标准", !eco);
        btnEco.setOnClickListener(v -> { vehicleState.setEcoMode(true); buildEcoButtons(); });
        btnNormal.setOnClickListener(v -> { vehicleState.setEcoMode(false); buildEcoButtons(); });
        ecoModeContainer.addView(btnEco);
        ecoModeContainer.addView(btnNormal);
    }

    private Button createSegmentButton(String text, boolean isActive) {
        Button btn = new Button(getContext(), null, 0, android.R.style.Widget_Material_Button_Borderless);
        btn.setText(text);
        btn.setTextSize(10);
        btn.setAllCaps(false);
        btn.setSingleLine(true);
        btn.setStateListAnimator(null);
        btn.setPadding(0, 0, 0, 0);
        btn.setMinWidth((int) dpToPx(36));
        btn.setMinHeight((int) dpToPx(24));
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, (int) dpToPx(24));
        lp.leftMargin = (int) dpToPx(3);
        btn.setLayoutParams(lp);
        if (isActive) {
            btn.setBackgroundResource(R.drawable.bg_toggle_active);
            btn.setTextColor(getContext().getColor(android.R.color.white));
        } else {
            btn.setBackgroundResource(R.drawable.bg_toggle_inactive);
            btn.setTextColor(getContext().getColor(R.color.text_primary));
        }
        return btn;
    }

    private float dpToPx(float dp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getContext().getResources().getDisplayMetrics());
    }

    public void refresh() {
        refresh(null);
    }

    public void refresh(VehicleControlDisplayState displayState) {
        int battery = displayState != null ? displayState.getBattery() : vehicleState.getBattery();
        int range = displayState != null ? displayState.getRange() : vehicleState.getRange();
        String tirePressure = displayState != null ? displayState.getTirePressure() : vehicleState.getTirePressure();
        boolean eco = displayState != null ? displayState.isEcoMode() : vehicleState.isEcoMode();

        gauge.animateProgress(battery);
        tvRange.setText(getContext().getString(R.string.vehicle_range_format, range));
        tvTire.setText(getContext().getString(R.string.vehicle_tire_format, tirePressure));
        buildEcoButtons(eco);
    }

    public void highlightChangedFields(List<String> fields) {
        if (fields == null || fields.isEmpty()) return;
        if (fields.contains("battery")) {
            VehicleControlHighlightAnimator.play(gauge);
        }
        if (fields.contains("range")) {
            VehicleControlHighlightAnimator.play(tvRange);
        }
        if (fields.contains("tirePressure")) {
            VehicleControlHighlightAnimator.play(tvTire);
        }
        if (fields.contains("ecoMode")) {
            VehicleControlHighlightAnimator.play(ecoModeContainer);
        }
    }
}
