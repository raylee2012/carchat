package com.example.carchat.ui.chat;

import android.content.Context;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.carchat.R;
import com.example.carchat.domain.model.ToolCall;
import com.example.carchat.domain.model.ToolCallDecision;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class ToolPlanViewHolder extends RecyclerView.ViewHolder {

    private final TextView tvPlanTitle;
    private final LinearLayout llToolItems;
    private final Button btnRejectAll;
    private final Button btnApproveAll;
    private final Button btnConfirm;

    private List<ToolCall> currentPlan;
    private Consumer<List<ToolCallDecision>> decisionCallback;

    public ToolPlanViewHolder(@NonNull View itemView) {
        super(itemView);
        tvPlanTitle = itemView.findViewById(R.id.tv_plan_title);
        llToolItems = itemView.findViewById(R.id.ll_tool_items);
        btnRejectAll = itemView.findViewById(R.id.btn_reject_all);
        btnApproveAll = itemView.findViewById(R.id.btn_approve_all);
        btnConfirm = itemView.findViewById(R.id.btn_confirm);

        btnApproveAll.setOnClickListener(v -> {
            if (currentPlan == null || decisionCallback == null) return;
            List<ToolCall> plan = currentPlan;
            Consumer<List<ToolCallDecision>> cb = decisionCallback;
            List<ToolCallDecision> decisions = new ArrayList<>();
            for (ToolCall tc : plan) {
                decisions.add(new ToolCallDecision(tc.getId(), ToolCallDecision.Decision.APPROVED));
            }
            disableButtons();
            cb.accept(decisions);
        });

        btnRejectAll.setOnClickListener(v -> {
            if (currentPlan == null || decisionCallback == null) return;
            List<ToolCall> plan = currentPlan;
            Consumer<List<ToolCallDecision>> cb = decisionCallback;
            List<ToolCallDecision> decisions = new ArrayList<>();
            for (ToolCall tc : plan) {
                decisions.add(new ToolCallDecision(tc.getId(), ToolCallDecision.Decision.REJECTED));
            }
            disableButtons();
            cb.accept(decisions);
        });

        btnConfirm.setOnClickListener(v -> {
            if (currentPlan == null || decisionCallback == null) return;
            List<ToolCall> plan = currentPlan;
            Consumer<List<ToolCallDecision>> cb = decisionCallback;
            List<ToolCallDecision> decisions = new ArrayList<>();
            for (ToolCall tc : plan) {
                decisions.add(new ToolCallDecision(tc.getId(), ToolCallDecision.Decision.APPROVED));
            }
            disableButtons();
            cb.accept(decisions);
        });
    }

    public void bind(List<ToolCall> plan, Consumer<List<ToolCallDecision>> onDecision) {
        this.currentPlan = plan;
        this.decisionCallback = onDecision;

        itemView.setTag(null);

        btnApproveAll.setEnabled(true);
        btnRejectAll.setEnabled(true);
        btnConfirm.setEnabled(true);
        tvPlanTitle.setText(itemView.getContext().getString(R.string.tool_plan_title));

        llToolItems.removeAllViews();

        for (ToolCall tc : plan) {
            TextView tv = new TextView(itemView.getContext());
            tv.setText("🔧 " + tc.getToolName());
            tv.setTextColor(itemView.getContext().getResources().getColor(R.color.text_primary, null));
            tv.setTextSize(14);
            tv.setPadding(0, 4, 0, 4);
            llToolItems.addView(tv);
        }
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) itemView.getContext()
            .getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(itemView.getWindowToken(), 0);
        }
    }

    private void disableButtons() {
        hideKeyboard();
        currentPlan = null;
        decisionCallback = null;
        btnApproveAll.setEnabled(false);
        btnRejectAll.setEnabled(false);
        btnConfirm.setEnabled(false);
        tvPlanTitle.setText(itemView.getContext().getString(R.string.tool_plan_executing));
    }

    public void bindCompleted(List<ToolCall> plan) {
        this.currentPlan = null;
        this.decisionCallback = null;
        itemView.setTag(null);
        btnApproveAll.setEnabled(false);
        btnRejectAll.setEnabled(false);
        btnConfirm.setEnabled(false);
        tvPlanTitle.setText(itemView.getContext().getString(R.string.tool_plan_completed));

        llToolItems.removeAllViews();
        if (plan != null) {
            for (ToolCall tc : plan) {
                TextView tv = new TextView(itemView.getContext());
                tv.setText("🔧 " + tc.getToolName());
                tv.setTextColor(itemView.getContext().getResources().getColor(R.color.text_primary, null));
                tv.setTextSize(14);
                tv.setPadding(0, 4, 0, 4);
                llToolItems.addView(tv);
            }
        }
    }
}
