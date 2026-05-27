package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.ui.common.VehicleGaugeView;

public class PowerTabView extends LinearLayout {
    private final VehicleState vehicleState;
    private VehicleGaugeView gauge;
    private TextView tvRange, tvTire;
    private static final float RANGE_RATIO = 320f / 78f; // range per 1% battery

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
                // Already applied in onProgressChanged
            }
        });

        refresh();
    }

    public void refresh() {
        gauge.animateProgress(vehicleState.getBattery());
        tvRange.setText(getContext().getString(R.string.vehicle_range_format, vehicleState.getRange()));
        tvTire.setText(getContext().getString(R.string.vehicle_tire_format, vehicleState.getTirePressure()));
    }
}
