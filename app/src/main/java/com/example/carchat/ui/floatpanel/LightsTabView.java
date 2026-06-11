package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

public class LightsTabView extends LinearLayout {
    private final VehicleState vehicleState;
    private LinearLayout ambientColorContainer;
    private LinearLayout ambientModeContainer;

    public LightsTabView(Context context, VehicleState vehicleState) {
        super(context);
        this.vehicleState = vehicleState;
        init();
    }

    private void init() {
        inflate(getContext(), R.layout.sheet_tab_lights, this);
        setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        ambientColorContainer = findViewById(R.id.ambientColorContainer);
        ambientModeContainer = findViewById(R.id.ambientModeContainer);
        refresh();
    }

    public void refresh() {
        // ===== 氛围灯颜色 =====
        ambientColorContainer.removeAllViews();
        String[] colors = {"off", "red", "blue"};
        String[] colorLabels = {"关闭", "红", "蓝"};
        String curColor = vehicleState.getAmbientColor();

        for (int i = 0; i < colors.length; i++) {
            String c = colors[i];
            String l = colorLabels[i];
            Button btn = createSegmentButton(l, c.equals(curColor));
            final String fColor = c;
            btn.setOnClickListener(v -> {
                vehicleState.setAmbientColor(fColor);
                refresh();
            });
            ambientColorContainer.addView(btn);
        }

        // ===== 氛围灯模式 =====
        ambientModeContainer.removeAllViews();
        String curMode = vehicleState.getAmbientMode();
        String[] modes = {"static", "breathing", "gradient"};
        String[] modeLabels = {"静态", "呼吸", "渐变"};

        for (int i = 0; i < modes.length; i++) {
            String m = modes[i];
            String ml = modeLabels[i];
            Button btn = createSegmentButton(ml, m.equals(curMode));
            final String fMode = m;
            btn.setOnClickListener(v -> {
                vehicleState.setAmbientMode(fMode);
                refresh();
            });
            ambientModeContainer.addView(btn);
        }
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
