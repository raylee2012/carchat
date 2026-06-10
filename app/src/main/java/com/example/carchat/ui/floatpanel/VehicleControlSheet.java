package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

public class VehicleControlSheet {

    private final Context context;
    private final VehicleState vehicleState;
    private View sheetView;
    private LinearLayout sectionsContainer;
    private PowerTabView powerView;
    private ComfortTabView comfortView;
    private LightsTabView lightsView;
    private VehicleState.OnStateChangeListener stateListener;
    private Runnable dismissListener;

    public VehicleControlSheet(Context context, VehicleState vehicleState) {
        this.context = context;
        this.vehicleState = vehicleState;
    }

    public void setOnDismissListener(Runnable listener) {
        this.dismissListener = listener;
    }

    public View createView() {
        android.view.ContextThemeWrapper themedCtx = new android.view.ContextThemeWrapper(context, R.style.Theme_CarChat);
        sheetView = LayoutInflater.from(themedCtx)
            .inflate(R.layout.sheet_vehicle_control, null);

        ImageButton btnClose = sheetView.findViewById(R.id.btnCloseSheet);
        btnClose.setOnClickListener(v -> {
            if (dismissListener != null) dismissListener.run();
        });

        sectionsContainer = sheetView.findViewById(R.id.sectionsContainer);

        addSectionTitle(sectionsContainer, "动力");
        powerView = new PowerTabView(themedCtx, vehicleState);
        sectionsContainer.addView(powerView);

        addDivider(sectionsContainer);

        addSectionTitle(sectionsContainer, "舒适");
        comfortView = new ComfortTabView(themedCtx, vehicleState);
        sectionsContainer.addView(comfortView);

        addDivider(sectionsContainer);

        addSectionTitle(sectionsContainer, "灯光");
        lightsView = new LightsTabView(themedCtx, vehicleState);
        sectionsContainer.addView(lightsView);

        return sheetView;
    }

    private void addSectionTitle(LinearLayout parent, String title) {
        TextView tv = new TextView(context);
        tv.setText(title);
        tv.setTextColor(context.getColor(R.color.text_primary));
        tv.setTextSize(16);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = (int) dpToPx(8);
        tv.setLayoutParams(lp);
        parent.addView(tv);
    }

    private void addDivider(LinearLayout parent) {
        View divider = new View(context);
        divider.setBackgroundColor(context.getColor(R.color.divider));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 1);
        lp.topMargin = (int) dpToPx(12);
        lp.bottomMargin = (int) dpToPx(12);
        divider.setLayoutParams(lp);
        parent.addView(divider);
    }

    public void attach() {
        stateListener = () -> {
            if (powerView != null) powerView.refresh();
            if (comfortView != null) comfortView.refresh();
            if (lightsView != null) lightsView.refresh();
        };
        vehicleState.addOnStateChangeListener(stateListener);
    }

    public void detach() {
        if (stateListener != null) {
            vehicleState.removeOnStateChangeListener(stateListener);
        }
    }

    private float dpToPx(float dp) {
        return dp * context.getResources().getDisplayMetrics().density;
    }
}
