package com.example.carchat.ui.floatpanel;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.tabs.TabLayout;

import java.util.HashMap;
import java.util.Map;

public class VehicleControlSheet extends BottomSheetDialogFragment {

    private VehicleState vehicleState;
    private OnDismissListener dismissListener;
    private final Map<Integer, View> tabViews = new HashMap<>();
    private VehicleState.OnStateChangeListener stateListener;
    private FrameLayout contentContainer;

    public interface OnDismissListener {
        void onDismiss(boolean wasShowingPanel);
    }

    public void setVehicleState(VehicleState vehicleState) {
        this.vehicleState = vehicleState;
    }

    public void setOnDismissListener(OnDismissListener listener) {
        this.dismissListener = listener;
    }

    @Override
    public int getTheme() {
        return R.style.BottomSheetDialogTheme;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_vehicle_control, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ImageButton btnClose = view.findViewById(R.id.btnCloseSheet);
        btnClose.setOnClickListener(v -> dismiss());

        TabLayout tabLayout = view.findViewById(R.id.tabLayout);
        contentContainer = view.findViewById(R.id.sheetContentContainer);

        // Create tab views
        tabViews.clear();
        tabViews.put(0, new PowerTabView(requireContext(), vehicleState));
        tabViews.put(1, new DoorsTabView(requireContext(), vehicleState));
        tabViews.put(2, new ComfortTabView(requireContext(), vehicleState));
        tabViews.put(3, new LightsTabView(requireContext(), vehicleState));

        tabLayout.addTab(tabLayout.newTab().setText(getString(R.string.tab_power)));
        tabLayout.addTab(tabLayout.newTab().setText(getString(R.string.tab_doors)));
        tabLayout.addTab(tabLayout.newTab().setText(getString(R.string.tab_comfort)));
        tabLayout.addTab(tabLayout.newTab().setText(getString(R.string.tab_lights)));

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

        // Listen to VehicleState changes to refresh all tab views
        stateListener = () -> {
            for (View v : tabViews.values()) {
                refreshTab(v);
            }
        };
        vehicleState.addOnStateChangeListener(stateListener);
    }

    @Override
    public void onDismiss(@NonNull android.content.DialogInterface dialog) {
        super.onDismiss(dialog);
        if (stateListener != null) {
            vehicleState.removeOnStateChangeListener(stateListener);
        }
        if (dismissListener != null) {
            dismissListener.onDismiss(true);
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
