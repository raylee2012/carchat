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

    private void refresh() {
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

            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(HORIZONTAL);
            row.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            row.setPadding(0, 8, 0, 8);

            TextView label = new TextView(getContext());
            label.setText(name);
            label.setTextColor(getContext().getColor(R.color.text_primary));
            label.setTextSize(14);
            label.setLayoutParams(new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));

            TextView status = new TextView(getContext());
            status.setText(vehicleState.getWindowText(i));
            status.setTextColor(getContext().getColor(R.color.primary));
            status.setTextSize(14);

            row.addView(label);
            row.addView(status);
            windowContainer.addView(row);
        }
    }

    private Button createToggleButton(String text, boolean isActive) {
        Button btn = new Button(getContext());
        btn.setText(text);
        btn.setTextSize(12);
        int px8 = (int) (8 * getContext().getResources().getDisplayMetrics().density);
        btn.setPadding(px8, 0, px8, 0);
        btn.setLayoutParams(new LayoutParams(LayoutParams.WRAP_CONTENT, (int) dpToPx(32)));

        if (isActive) {
            btn.setBackgroundColor(getContext().getColor(R.color.primary));
            btn.setTextColor(getContext().getColor(android.R.color.white));
        } else {
            btn.setBackgroundResource(R.drawable.bg_input);
            btn.setTextColor(getContext().getColor(R.color.text_secondary));
        }
        return btn;
    }

    private float dpToPx(float dp) {
        return dp * getContext().getResources().getDisplayMetrics().density;
    }
}
