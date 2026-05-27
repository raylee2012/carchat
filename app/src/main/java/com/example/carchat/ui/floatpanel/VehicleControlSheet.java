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
        FrameLayout contentContainer = view.findViewById(R.id.sheetContentContainer);

        // Create tab views - placeholder, will be filled in Task 5
        // For now, use empty FrameLayouts to allow compilation
        Map<Integer, View> tabViews = new HashMap<>();
        tabViews.put(0, new FrameLayout(requireContext()));
        tabViews.put(1, new FrameLayout(requireContext()));
        tabViews.put(2, new FrameLayout(requireContext()));
        tabViews.put(3, new FrameLayout(requireContext()));

        tabLayout.addTab(tabLayout.newTab().setText("动力"));
        tabLayout.addTab(tabLayout.newTab().setText("门窗"));
        tabLayout.addTab(tabLayout.newTab().setText("舒适"));
        tabLayout.addTab(tabLayout.newTab().setText("灯光"));

        contentContainer.removeAllViews();
        contentContainer.addView(tabViews.get(0));

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                contentContainer.removeAllViews();
                contentContainer.addView(tabViews.get(tab.getPosition()));
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    @Override
    public void onDismiss(@NonNull android.content.DialogInterface dialog) {
        super.onDismiss(dialog);
        if (dismissListener != null) {
            dismissListener.onDismiss(true);
        }
    }
}
