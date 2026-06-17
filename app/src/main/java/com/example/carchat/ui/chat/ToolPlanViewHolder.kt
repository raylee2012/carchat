package com.example.carchat.ui.chat

import android.content.Context
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.carchat.R
import com.example.carchat.domain.model.ToolCall
import com.example.carchat.domain.model.ToolCallDecision
import java.util.function.Consumer

class ToolPlanViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    private val tvPlanTitle: TextView = itemView.findViewById(R.id.tv_plan_title)
    private val llToolItems: LinearLayout = itemView.findViewById(R.id.ll_tool_items)
    private val btnRejectAll: Button = itemView.findViewById(R.id.btn_reject_all)
    private val btnApproveAll: Button = itemView.findViewById(R.id.btn_approve_all)
    private val btnConfirm: Button = itemView.findViewById(R.id.btn_confirm)

    private var currentPlan: List<ToolCall>? = null
    private var decisionCallback: Consumer<List<ToolCallDecision>>? = null

    init {
        btnApproveAll.setOnClickListener {
            submitDecision(ToolCallDecision.Decision.APPROVED)
        }
        btnRejectAll.setOnClickListener {
            submitDecision(ToolCallDecision.Decision.REJECTED)
        }
        btnConfirm.setOnClickListener {
            submitDecision(ToolCallDecision.Decision.APPROVED)
        }
    }

    fun bind(plan: List<ToolCall>, onDecision: Consumer<List<ToolCallDecision>>) {
        currentPlan = plan
        decisionCallback = onDecision

        itemView.tag = null

        btnApproveAll.isEnabled = true
        btnRejectAll.isEnabled = true
        btnConfirm.isEnabled = true
        tvPlanTitle.setText(R.string.tool_plan_title)

        renderToolItems(plan)
    }

    fun bindCompleted(plan: List<ToolCall>?) {
        currentPlan = null
        decisionCallback = null
        itemView.tag = null
        btnApproveAll.isEnabled = false
        btnRejectAll.isEnabled = false
        btnConfirm.isEnabled = false
        tvPlanTitle.setText(R.string.tool_plan_completed)

        renderToolItems(plan.orEmpty())
    }

    private fun submitDecision(decision: ToolCallDecision.Decision) {
        val plan = currentPlan ?: return
        val callback = decisionCallback ?: return
        val decisions = plan.map { toolCall -> ToolCallDecision(toolCall.id, decision) }
        disableButtons()
        callback.accept(decisions)
    }

    private fun renderToolItems(plan: List<ToolCall>) {
        llToolItems.removeAllViews()
        for (toolCall in plan) {
            val tv = TextView(itemView.context)
            tv.text = "🔧 ${toolCall.toolName}"
            tv.setTextColor(itemView.context.resources.getColor(R.color.text_primary, null))
            tv.textSize = 14f
            tv.setPadding(0, 4, 0, 4)
            llToolItems.addView(tv)
        }
    }

    private fun hideKeyboard() {
        val imm = itemView.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(itemView.windowToken, 0)
    }

    private fun disableButtons() {
        hideKeyboard()
        currentPlan = null
        decisionCallback = null
        btnApproveAll.isEnabled = false
        btnRejectAll.isEnabled = false
        btnConfirm.isEnabled = false
        tvPlanTitle.setText(R.string.tool_plan_executing)
    }
}
