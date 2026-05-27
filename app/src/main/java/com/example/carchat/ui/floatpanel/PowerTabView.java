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
            getContext().getColor(android.R.color.holo_orange_light),
            getContext().getColor(android.R.color.holo_green_light)
        );

        refresh();
    }

    public void refresh() {
        gauge.animateProgress(vehicleState.getBattery());
        tvRange.setText("续航 " + vehicleState.getRange() + "km");
        tvTire.setText("胎压 " + vehicleState.getTirePressure());
    }
}
