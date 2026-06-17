package com.example.carchat.ui.floatpanel

import java.util.Collections
import java.util.LinkedHashSet

class VehicleChangeAutoShowCoordinator(
    private val scheduler: Scheduler,
    private val actions: Actions,
) {
    fun interface Cancellable {
        fun cancel()
    }

    fun interface Scheduler {
        fun postDelayed(runnable: Runnable, delayMillis: Long): Cancellable
    }

    interface Actions {
        fun isSheetShowing(): Boolean

        fun showSheetForAutoChange()

        fun highlightChangedFields(fields: List<String>)

        fun hideAutoShownSheet()
    }

    private val pendingFields: MutableSet<String> = LinkedHashSet()
    private val highlightQueue: MutableList<String> = ArrayList()

    private var autoShowContextActive = false
    private var autoShownSheet = false
    private var userTouchedAutoSheet = false
    private var mergeTask: Cancellable? = null
    private var highlightTask: Cancellable? = null
    private var autoDismissTask: Cancellable? = null

    fun beginAutoShowVehicleChanges() {
        autoShowContextActive = true
        userTouchedAutoSheet = false
    }

    fun endAutoShowVehicleChanges() {
        autoShowContextActive = false
        cancelMergeTask()
        flushPendingFields()
    }

    fun onVehicleStateChanged(changedFields: List<String>?): Boolean {
        if (!autoShowContextActive) {
            return false
        }

        val visibleFields = VehicleControlFieldMapper.filterVisibleFields(changedFields)
        if (visibleFields.isEmpty()) {
            return false
        }

        pendingFields.addAll(visibleFields)
        rescheduleMergeTask()
        return true
    }

    fun onSheetTouchedByUser() {
        userTouchedAutoSheet = true
        cancelAutoDismissTask()
    }

    fun onSheetHidden() {
        pendingFields.clear()
        highlightQueue.clear()
        autoShownSheet = false
        userTouchedAutoSheet = false
        cancelMergeTask()
        cancelHighlightTask()
        cancelAutoDismissTask()
    }

    private fun rescheduleMergeTask() {
        cancelMergeTask()
        mergeTask = scheduler.postDelayed(Runnable { flushPendingFields() }, MERGE_DELAY_MS)
    }

    private fun flushPendingFields() {
        mergeTask = null
        if (pendingFields.isEmpty()) {
            return
        }

        val fieldsToShow = ArrayList(pendingFields)
        pendingFields.clear()

        if (!actions.isSheetShowing()) {
            autoShownSheet = true
            userTouchedAutoSheet = false
            actions.showSheetForAutoChange()
        }

        enqueueHighlightFields(fieldsToShow)

        cancelAutoDismissTask()
    }

    private fun enqueueHighlightFields(fields: List<String>) {
        for (field in fields) {
            highlightQueue.remove(field)
            highlightQueue.add(field)
        }
        playNextHighlightIfIdle()
    }

    private fun playNextHighlightIfIdle() {
        if (highlightTask != null) {
            return
        }
        playNextHighlight()
    }

    private fun playNextHighlight() {
        highlightTask = null
        if (highlightQueue.isEmpty()) {
            if (autoShownSheet && !userTouchedAutoSheet) {
                rescheduleAutoDismissTask()
            }
            return
        }

        val field = highlightQueue.removeAt(0)
        actions.highlightChangedFields(Collections.singletonList(field))
        highlightTask = scheduler.postDelayed(Runnable { playNextHighlight() }, HIGHLIGHT_STEP_DELAY_MS)
    }

    private fun rescheduleAutoDismissTask() {
        cancelAutoDismissTask()
        autoDismissTask = scheduler.postDelayed(
            Runnable {
                autoDismissTask = null
                if (autoShownSheet && !userTouchedAutoSheet) {
                    actions.hideAutoShownSheet()
                    onSheetHidden()
                }
            },
            AUTO_DISMISS_DELAY_MS,
        )
    }

    private fun cancelMergeTask() {
        mergeTask?.cancel()
        mergeTask = null
    }

    private fun cancelHighlightTask() {
        highlightTask?.cancel()
        highlightTask = null
    }

    private fun cancelAutoDismissTask() {
        autoDismissTask?.cancel()
        autoDismissTask = null
    }

    companion object {
        const val MERGE_DELAY_MS = 400L
        const val HIGHLIGHT_STEP_DELAY_MS = 600L
        const val AUTO_DISMISS_DELAY_MS = 3000L
    }
}
