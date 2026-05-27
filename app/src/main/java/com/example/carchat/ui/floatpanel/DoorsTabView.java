package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

public class DoorsTabView extends LinearLayout {
    private final VehicleState vehicleState;
    private LinearLayout doorContainer, windowContainer;

    private final String[] doorNames = {"主驾车门", "副驾车门", "左后车门", "右后车门"};
    private final String[] doorKeys = {"driver", "passenger", "rear_left", "rear_right"};
    private final String[] windowNames = {"主驾车窗", "副驾车窗", "左后车窗", "右后车窗"};
    private final String[] windowKeys = {"front_left", "front_right", "rear_left", "rear_right"};
    private final int[] windowPercents = {0, 10, 50, 100};
    private final String[] windowPercentLabels = {"关闭", "10%", "50%", "全开"};

    public DoorsTabView(Context context, VehicleState vehicleState) {
        super(context);
        this.vehicleState = vehicleState;
        init();
    }

    private void init() {
        inflate(getContext(), R.layout.sheet_tab_doors, this);
        setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        doorContainer = findViewById(R.id.doorContainer);
        windowContainer = findViewById(R.id.windowContainer);
        refresh();
    }

    public void refresh() {
        doorContainer.removeAllViews();
        for (int i = 0; i < 4; i++) {
            String name = doorNames[i];
            String key = doorKeys[i];
            boolean locked = vehicleState.isDoorLocked(key);

            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(HORIZONTAL);
            row.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            row.setPadding(0, 8, 0, 8);

            TextView label = new TextView(getContext());
            label.setText(name);
            label.setTextColor(getContext().getColor(R.color.text_primary));
            label.setTextSize(14);
            label.setLayoutParams(new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));

            Button unlockBtn = createToggleButton("解锁", !locked);
            Button lockBtn = createToggleButton("锁定", locked);

            int px3 = (int) dpToPx(3);
            ((LayoutParams) lockBtn.getLayoutParams()).leftMargin = px3;

            unlockBtn.setOnClickListener(v -> {
                vehicleState.setDoorLocked(key, false);
                refresh();
            });
            lockBtn.setOnClickListener(v -> {
                vehicleState.setDoorLocked(key, true);
                refresh();
            });

            row.addView(label);
            row.addView(unlockBtn);
            row.addView(lockBtn);
            doorContainer.addView(row);
        }

        windowContainer.removeAllViews();
        for (int i = 0; i < 4; i++) {
            String name = windowNames[i];
            String key = windowKeys[i];

            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(HORIZONTAL);
            row.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            row.setPadding(0, 8, 0, 8);

            TextView label = new TextView(getContext());
            label.setText(name);
            label.setTextColor(getContext().getColor(R.color.text_primary));
            label.setTextSize(13);
            label.setLayoutParams(new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
            row.addView(label);

            for (int j = 0; j < windowPercents.length; j++) {
                int percent = windowPercents[j];
                boolean isCurrent = vehicleState.getWindowText(i).contains(
                    percent >= 100 ? "全开" : percent == 0 ? "关闭" : "开启" + percent + "%");
                Button segBtn = createSegmentButton(windowPercentLabels[j], isCurrent);
                int idx = i;
                segBtn.setOnClickListener(v -> {
                    vehicleState.setWindow(key, percent > 0, percent);
                    refresh();
                });
                row.addView(segBtn);
            }
            windowContainer.addView(row);
        }
    }

    private Button createToggleButton(String text, boolean isActive) {
        Button btn = new Button(getContext(), null, 0, android.R.style.Widget_Material_Button_Borderless);
        btn.setText(text);
        btn.setTextSize(11);
        btn.setAllCaps(false);
        btn.setSingleLine(true);
        btn.setStateListAnimator(null);
        btn.setPadding(0, 0, 0, 0);
        btn.setMinWidth((int) dpToPx(48));
        btn.setMinHeight((int) dpToPx(28));
        btn.setLayoutParams(new LayoutParams(LayoutParams.WRAP_CONTENT, (int) dpToPx(28)));

        if (isActive) {
            btn.setBackgroundResource(R.drawable.bg_toggle_active);
            btn.setTextColor(getContext().getColor(android.R.color.white));
        } else {
            btn.setBackgroundResource(R.drawable.bg_toggle_inactive);
            btn.setTextColor(getContext().getColor(R.color.text_secondary));
        }
        return btn;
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

    private float dpToPx(float dp) {
        return dp * getContext().getResources().getDisplayMetrics().density;
    }
}
