package com.example.carchat.ui.floatpanel;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class VehicleChangeAutoShowCoordinator {
    public static final long MERGE_DELAY_MS = 400L;
    public static final long HIGHLIGHT_STEP_DELAY_MS = 600L;
    public static final long AUTO_DISMISS_DELAY_MS = 3000L;

    public interface Cancellable {
        void cancel();
    }

    public interface Scheduler {
        Cancellable postDelayed(Runnable runnable, long delayMillis);
    }

    public interface Actions {
        boolean isSheetShowing();

        void showSheetForAutoChange();

        void highlightChangedFields(List<String> fields);

        void hideAutoShownSheet();
    }

    private final Scheduler scheduler;
    private final Actions actions;
    private final Set<String> pendingFields = new LinkedHashSet<>();
    private final List<String> highlightQueue = new ArrayList<>();

    private boolean autoShowContextActive;
    private boolean autoShownSheet;
    private boolean userTouchedAutoSheet;
    private Cancellable mergeTask;
    private Cancellable highlightTask;
    private Cancellable autoDismissTask;

    public VehicleChangeAutoShowCoordinator(Scheduler scheduler, Actions actions) {
        this.scheduler = scheduler;
        this.actions = actions;
    }

    public void beginAutoShowVehicleChanges() {
        autoShowContextActive = true;
        userTouchedAutoSheet = false;
    }

    public void endAutoShowVehicleChanges() {
        autoShowContextActive = false;
        cancelMergeTask();
        flushPendingFields();
    }

    public boolean onVehicleStateChanged(List<String> changedFields) {
        if (!autoShowContextActive) {
            return false;
        }

        List<String> visibleFields = VehicleControlFieldMapper.filterVisibleFields(changedFields);
        if (visibleFields.isEmpty()) {
            return false;
        }

        pendingFields.addAll(visibleFields);
        rescheduleMergeTask();
        return true;
    }

    public void onSheetTouchedByUser() {
        userTouchedAutoSheet = true;
        cancelAutoDismissTask();
    }

    public void onSheetHidden() {
        pendingFields.clear();
        highlightQueue.clear();
        autoShownSheet = false;
        userTouchedAutoSheet = false;
        cancelMergeTask();
        cancelHighlightTask();
        cancelAutoDismissTask();
    }

    private void rescheduleMergeTask() {
        cancelMergeTask();
        mergeTask = scheduler.postDelayed(this::flushPendingFields, MERGE_DELAY_MS);
    }

    private void flushPendingFields() {
        mergeTask = null;
        if (pendingFields.isEmpty()) {
            return;
        }

        List<String> fieldsToShow = new ArrayList<>(pendingFields);
        pendingFields.clear();

        if (!actions.isSheetShowing()) {
            autoShownSheet = true;
            userTouchedAutoSheet = false;
            actions.showSheetForAutoChange();
        }

        enqueueHighlightFields(fieldsToShow);

        cancelAutoDismissTask();
    }

    private void enqueueHighlightFields(List<String> fields) {
        for (String field : fields) {
            highlightQueue.remove(field);
            highlightQueue.add(field);
        }
        playNextHighlightIfIdle();
    }

    private void playNextHighlightIfIdle() {
        if (highlightTask != null) {
            return;
        }
        playNextHighlight();
    }

    private void playNextHighlight() {
        highlightTask = null;
        if (highlightQueue.isEmpty()) {
            if (autoShownSheet && !userTouchedAutoSheet) {
                rescheduleAutoDismissTask();
            }
            return;
        }

        String field = highlightQueue.remove(0);
        actions.highlightChangedFields(java.util.Collections.singletonList(field));
        highlightTask = scheduler.postDelayed(this::playNextHighlight, HIGHLIGHT_STEP_DELAY_MS);
    }

    private void rescheduleAutoDismissTask() {
        cancelAutoDismissTask();
        autoDismissTask = scheduler.postDelayed(() -> {
            autoDismissTask = null;
            if (autoShownSheet && !userTouchedAutoSheet) {
                actions.hideAutoShownSheet();
                onSheetHidden();
            }
        }, AUTO_DISMISS_DELAY_MS);
    }

    private void cancelMergeTask() {
        if (mergeTask != null) {
            mergeTask.cancel();
            mergeTask = null;
        }
    }

    private void cancelHighlightTask() {
        if (highlightTask != null) {
            highlightTask.cancel();
            highlightTask = null;
        }
    }

    private void cancelAutoDismissTask() {
        if (autoDismissTask != null) {
            autoDismissTask.cancel();
            autoDismissTask = null;
        }
    }
}
