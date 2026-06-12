package com.example.carchat.ui.floatpanel;

import static org.junit.Assert.assertEquals;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class VehicleChangeAutoShowCoordinatorTest {
    private FakeScheduler scheduler;
    private FakeActions actions;
    private VehicleChangeAutoShowCoordinator coordinator;

    @Before
    public void setup() {
        scheduler = new FakeScheduler();
        actions = new FakeActions();
        coordinator = new VehicleChangeAutoShowCoordinator(scheduler, actions);
    }

    @Test
    public void usesSixHundredMillisecondHighlightStep() {
        assertEquals(600L, VehicleChangeAutoShowCoordinator.HIGHLIGHT_STEP_DELAY_MS);
    }

    @Test
    public void ignoresChangesOutsideAutoShowContext() {
        coordinator.onVehicleStateChanged(Arrays.asList("battery"));
        scheduler.advanceBy(500);

        assertEquals(0, actions.showCount);
        assertEquals(0, actions.highlighted.size());
    }

    @Test
    public void mergedChangesAreHighlightedOneByOne() {
        coordinator.beginAutoShowVehicleChanges();
        coordinator.onVehicleStateChanged(Arrays.asList("battery"));
        scheduler.advanceBy(200);
        coordinator.onVehicleStateChanged(Arrays.asList("acOn", "acTemperature"));
        scheduler.advanceBy(399);

        assertEquals(0, actions.showCount);

        scheduler.advanceBy(1);

        assertEquals(1, actions.showCount);
        assertEquals(Arrays.asList("battery"), actions.highlighted.get(0));

        scheduler.advanceBy(VehicleChangeAutoShowCoordinator.HIGHLIGHT_STEP_DELAY_MS);
        assertEquals(Arrays.asList("acOn"), actions.highlighted.get(1));

        scheduler.advanceBy(VehicleChangeAutoShowCoordinator.HIGHLIGHT_STEP_DELAY_MS);
        assertEquals(Arrays.asList("acTemperature"), actions.highlighted.get(2));
        assertEquals(3, actions.highlighted.size());
    }

    @Test
    public void openSheetReceivesHighlightWithoutSecondShow() {
        actions.sheetShowing = true;
        coordinator.beginAutoShowVehicleChanges();
        coordinator.onVehicleStateChanged(Arrays.asList("ambientColor"));
        scheduler.advanceBy(400);

        assertEquals(0, actions.showCount);
        assertEquals(Arrays.asList("ambientColor"), actions.highlighted.get(0));
    }

    @Test
    public void autoDismissesAfterThreeSecondsWhenUntouched() {
        coordinator.beginAutoShowVehicleChanges();
        coordinator.onVehicleStateChanged(Arrays.asList("range", "battery"));
        scheduler.advanceBy(400);
        scheduler.advanceBy(VehicleChangeAutoShowCoordinator.HIGHLIGHT_STEP_DELAY_MS);
        scheduler.advanceBy(VehicleChangeAutoShowCoordinator.HIGHLIGHT_STEP_DELAY_MS);
        scheduler.advanceBy(2999);

        assertEquals(0, actions.hideCount);

        scheduler.advanceBy(1);

        assertEquals(1, actions.hideCount);
    }

    @Test
    public void userTouchCancelsAutoDismiss() {
        coordinator.beginAutoShowVehicleChanges();
        coordinator.onVehicleStateChanged(Arrays.asList("range"));
        scheduler.advanceBy(400);

        coordinator.onSheetTouchedByUser();
        scheduler.advanceBy(3000);

        assertEquals(0, actions.hideCount);
    }

    @Test
    public void endContextFlushesPendingMerge() {
        coordinator.beginAutoShowVehicleChanges();
        coordinator.onVehicleStateChanged(Arrays.asList("battery"));
        coordinator.endAutoShowVehicleChanges();

        assertEquals(1, actions.showCount);
        assertEquals(Arrays.asList("battery"), actions.highlighted.get(0));

        scheduler.advanceBy(400);

        assertEquals(1, actions.showCount);
        assertEquals(1, actions.highlighted.size());
    }

    @Test
    public void filtersInvisibleFieldsBeforeShowing() {
        coordinator.beginAutoShowVehicleChanges();
        coordinator.onVehicleStateChanged(Arrays.asList("destination", "battery", "battery", "music"));
        scheduler.advanceBy(400);

        assertEquals(1, actions.showCount);
        assertEquals(Arrays.asList("battery"), actions.highlighted.get(0));
    }

    private static class FakeScheduler implements VehicleChangeAutoShowCoordinator.Scheduler {
        private long now;
        private final List<FakeCancellable> tasks = new ArrayList<>();

        @Override
        public VehicleChangeAutoShowCoordinator.Cancellable postDelayed(Runnable runnable, long delayMillis) {
            FakeCancellable task = new FakeCancellable(runnable, now + delayMillis);
            tasks.add(task);
            return task;
        }

        void advanceBy(long millis) {
            now += millis;
            boolean ran;
            do {
                ran = false;
                for (FakeCancellable task : new ArrayList<>(tasks)) {
                    if (!task.cancelled && !task.ran && task.runAt <= now) {
                        task.ran = true;
                        task.runnable.run();
                        ran = true;
                    }
                }
            } while (ran);
        }
    }

    private static class FakeCancellable implements VehicleChangeAutoShowCoordinator.Cancellable {
        final Runnable runnable;
        final long runAt;
        boolean cancelled;
        boolean ran;

        FakeCancellable(Runnable runnable, long runAt) {
            this.runnable = runnable;
            this.runAt = runAt;
        }

        @Override
        public void cancel() {
            cancelled = true;
        }
    }

    private static class FakeActions implements VehicleChangeAutoShowCoordinator.Actions {
        boolean sheetShowing;
        int showCount;
        int hideCount;
        final List<List<String>> highlighted = new ArrayList<>();

        @Override
        public boolean isSheetShowing() {
            return sheetShowing;
        }

        @Override
        public void showSheetForAutoChange() {
            showCount++;
            sheetShowing = true;
        }

        @Override
        public void highlightChangedFields(List<String> fields) {
            highlighted.add(new ArrayList<>(fields));
        }

        @Override
        public void hideAutoShownSheet() {
            hideCount++;
            sheetShowing = false;
        }
    }
}
