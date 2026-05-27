package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

public class LightsTabView extends LinearLayout {
    private final VehicleState vehicleState;
    private LinearLayout container;

    private final String[][] lights = {
        {"low_beam", "近光灯"},
        {"high_beam", "远光灯"},
        {"fog", "雾灯"},
        {"position_lamp", "示宽灯"},
        {"interior", "车内灯"},
        {"hazard", "双闪"}
    };

    public LightsTabView(Context context, VehicleState vehicleState) {
        super(context);
        this.vehicleState = vehicleState;
        init();
    }

    private void init() {
        inflate(getContext(), R.layout.sheet_tab_lights, this);
        setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        container = findViewById(R.id.lightsContainer);
        refresh();
    }

    public void refresh() {
        container.removeAllViews();
        for (String[] light : lights) {
            String key = light[0];
            String name = light[1];
            boolean isOn = getLightState(key);

            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(HORIZONTAL);
            row.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            row.setPadding(0, 8, 0, 8);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);

            TextView label = new TextView(getContext());
            label.setText(name);
            label.setTextColor(getContext().getColor(R.color.text_primary));
            label.setTextSize(14);
            label.setLayoutParams(new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));

            Button offBtn = createLightButton("关闭", !isOn);
            Button onBtn = createLightButton("开启", isOn);

            offBtn.setOnClickListener(v -> {
                vehicleState.setLight(key, false);
                refresh();
            });
            onBtn.setOnClickListener(v -> {
                vehicleState.setLight(key, true);
                refresh();
            });

            row.addView(label);
            row.addView(offBtn);
            row.addView(onBtn);
            container.addView(row);
        }
    }

    private boolean getLightState(String key) {
        return vehicleState.isLightOn(key);
    }

    private Button createLightButton(String text, boolean isActive) {
        Button btn = new Button(getContext(), null, 0, android.R.style.Widget_Material_Button_Borderless);
        btn.setText(text);
        btn.setTextSize(12);
        btn.setAllCaps(false);
        btn.setSingleLine(true);
        btn.setStateListAnimator(null);
        btn.setPadding(0, 0, 0, 0);
        btn.setMinWidth((int) dpToPx(56));
        btn.setMinHeight((int) dpToPx(32));
        btn.setLayoutParams(new LayoutParams(LayoutParams.WRAP_CONTENT, (int) dpToPx(32)));

        if (isActive) {
            btn.setBackgroundResource(R.drawable.bg_toggle_active);
            btn.setTextColor(getContext().getColor(android.R.color.white));
        } else {
            btn.setBackgroundResource(R.drawable.bg_toggle_inactive);
            btn.setTextColor(getContext().getColor(R.color.text_secondary));
        }
        return btn;
    }

    private float dpToPx(float dp) {
        return dp * getContext().getResources().getDisplayMetrics().density;
    }
}
