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

    private String[] doorNames;
    private final String[] doorKeys = {"driver", "passenger", "rear_left", "rear_right"};
    private String[] windowNames;
    private final String[] windowKeys = {"front_left", "front_right", "rear_left", "rear_right"};
    private final int[] windowPercents = {0, 10, 50, 100};
    private String[] windowPercentLabels;

    public DoorsTabView(Context context, VehicleState vehicleState) {
        super(context);
        this.vehicleState = vehicleState;
        init();
    }

    private void init() {
        doorNames = new String[]{
            getContext().getString(R.string.door_driver),
            getContext().getString(R.string.door_passenger),
            getContext().getString(R.string.door_rear_left),
            getContext().getString(R.string.door_rear_right)
        };
        windowNames = new String[]{
            getContext().getString(R.string.window_driver),
            getContext().getString(R.string.window_passenger),
            getContext().getString(R.string.window_rear_left),
            getContext().getString(R.string.window_rear_right)
        };
        windowPercentLabels = new String[]{
            getContext().getString(R.string.window_closed),
            "10%", "50%",
            getContext().getString(R.string.window_full_open)
        };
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

            Button unlockBtn = createToggleButton(getContext().getString(R.string.door_unlock), !locked);
            Button lockBtn = createToggleButton(getContext().getString(R.string.door_lock), locked);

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
                    percent >= 100 ? getContext().getString(R.string.window_full_open)
                    : percent == 0 ? getContext().getString(R.string.window_closed)
                    : getContext().getString(R.string.window_open_percent, percent));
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
