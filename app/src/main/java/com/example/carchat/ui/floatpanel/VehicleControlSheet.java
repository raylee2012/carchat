package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;
import com.google.android.material.tabs.TabLayout;

import java.util.HashMap;
import java.util.Map;

public class VehicleControlSheet {

    private final Context context;
    private final VehicleState vehicleState;
    private View sheetView;
    private final Map<Integer, View> tabViews = new HashMap<>();
    private VehicleState.OnStateChangeListener stateListener;
    private FrameLayout contentContainer;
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

        TabLayout tabLayout = sheetView.findViewById(R.id.tabLayout);
        contentContainer = sheetView.findViewById(R.id.sheetContentContainer);

        tabViews.clear();
        tabViews.put(0, new PowerTabView(themedCtx, vehicleState));
        tabViews.put(1, new DoorsTabView(themedCtx, vehicleState));
        tabViews.put(2, new ComfortTabView(themedCtx, vehicleState));
        tabViews.put(3, new LightsTabView(themedCtx, vehicleState));

        tabLayout.addTab(tabLayout.newTab().setText(context.getString(R.string.tab_power)));
        tabLayout.addTab(tabLayout.newTab().setText(context.getString(R.string.tab_doors)));
        tabLayout.addTab(tabLayout.newTab().setText(context.getString(R.string.tab_comfort)));
        tabLayout.addTab(tabLayout.newTab().setText(context.getString(R.string.tab_lights)));

        contentContainer.removeAllViews();
        contentContainer.addView(tabViews.get(0));

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                View tabView = tabViews.get(tab.getPosition());
                contentContainer.removeAllViews();
                contentContainer.addView(tabView);
                refreshTab(tabView);
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        return sheetView;
    }

    public void attach() {
        stateListener = () -> {
            for (View v : tabViews.values()) {
                refreshTab(v);
            }
        };
        vehicleState.addOnStateChangeListener(stateListener);
    }

    public void detach() {
        if (stateListener != null) {
            vehicleState.removeOnStateChangeListener(stateListener);
        }
    }

    private void refreshTab(View tabView) {
        if (tabView instanceof PowerTabView) {
            ((PowerTabView) tabView).refresh();
        } else if (tabView instanceof DoorsTabView) {
            ((DoorsTabView) tabView).refresh();
        } else if (tabView instanceof ComfortTabView) {
            ((ComfortTabView) tabView).refresh();
        } else if (tabView instanceof LightsTabView) {
            ((LightsTabView) tabView).refresh();
        }
    }
}
