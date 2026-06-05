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
    private LinearLayout ambientContainer;

    private final String[] lightKeys = {
        "low_beam", "high_beam", "fog", "position_lamp", "interior", "hazard"
    };

    private String getLightDisplayName(String key) {
        int resId;
        switch (key) {
            case "low_beam": resId = R.string.light_low_beam; break;
            case "high_beam": resId = R.string.light_high_beam; break;
            case "fog": resId = R.string.light_fog; break;
            case "position_lamp": resId = R.string.light_position_lamp; break;
            case "interior": resId = R.string.light_interior; break;
            case "hazard": resId = R.string.light_hazard; break;
            default: resId = R.string.light_low_beam; break;
        }
        return getContext().getString(resId);
    }

    public LightsTabView(Context context, VehicleState vehicleState) {
        super(context);
        this.vehicleState = vehicleState;
        init();
    }

    private void init() {
        inflate(getContext(), R.layout.sheet_tab_lights, this);
        setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        container = findViewById(R.id.lightsContainer);
        ambientContainer = findViewById(R.id.ambientContainer);
        refresh();
    }

    public void refresh() {
        container.removeAllViews();
        for (String key : lightKeys) {
            String name = getLightDisplayName(key);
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

            Button offBtn = createLightButton(getContext().getString(R.string.light_off), !isOn);
            Button onBtn = createLightButton(getContext().getString(R.string.light_on), isOn);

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

        // ===== 氛围灯 =====
        ambientContainer.removeAllViews();
        String[] colors = {"off", "red", "blue", "green", "purple", "yellow", "white"};
        String[] colorLabels = {"关闭", "红", "蓝", "绿", "紫", "黄", "白"};
        String curColor = vehicleState.getAmbientColor();

        // 颜色行
        LinearLayout colorRow = new LinearLayout(getContext());
        colorRow.setOrientation(LinearLayout.HORIZONTAL);
        colorRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        colorRow.setPadding(0, (int) dpToPx(6), 0, (int) dpToPx(6));

        TextView colorLabel = new TextView(getContext());
        colorLabel.setText("颜色");
        colorLabel.setTextColor(getContext().getColor(R.color.text_primary));
        colorLabel.setTextSize(14);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        colorLabel.setLayoutParams(clp);
        colorRow.addView(colorLabel);

        for (int i = 0; i < colors.length; i++) {
            String c = colors[i];
            String l = colorLabels[i];
            Button btn = createSegmentButton(l, c.equals(curColor));
            final String fColor = c;
            btn.setOnClickListener(v -> {
                vehicleState.setAmbientColor(fColor);
                refresh();
            });
            colorRow.addView(btn);
        }
        ambientContainer.addView(colorRow);

        // 模式行
        String curMode = vehicleState.getAmbientMode();
        String[] modes = {"static", "breathing", "gradient"};
        String[] modeLabels = {"静态", "呼吸", "渐变"};
        LinearLayout modeRow = new LinearLayout(getContext());
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        modeRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        modeRow.setPadding(0, (int) dpToPx(6), 0, (int) dpToPx(6));

        TextView modeLabel = new TextView(getContext());
        modeLabel.setText("模式");
        modeLabel.setTextColor(getContext().getColor(R.color.text_primary));
        modeLabel.setTextSize(14);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        modeLabel.setLayoutParams(mlp);
        modeRow.addView(modeLabel);

        for (int i = 0; i < modes.length; i++) {
            String m = modes[i];
            String ml = modeLabels[i];
            Button btn = createSegmentButton(ml, m.equals(curMode));
            final String fMode = m;
            btn.setOnClickListener(v -> {
                vehicleState.setAmbientMode(fMode);
                refresh();
            });
            modeRow.addView(btn);
        }
        ambientContainer.addView(modeRow);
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
            btn.setTextColor(getContext().getColor(R.color.text_secondary));
        }
        return btn;
    }
}
