package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

public class DoorsTabView extends LinearLayout {
    private final VehicleState vehicleState;
    private LinearLayout doorContainer, windowContainer, wiperContainer, mirrorContainer;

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
        wiperContainer = findViewById(R.id.wiperContainer);
        mirrorContainer = findViewById(R.id.mirrorContainer);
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

        // ===== 雨刷 =====
        wiperContainer.removeAllViews();
        String[] wiperLabels = {"前雨刷", "后雨刷"};
        String[] wiperKeys = {"front", "rear"};
        String[] wiperModeLabels = {"关闭", "低速", "高速", "自动"};
        String[] wiperModeKeys = {"off", "low", "high", "auto"};
        for (int i = 0; i < 2; i++) {
            String curWiperText = i == 0 ? vehicleState.getWiperText(0) : vehicleState.getWiperText(1);
            String curMode = null;
            if (curWiperText.contains("关闭")) curMode = "关闭";
            else if (curWiperText.contains("低速")) curMode = "低速";
            else if (curWiperText.contains("高速")) curMode = "高速";
            else if (curWiperText.contains("自动")) curMode = "自动";
            else curMode = "关闭";

            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, (int) dpToPx(6), 0, (int) dpToPx(6));

            TextView label = new TextView(getContext());
            label.setText(wiperLabels[i]);
            label.setTextColor(getContext().getColor(com.example.carchat.R.color.text_primary));
            label.setTextSize(14);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            label.setLayoutParams(lp);
            row.addView(label);

            for (int j = 0; j < 4; j++) {
                String modeLabel = wiperModeLabels[j];
                String modeKey = wiperModeKeys[j];
                boolean active = modeLabel.equals(curMode);
                Button btn = createSegmentButton(modeLabel, active);
                final int p = i;
                final String mk = modeKey;
                btn.setOnClickListener(v -> {
                    vehicleState.setWiper(wiperKeys[p], mk);
                    refresh();
                });
                row.addView(btn);
            }
            wiperContainer.addView(row);
        }

        // ===== 后视镜 =====
        mirrorContainer.removeAllViews();
        String[] mirrorLabels = {"左后视镜", "右后视镜"};
        String[] mirrorSides = {"left", "right"};
        for (int i = 0; i < 2; i++) {
            final int idx = i;

            // 折叠行
            boolean folded = vehicleState.getMirrorText(i).contains("折叠");
            LinearLayout foldRow = new LinearLayout(getContext());
            foldRow.setOrientation(LinearLayout.HORIZONTAL);
            foldRow.setGravity(Gravity.CENTER_VERTICAL);
            foldRow.setPadding(0, (int) dpToPx(6), 0, (int) dpToPx(6));
            TextView foldLabel = new TextView(getContext());
            foldLabel.setText(mirrorLabels[i] + " 折叠");
            foldLabel.setTextColor(getContext().getColor(com.example.carchat.R.color.text_primary));
            foldLabel.setTextSize(14);
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            foldLabel.setLayoutParams(flp);
            foldRow.addView(foldLabel);
            Button foldOn = createToggleButton("折叠", folded);
            Button foldOff = createToggleButton("正常", !folded);
            foldOn.setOnClickListener(v -> { vehicleState.setMirrorFold(mirrorSides[idx], true); refresh(); });
            foldOff.setOnClickListener(v -> { vehicleState.setMirrorFold(mirrorSides[idx], false); refresh(); });
            foldRow.addView(foldOn);
            foldRow.addView(foldOff);
            mirrorContainer.addView(foldRow);

            // 加热行
            String mirrorStatus = vehicleState.getMirrorStatus();
            boolean heating = i == 0
                ? mirrorStatus.split(";")[0].contains("加热开启")
                : mirrorStatus.split(";")[1].contains("加热开启");
            LinearLayout heatRow = new LinearLayout(getContext());
            heatRow.setOrientation(LinearLayout.HORIZONTAL);
            heatRow.setGravity(Gravity.CENTER_VERTICAL);
            heatRow.setPadding(0, (int) dpToPx(6), 0, (int) dpToPx(6));
            TextView heatLabel = new TextView(getContext());
            heatLabel.setText(mirrorLabels[i] + " 加热");
            heatLabel.setTextColor(getContext().getColor(com.example.carchat.R.color.text_primary));
            heatLabel.setTextSize(14);
            LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            heatLabel.setLayoutParams(hlp);
            heatRow.addView(heatLabel);
            Button heatOn = createToggleButton("开启", heating);
            Button heatOff = createToggleButton("关闭", !heating);
            heatOn.setOnClickListener(v -> { vehicleState.setMirrorHeating(mirrorSides[idx], true); refresh(); });
            heatOff.setOnClickListener(v -> { vehicleState.setMirrorHeating(mirrorSides[idx], false); refresh(); });
            heatRow.addView(heatOn);
            heatRow.addView(heatOff);
            mirrorContainer.addView(heatRow);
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
