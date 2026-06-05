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

    private Spinner spinnerDriverPosition, spinnerPassengerPosition, spinnerSoundEffect;
    private TextView tvDriverHeat, tvPassengerHeat, tvRearSeats;
    private SwitchMaterial switchCeilingScreen;
    private String[] seatPositions = {"标准", "前移", "后移", "躺平"};
    private String[] soundLabels = {"关闭", "白噪音", "雨声", "海浪", "溪流", "鸟鸣"};
    private String[] soundKeys = {"off", "white_noise", "rain", "ocean", "stream", "birdsong"};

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

        // 座椅 - 主驾位置
        spinnerDriverPosition = findViewById(R.id.spinnerDriverPosition);
        spinnerDriverPosition.setAdapter(new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, seatPositions));
        spinnerDriverPosition.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, android.view.View v, int pos, long id) {
                vehicleState.setSeatPosition("driver", seatPositions[pos]);
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        // 主驾加热
        tvDriverHeat = findViewById(R.id.tvDriverHeat);
        findViewById(R.id.btnDriverHeatDown).setOnClickListener(v -> { int h = Math.max(0, getDriverHeat() - 1); vehicleState.setSeatHeating("driver", h); refresh(); });
        findViewById(R.id.btnDriverHeatUp).setOnClickListener(v -> { int h = Math.min(3, getDriverHeat() + 1); vehicleState.setSeatHeating("driver", h); refresh(); });

        // 副驾位置
        spinnerPassengerPosition = findViewById(R.id.spinnerPassengerPosition);
        spinnerPassengerPosition.setAdapter(new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, seatPositions));
        spinnerPassengerPosition.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, android.view.View v, int pos, long id) {
                vehicleState.setSeatPosition("passenger", seatPositions[pos]);
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        // 副驾加热
        tvPassengerHeat = findViewById(R.id.tvPassengerHeat);
        findViewById(R.id.btnPassengerHeatDown).setOnClickListener(v -> { int h = Math.max(0, getPassengerHeat() - 1); vehicleState.setSeatHeating("passenger", h); refresh(); });
        findViewById(R.id.btnPassengerHeatUp).setOnClickListener(v -> { int h = Math.min(3, getPassengerHeat() + 1); vehicleState.setSeatHeating("passenger", h); refresh(); });

        // 后排
        tvRearSeats = findViewById(R.id.tvRearSeats);

        // 吸顶屏
        switchCeilingScreen = findViewById(R.id.switchCeilingScreen);
        switchCeilingScreen.setOnCheckedChangeListener((btn, on) -> { vehicleState.setCeilingScreenOn(on); });

        // 音效
        spinnerSoundEffect = findViewById(R.id.spinnerSoundEffect);
        spinnerSoundEffect.setAdapter(new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, soundLabels));
        spinnerSoundEffect.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, android.view.View v, int pos, long id) {
                vehicleState.setSoundEffect(soundKeys[pos]);
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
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

        // 座椅
        String seatStatus = vehicleState.getSeatStatus();
        if (seatStatus.contains("主驾座椅: 位置躺平")) spinnerDriverPosition.setSelection(3);
        else if (seatStatus.contains("主驾座椅: 位置前移")) spinnerDriverPosition.setSelection(1);
        else if (seatStatus.contains("主驾座椅: 位置后移")) spinnerDriverPosition.setSelection(2);
        else spinnerDriverPosition.setSelection(0);
        tvDriverHeat.setText(String.valueOf(getDriverHeat()));

        if (seatStatus.contains("副驾座椅: 位置躺平")) spinnerPassengerPosition.setSelection(3);
        else if (seatStatus.contains("副驾座椅: 位置前移")) spinnerPassengerPosition.setSelection(1);
        else if (seatStatus.contains("副驾座椅: 位置后移")) spinnerPassengerPosition.setSelection(2);
        else spinnerPassengerPosition.setSelection(0);
        tvPassengerHeat.setText(String.valueOf(getPassengerHeat()));

        tvRearSeats.setText(seatStatus.contains("左后:")
            ? seatStatus.substring(seatStatus.indexOf("左后:"))
            : "左后: 标准, 右后: 标准");

        // 吸顶屏
        switchCeilingScreen.setChecked(vehicleState.isCeilingScreenOn());

        // 音效
        String sfx = vehicleState.getSoundEffect();
        for (int i = 0; i < soundKeys.length; i++) {
            if (soundKeys[i].equals(sfx)) { spinnerSoundEffect.setSelection(i); break; }
        }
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
