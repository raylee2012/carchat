package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class ComfortTabView extends LinearLayout {
    private final VehicleState vehicleState;
    private SwitchMaterial switchAc;
    private TextView tvTemp, tvFan;
    private Spinner spinnerMode;

    public ComfortTabView(Context context, VehicleState vehicleState) {
        super(context);
        this.vehicleState = vehicleState;
        init();
    }

    private void init() {
        inflate(getContext(), R.layout.sheet_tab_comfort, this);
        setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        switchAc = findViewById(R.id.switchAc);
        tvTemp = findViewById(R.id.tvTemp);
        tvFan = findViewById(R.id.tvFan);
        spinnerMode = findViewById(R.id.spinnerAcMode);
        Button btnTempDown = findViewById(R.id.btnTempDown);
        Button btnTempUp = findViewById(R.id.btnTempUp);
        Button btnFanDown = findViewById(R.id.btnFanDown);
        Button btnFanUp = findViewById(R.id.btnFanUp);

        String[] modes = {"auto", "cooling", "heating", "ventilation"};
        String[] modeLabels = {
            getContext().getString(R.string.ac_mode_auto),
            getContext().getString(R.string.ac_mode_cooling),
            getContext().getString(R.string.ac_mode_heating),
            getContext().getString(R.string.ac_mode_ventilation)
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(),
            android.R.layout.simple_spinner_item, modeLabels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMode.setAdapter(adapter);

        spinnerMode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, android.view.View view, int position, long id) {
                vehicleState.setAcMode(modes[position]);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        switchAc.setOnCheckedChangeListener((buttonView, isChecked) -> {
            vehicleState.setAcOn(isChecked);
        });

        btnTempDown.setOnClickListener(v -> {
            int t = vehicleState.getAcTemperature();
            if (t > 16) vehicleState.setAcTemperature(t - 1);
        });
        btnTempUp.setOnClickListener(v -> {
            int t = vehicleState.getAcTemperature();
            if (t < 30) vehicleState.setAcTemperature(t + 1);
        });
        btnFanDown.setOnClickListener(v -> {
            int f = vehicleState.getAcFanSpeed();
            if (f > 1) vehicleState.setAcFanSpeed(f - 1);
        });
        btnFanUp.setOnClickListener(v -> {
            int f = vehicleState.getAcFanSpeed();
            if (f < 7) vehicleState.setAcFanSpeed(f + 1);
        });

        refresh();
    }

    public void refresh() {
        switchAc.setChecked(vehicleState.isAcOn());
        tvTemp.setText(vehicleState.getAcTemperature() + "°C");
        tvFan.setText(String.valueOf(vehicleState.getAcFanSpeed()));

        String mode = vehicleState.getAcMode();
        int modePos = 0;
        switch (mode) {
            case "cooling": modePos = 1; break;
            case "heating": modePos = 2; break;
            case "ventilation": modePos = 3; break;
        }
        spinnerMode.setSelection(modePos);
    }
}
