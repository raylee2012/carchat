package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.util.TypedValue;
import android.widget.Button;
import android.widget.LinearLayout;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

import java.util.List;

public class LightsTabView extends LinearLayout {
    private final VehicleState vehicleState;
    private LinearLayout ceilingScreenContainer, soundEffectContainer;
    private LinearLayout ambientColorContainer, ambientModeContainer;

    public LightsTabView(Context context, VehicleState vehicleState) {
        super(context);
        this.vehicleState = vehicleState;
        init();
    }

    private void init() {
        inflate(getContext(), R.layout.sheet_tab_lights, this);
        setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        ceilingScreenContainer = findViewById(R.id.ceilingScreenContainer);
        soundEffectContainer = findViewById(R.id.soundEffectContainer);
        ambientColorContainer = findViewById(R.id.ambientColorContainer);
        ambientModeContainer = findViewById(R.id.ambientModeContainer);

        refresh();
    }

    public void refresh() {
        refresh(null);
    }

    public void refresh(VehicleControlDisplayState displayState) {
        boolean ceilingScreenOn = displayState != null ? displayState.isCeilingScreenOn() : vehicleState.isCeilingScreenOn();
        String sfx = displayState != null ? displayState.getSoundEffect() : vehicleState.getSoundEffect();
        String curColor = displayState != null ? displayState.getAmbientColor() : vehicleState.getAmbientColor();
        String curMode = displayState != null ? displayState.getAmbientMode() : vehicleState.getAmbientMode();

        buildTwoButtons(ceilingScreenContainer,
            "关", "开",
            !ceilingScreenOn, ceilingScreenOn,
            () -> { vehicleState.setCeilingScreenOn(false); refresh(); },
            () -> { vehicleState.setCeilingScreenOn(true); refresh(); });

        buildThreeButtons(soundEffectContainer,
            new String[]{"关闭", "白噪音", "海浪"},
            new String[]{"off", "white_noise", "ocean"},
            new boolean[]{sfx.equals("off"), sfx.equals("white_noise"), sfx.equals("ocean")},
            v -> { vehicleState.setSoundEffect(v); refresh(); });

        String[] colors = {"off", "red", "blue"};
        String[] colorLabels = {"关闭", "红", "蓝"};
        buildThreeButtons(ambientColorContainer,
            colorLabels, colors,
            new boolean[]{curColor.equals("off"), curColor.equals("red"), curColor.equals("blue")},
            v -> { vehicleState.setAmbientColor(v); refresh(); });

        String[] modes = {"static", "breathing", "gradient"};
        String[] modeLabels = {"静态", "呼吸", "渐变"};
        buildThreeButtons(ambientModeContainer,
            modeLabels, modes,
            new boolean[]{curMode.equals("static"), curMode.equals("breathing"), curMode.equals("gradient")},
            v -> { vehicleState.setAmbientMode(v); refresh(); });
    }
    public void highlightChangedFields(List<String> fields) {
        if (fields == null || fields.isEmpty()) return;
        if (fields.contains("ceilingScreenOn")) {
            VehicleControlHighlightAnimator.play(ceilingScreenContainer);
        }
        if (fields.contains("soundEffect")) {
            VehicleControlHighlightAnimator.play(soundEffectContainer);
        }
        if (fields.contains("ambientColor")) {
            VehicleControlHighlightAnimator.play(ambientColorContainer);
        }
        if (fields.contains("ambientMode")) {
            VehicleControlHighlightAnimator.play(ambientModeContainer);
        }
    }

    private void buildTwoButtons(LinearLayout container,
            String label0, String label1,
            boolean active0, boolean active1,
            Runnable cb0, Runnable cb1) {
        container.removeAllViews();
        container.addView(createSegmentButton(label0, active0, cb0));
        container.addView(createSegmentButton(label1, active1, cb1));
    }

    private void buildThreeButtons(LinearLayout container,
            String[] labels, String[] values, boolean[] active,
            java.util.function.Consumer<String> callback) {
        container.removeAllViews();
        for (int i = 0; i < labels.length; i++) {
            final String val = values[i];
            Button btn = createSegmentButton(labels[i], active[i], () -> callback.accept(val));
            container.addView(btn);
        }
    }

    private Button createSegmentButton(String text, boolean isActive, Runnable onClick) {
        Button btn = new Button(getContext(), null, 0, android.R.style.Widget_Material_Button_Borderless);
        btn.setText(text);
        btn.setTextSize(10);
        btn.setAllCaps(false);
        btn.setSingleLine(true);
        btn.setPadding(0, 0, 0, 0);
        btn.setMinWidth((int) dpToPx(44));
        btn.setMinHeight((int) dpToPx(28));
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, (int) dpToPx(28));
        lp.leftMargin = (int) dpToPx(3);
        btn.setLayoutParams(lp);
        if (isActive) {
            btn.setBackgroundResource(R.drawable.bg_toggle_active);
            btn.setTextColor(getContext().getColor(android.R.color.white));
        } else {
            btn.setBackgroundResource(R.drawable.bg_toggle_inactive);
            btn.setTextColor(getContext().getColor(R.color.text_secondary));
        }
        btn.setOnClickListener(v -> onClick.run());
        return btn;
    }

    private float dpToPx(float dp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getContext().getResources().getDisplayMetrics());
    }
}