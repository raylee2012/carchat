# Vehicle Control Sheet Auto Popup Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在浮窗聊天中，当大模型工具实际修改车控属性时，合并本轮多次修改并自动弹出底部中控面板，用发光和轻微回弹高亮变更项，替代原小仪表盘抖动提示。

**Architecture:** 新增一个纯 Java 的自动弹出协调器负责上下文开关、400ms 合并窗口、3s 自动收起和用户触摸取消逻辑；`WindowOverlayManager` 只负责把 `VehicleState` 变更接入协调器并执行弹窗/高亮/收起 UI 动作。`VehicleControlSheet` 向三个 tab 分发字段高亮，tab 内复用一个小型高亮动画工具，`FloatingChatViewModel` 仅在浮窗 LLM 请求生命周期内打开自动展示上下文。

**Tech Stack:** Java 17、Android XML/View、Hilt 单例注入、Handler/Looper 延迟任务、JUnit4/Mockito（单元测试可能受既有过期测试源影响）、Gradle `assembleRelease` 编译验证。

---

## File Structure

- Create: `app/src/main/java/com/example/carchat/ui/floatpanel/VehicleControlFieldMapper.java`
  - 负责把 `VehicleState` 的 `lastChangedFields` 过滤为当前中控面板可展示字段。
- Create: `app/src/main/java/com/example/carchat/ui/floatpanel/VehicleChangeAutoShowCoordinator.java`
  - 纯 Java 状态机，负责浮窗 LLM 自动展示上下文、字段合并、自动收起和触摸取消。
- Create: `app/src/main/java/com/example/carchat/ui/floatpanel/VehicleControlHighlightAnimator.java`
  - Android View 动画工具，负责发光背景和 `1.00 -> 1.04 -> 1.00` 缩放回弹。
- Create: `app/src/test/java/com/example/carchat/ui/floatpanel/VehicleControlFieldMapperTest.java`
  - 验证可见字段过滤与顺序去重。
- Create: `app/src/test/java/com/example/carchat/ui/floatpanel/VehicleChangeAutoShowCoordinatorTest.java`
  - 验证只在上下文内响应、400ms 合并、已打开面板不重复弹出、触摸取消自动收起。
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/WindowOverlayManager.java`
  - 注册 `VehicleState` 监听，暴露 `beginAutoShowVehicleChanges()` / `endAutoShowVehicleChanges()`，接入协调器和触摸取消。
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/FloatingChatViewModel.java`
  - 注入 `WindowOverlayManager`，在浮窗 LLM 调用开始/结束路径管理自动展示上下文。
- Modify: `app/src/test/java/com/example/carchat/ui/floatpanel/FloatingChatViewModelTest.java`
  - 更新构造参数并覆盖上下文 begin/end 调用。
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/VehicleControlSheet.java`
  - 增加 `highlightChangedFields(List<String>)` 和 `setOnUserInteractionListener(Runnable)`。
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/PowerTabView.java`
  - 增加动力区字段高亮映射。
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/ComfortTabView.java`
  - 增加舒适区字段高亮映射。
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/LightsTabView.java`
  - 增加氛围区字段高亮映射。
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/FloatingVehiclePanel.java`
  - 移除仪表盘抖动调用，保留基础刷新和轻量背景闪烁；不再清空 `VehicleState.lastChangedFields`，由 `WindowOverlayManager` 统一读取后清空。

## Implementation Tasks

### Task 1: Add Visible Field Mapper

**Files:**
- Create: `app/src/main/java/com/example/carchat/ui/floatpanel/VehicleControlFieldMapper.java`
- Create: `app/src/test/java/com/example/carchat/ui/floatpanel/VehicleControlFieldMapperTest.java`

- [ ] **Step 1: Write the field mapper test**

Create `app/src/test/java/com/example/carchat/ui/floatpanel/VehicleControlFieldMapperTest.java`:

```java
package com.example.carchat.ui.floatpanel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class VehicleControlFieldMapperTest {

    @Test
    public void filterVisibleFields_keepsMappedFieldsAndRemovesDuplicates() {
        List<String> result = VehicleControlFieldMapper.filterVisibleFields(Arrays.asList(
            "battery",
            "destination",
            "acOn",
            "battery",
            "ambientColor",
            "unknown"
        ));

        assertEquals(Arrays.asList("battery", "acOn", "ambientColor"), result);
    }

    @Test
    public void filterVisibleFields_returnsEmptyForUnmappedFields() {
        List<String> result = VehicleControlFieldMapper.filterVisibleFields(Arrays.asList(
            "destination",
            "navigation",
            "music"
        ));

        assertTrue(result.isEmpty());
    }
}
```

- [ ] **Step 2: Run the mapper test to observe the expected failure**

Run:

```powershell
.\gradlew.bat testDebugUnitTest --tests "com.example.carchat.ui.floatpanel.VehicleControlFieldMapperTest"
```

Expected:
- Preferred red result: compile/test failure mentioning `cannot find symbol VehicleControlFieldMapper`.
- If Gradle stops earlier on the known pre-existing `app/src/test/java/com/example/carchat/domain/usecase/executors/ControlExecutorsTest.java` obsolete executor references, record that as an unrelated test-source blocker and continue; the required project gate remains `.\gradlew.bat assembleRelease`.

- [ ] **Step 3: Implement the field mapper**

Create `app/src/main/java/com/example/carchat/ui/floatpanel/VehicleControlFieldMapper.java`:

```java
package com.example.carchat.ui.floatpanel;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class VehicleControlFieldMapper {
    private static final Set<String> VISIBLE_FIELDS = new LinkedHashSet<>();

    static {
        VISIBLE_FIELDS.add("battery");
        VISIBLE_FIELDS.add("range");
        VISIBLE_FIELDS.add("tirePressure");
        VISIBLE_FIELDS.add("ecoMode");
        VISIBLE_FIELDS.add("acOn");
        VISIBLE_FIELDS.add("acTemperature");
        VISIBLE_FIELDS.add("acMode");
        VISIBLE_FIELDS.add("acFanSpeed");
        VISIBLE_FIELDS.add("acAirflow");
        VISIBLE_FIELDS.add("seatHeating_driver");
        VISIBLE_FIELDS.add("seatHeating_passenger");
        VISIBLE_FIELDS.add("seatPosition_driver");
        VISIBLE_FIELDS.add("seatPosition_passenger");
        VISIBLE_FIELDS.add("ceilingScreenOn");
        VISIBLE_FIELDS.add("soundEffect");
        VISIBLE_FIELDS.add("ambientColor");
        VISIBLE_FIELDS.add("ambientMode");
    }

    private VehicleControlFieldMapper() {
    }

    public static List<String> filterVisibleFields(Collection<String> fields) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        if (fields == null) return new ArrayList<>();
        for (String field : fields) {
            if (VISIBLE_FIELDS.contains(field)) {
                result.add(field);
            }
        }
        return new ArrayList<>(result);
    }
}
```

- [ ] **Step 4: Re-run the mapper test**

Run:

```powershell
.\gradlew.bat testDebugUnitTest --tests "com.example.carchat.ui.floatpanel.VehicleControlFieldMapperTest"
```

Expected:
- Preferred green result: `BUILD SUCCESSFUL`.
- If the same pre-existing `ControlExecutorsTest` compile blocker appears, do not edit those unrelated tests in this task; keep the mapper implementation and rely on Task 10 `assembleRelease` as the required gate.

### Task 2: Add Auto-Show Coordinator State Machine

**Files:**
- Create: `app/src/main/java/com/example/carchat/ui/floatpanel/VehicleChangeAutoShowCoordinator.java`
- Create: `app/src/test/java/com/example/carchat/ui/floatpanel/VehicleChangeAutoShowCoordinatorTest.java`

- [ ] **Step 1: Write coordinator tests**

Create `app/src/test/java/com/example/carchat/ui/floatpanel/VehicleChangeAutoShowCoordinatorTest.java`:

```java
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
    public void ignoresChangesOutsideAutoShowContext() {
        coordinator.onVehicleStateChanged(Arrays.asList("battery"));
        scheduler.advanceBy(500);

        assertEquals(0, actions.showCount);
        assertEquals(0, actions.highlighted.size());
    }

    @Test
    public void mergesMultipleChangesIntoOneShow() {
        coordinator.beginAutoShowVehicleChanges();
        coordinator.onVehicleStateChanged(Arrays.asList("battery"));
        scheduler.advanceBy(200);
        coordinator.onVehicleStateChanged(Arrays.asList("acOn", "acTemperature"));
        scheduler.advanceBy(399);

        assertEquals(0, actions.showCount);

        scheduler.advanceBy(1);

        assertEquals(1, actions.showCount);
        assertEquals(Arrays.asList("battery", "acOn", "acTemperature"), actions.highlighted.get(0));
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
        coordinator.onVehicleStateChanged(Arrays.asList("range"));
        scheduler.advanceBy(400);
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
    public void endContextCancelsPendingMerge() {
        coordinator.beginAutoShowVehicleChanges();
        coordinator.onVehicleStateChanged(Arrays.asList("battery"));
        coordinator.endAutoShowVehicleChanges();
        scheduler.advanceBy(400);

        assertEquals(0, actions.showCount);
        assertEquals(0, actions.highlighted.size());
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
```

- [ ] **Step 2: Run coordinator tests to observe expected failure**

Run:

```powershell
.\gradlew.bat testDebugUnitTest --tests "com.example.carchat.ui.floatpanel.VehicleChangeAutoShowCoordinatorTest"
```

Expected:
- Preferred red result: compile/test failure mentioning `cannot find symbol VehicleChangeAutoShowCoordinator`.
- If Gradle stops earlier on the known pre-existing `ControlExecutorsTest` compile blocker, record it and continue.

- [ ] **Step 3: Implement coordinator**

Create `app/src/main/java/com/example/carchat/ui/floatpanel/VehicleChangeAutoShowCoordinator.java`:

```java
package com.example.carchat.ui.floatpanel;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class VehicleChangeAutoShowCoordinator {
    public static final long MERGE_DELAY_MS = 400L;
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

    private boolean autoShowContextActive;
    private boolean autoShownSheet;
    private boolean userTouchedAutoSheet;
    private Cancellable mergeTask;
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
        pendingFields.clear();
        cancelMergeTask();
    }

    public void onVehicleStateChanged(List<String> changedFields) {
        if (!autoShowContextActive) return;

        List<String> visibleFields = VehicleControlFieldMapper.filterVisibleFields(changedFields);
        if (visibleFields.isEmpty()) return;

        pendingFields.addAll(visibleFields);
        rescheduleMergeTask();
    }

    public void onSheetTouchedByUser() {
        userTouchedAutoSheet = true;
        cancelAutoDismissTask();
    }

    public void onSheetHidden() {
        pendingFields.clear();
        autoShownSheet = false;
        userTouchedAutoSheet = false;
        cancelMergeTask();
        cancelAutoDismissTask();
    }

    private void rescheduleMergeTask() {
        cancelMergeTask();
        mergeTask = scheduler.postDelayed(this::flushPendingFields, MERGE_DELAY_MS);
    }

    private void flushPendingFields() {
        mergeTask = null;
        if (pendingFields.isEmpty()) return;

        List<String> fieldsToShow = new ArrayList<>(pendingFields);
        pendingFields.clear();

        if (!actions.isSheetShowing()) {
            autoShownSheet = true;
            userTouchedAutoSheet = false;
            actions.showSheetForAutoChange();
        }

        actions.highlightChangedFields(fieldsToShow);

        if (autoShownSheet && !userTouchedAutoSheet) {
            rescheduleAutoDismissTask();
        }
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

    private void cancelAutoDismissTask() {
        if (autoDismissTask != null) {
            autoDismissTask.cancel();
            autoDismissTask = null;
        }
    }
}
```

- [ ] **Step 4: Re-run coordinator tests**

Run:

```powershell
.\gradlew.bat testDebugUnitTest --tests "com.example.carchat.ui.floatpanel.VehicleChangeAutoShowCoordinatorTest"
```

Expected:
- Preferred green result: `BUILD SUCCESSFUL`.
- If the same unrelated `ControlExecutorsTest` compile blocker appears, proceed and validate production code with `assembleRelease` in Task 10.

### Task 3: Wire Auto-Show Coordinator Into WindowOverlayManager

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/WindowOverlayManager.java`

- [ ] **Step 1: Add imports and fields**

In `app/src/main/java/com/example/carchat/ui/floatpanel/WindowOverlayManager.java`, add imports:

```java
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;

import java.util.List;
```

Add fields near existing `vehicleState`:

```java
    private final VehicleChangeAutoShowCoordinator autoShowCoordinator;
    private final VehicleState.OnStateChangeListener autoShowStateListener = () -> {
        List<String> changedFields = vehicleState.getLastChangedFields();
        vehicleState.clearLastChangedFields();
        autoShowCoordinator.onVehicleStateChanged(changedFields);
    };
```

- [ ] **Step 2: Initialize coordinator in constructor**

Replace the constructor body with:

```java
    @Inject
    public WindowOverlayManager(VehicleState vehicleState) {
        this.vehicleState = vehicleState;
        Handler handler = new Handler(Looper.getMainLooper());
        this.autoShowCoordinator = new VehicleChangeAutoShowCoordinator(
            (runnable, delayMillis) -> {
                handler.postDelayed(runnable, delayMillis);
                return () -> handler.removeCallbacks(runnable);
            },
            new VehicleChangeAutoShowCoordinator.Actions() {
                @Override
                public boolean isSheetShowing() {
                    return currentState == State.SHEET_SHOWN;
                }

                @Override
                public void showSheetForAutoChange() {
                    showSheet();
                }

                @Override
                public void highlightChangedFields(List<String> fields) {
                    if (controlSheet != null) {
                        controlSheet.highlightChangedFields(fields);
                    }
                }

                @Override
                public void hideAutoShownSheet() {
                    hideSheet();
                }
            }
        );
    }
```

- [ ] **Step 3: Register/unregister state listener**

In `init(Context context)`, after `createSheetView();`, add:

```java
        vehicleState.addOnStateChangeListener(autoShowStateListener);
```

In `reinit()`, after `createSheetView();`, add the same line:

```java
        vehicleState.addOnStateChangeListener(autoShowStateListener);
```

In `release()`, before nulling views and after `detach()` calls, add:

```java
        vehicleState.removeOnStateChangeListener(autoShowStateListener);
        autoShowCoordinator.onSheetHidden();
```

- [ ] **Step 4: Expose begin/end methods for floating chat**

Add public methods under `togglePanel()`:

```java
    public void beginAutoShowVehicleChanges() {
        autoShowCoordinator.beginAutoShowVehicleChanges();
    }

    public void endAutoShowVehicleChanges() {
        autoShowCoordinator.endAutoShowVehicleChanges();
    }
```

- [ ] **Step 5: Notify coordinator when sheet is manually hidden**

At the start of `hideSheet()`, immediately after the guard:

```java
        autoShowCoordinator.onSheetHidden();
```

Keep the rest of the existing hide animation unchanged.

- [ ] **Step 6: Add sheet content touch cancellation**

In `createSheetView()`, after `sheetContainer.addView(...)`, add:

```java
        sheetContainer.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                autoShowCoordinator.onSheetTouchedByUser();
            }
            return false;
        });
```

After `controlSheet.setOnDismissListener(this::hideSheet);`, add:

```java
        controlSheet.setOnUserInteractionListener(autoShowCoordinator::onSheetTouchedByUser);
```

- [ ] **Step 7: Compile production Java**

Run:

```powershell
.\gradlew.bat assembleRelease
```

Expected: `BUILD SUCCESSFUL`. If compile errors mention missing `VehicleControlSheet.highlightChangedFields` or `setOnUserInteractionListener`, continue to Task 4 before re-running because those APIs are added there.

### Task 4: Add Sheet Highlight and User Interaction APIs

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/VehicleControlSheet.java`

- [ ] **Step 1: Add imports and listener field**

In `VehicleControlSheet.java`, add imports:

```java
import android.view.MotionEvent;

import java.util.List;
```

Add field near `onDismissListener`:

```java
    private Runnable onUserInteractionListener;
```

- [ ] **Step 2: Add setter**

Below `setOnDismissListener` add:

```java
    public void setOnUserInteractionListener(Runnable listener) {
        this.onUserInteractionListener = listener;
    }
```

- [ ] **Step 3: Notify touch interaction in createView**

In `createView()`, after `sheetView = inflater.inflate(...)`, add:

```java
        sheetView.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN && onUserInteractionListener != null) {
                onUserInteractionListener.run();
            }
            return false;
        });
```

- [ ] **Step 4: Add highlight dispatch method**

Add this public method before `attach()`:

```java
    public void highlightChangedFields(List<String> fields) {
        if (fields == null || fields.isEmpty()) return;
        if (powerView != null) powerView.highlightChangedFields(fields);
        if (comfortView != null) comfortView.highlightChangedFields(fields);
        if (lightsView != null) lightsView.highlightChangedFields(fields);
    }
```

- [ ] **Step 5: Compile to confirm API usage**

Run:

```powershell
.\gradlew.bat assembleRelease
```

Expected: compile may still fail for missing tab `highlightChangedFields` methods until Tasks 5-7 are complete. Errors should point to `PowerTabView`, `ComfortTabView`, or `LightsTabView`.

### Task 5: Add Reusable Highlight Animator

**Files:**
- Create: `app/src/main/java/com/example/carchat/ui/floatpanel/VehicleControlHighlightAnimator.java`

- [ ] **Step 1: Implement animator helper**

Create `app/src/main/java/com/example/carchat/ui/floatpanel/VehicleControlHighlightAnimator.java`:

```java
package com.example.carchat.ui.floatpanel;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import com.example.carchat.R;

public final class VehicleControlHighlightAnimator {
    private VehicleControlHighlightAnimator() {
    }

    public static void play(View view) {
        if (view == null) return;

        Drawable originalBackground = view.getBackground();
        int primary = resolveColor(view.getContext(), R.attr.colorPrimary, R.color.primary);

        GradientDrawable highlight = new GradientDrawable();
        highlight.setColor(withAlpha(primary, 0x33));
        highlight.setCornerRadius(dpToPx(view.getContext(), 12));

        view.animate().cancel();
        view.setBackground(highlight);

        ObjectAnimator scaleX = ObjectAnimator.ofFloat(view, View.SCALE_X, 1.0f, 1.04f, 1.0f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(view, View.SCALE_Y, 1.0f, 1.04f, 1.0f);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(scaleX, scaleY);
        set.setDuration(520);
        set.setInterpolator(new DecelerateInterpolator(1.4f));
        set.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                view.setScaleX(1.0f);
                view.setScaleY(1.0f);
                view.setBackground(originalBackground);
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                view.setScaleX(1.0f);
                view.setScaleY(1.0f);
                view.setBackground(originalBackground);
            }
        });
        set.start();
    }

    private static int resolveColor(Context context, int attr, int fallbackRes) {
        TypedValue value = new TypedValue();
        if (context.getTheme().resolveAttribute(attr, value, true)) {
            return value.data;
        }
        return context.getColor(fallbackRes);
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private static float dpToPx(Context context, float dp) {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            context.getResources().getDisplayMetrics()
        );
    }
}
```

- [ ] **Step 2: Compile helper**

Run:

```powershell
.\gradlew.bat assembleRelease
```

Expected: compile may still fail for missing tab highlight methods until Tasks 6-7 are complete; animator helper itself should not produce compile errors.

### Task 6: Implement Power and Comfort Tab Highlight Mapping

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/PowerTabView.java`
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/ComfortTabView.java`

- [ ] **Step 1: Add imports**

In both files add:

```java
import java.util.List;
```

- [ ] **Step 2: Add PowerTabView highlight method**

In `PowerTabView.java`, add this method after `refresh()`:

```java
    public void highlightChangedFields(List<String> fields) {
        if (fields == null || fields.isEmpty()) return;
        if (fields.contains("battery")) {
            VehicleControlHighlightAnimator.play(gauge);
        }
        if (fields.contains("range")) {
            VehicleControlHighlightAnimator.play(tvRange);
        }
        if (fields.contains("tirePressure")) {
            VehicleControlHighlightAnimator.play(tvTire);
        }
        if (fields.contains("ecoMode")) {
            VehicleControlHighlightAnimator.play(ecoModeContainer);
        }
    }
```

- [ ] **Step 3: Add ComfortTabView highlight method**

In `ComfortTabView.java`, add this method after `refresh()`:

```java
    public void highlightChangedFields(List<String> fields) {
        if (fields == null || fields.isEmpty()) return;
        if (fields.contains("acOn")) {
            VehicleControlHighlightAnimator.play(acSwitchContainer);
        }
        if (fields.contains("acTemperature")) {
            VehicleControlHighlightAnimator.play(tvTemp);
        }
        if (fields.contains("acMode")) {
            VehicleControlHighlightAnimator.play(acModeContainer);
        }
        if (fields.contains("acFanSpeed")) {
            VehicleControlHighlightAnimator.play(acFanContainer);
        }
        if (fields.contains("acAirflow")) {
            VehicleControlHighlightAnimator.play(acFanContainer);
        }
        if (fields.contains("seatHeating_driver") || fields.contains("seatPosition_driver")) {
            VehicleControlHighlightAnimator.play(driverHeatContainer);
        }
        if (fields.contains("seatHeating_passenger") || fields.contains("seatPosition_passenger")) {
            VehicleControlHighlightAnimator.play(passengerHeatContainer);
        }
    }
```

The current comfort layout does not expose separate airflow or seat-position rows, so first implementation maps `acAirflow` to the fan/air row area and seat position fields to the corresponding seat container, matching the spec rule "if currently visible".

- [ ] **Step 4: Compile tab changes**

Run:

```powershell
.\gradlew.bat assembleRelease
```

Expected: compile may still fail for missing `LightsTabView.highlightChangedFields` until Task 7 is complete. No `PowerTabView` or `ComfortTabView` highlight method compile errors should remain.

### Task 7: Implement Lights Tab Highlight Mapping

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/LightsTabView.java`

- [ ] **Step 1: Add import**

In `LightsTabView.java`, add:

```java
import java.util.List;
```

- [ ] **Step 2: Add LightsTabView highlight method**

Add this method after `refresh()`:

```java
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
```

- [ ] **Step 3: Compile sheet highlight path**

Run:

```powershell
.\gradlew.bat assembleRelease
```

Expected: `BUILD SUCCESSFUL` unless the next tasks have not yet been applied or a real compile error is introduced.

### Task 8: Remove Floating Dashboard Shake and Preserve Changed Fields for Manager

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/FloatingVehiclePanel.java`

- [ ] **Step 1: Remove shake invocation**

Find the state refresh logic that reads:

```java
        if (!changed.isEmpty()) {
            animatePanelShake();
        }
```

Replace it with no shake call:

```java
        if (!changed.isEmpty()) {
            flashChangedValues(changed);
        }
```

If the existing code already calls `flashChangedValues(changed)` nearby, keep only one call to `flashChangedValues(changed)` and do not call `animatePanelShake()`.

- [ ] **Step 2: Remove field clearing from floating panel**

Delete this line from `FloatingVehiclePanel.java`:

```java
        vehicleState.clearLastChangedFields();
```

`WindowOverlayManager.autoShowStateListener` now copies and clears changed fields once, so the floating panel must not clear them before the manager sees them.

- [ ] **Step 3: Remove unused shake method if imports allow**

If `animatePanelShake()` is no longer referenced, delete the whole method:

```java
    private void animatePanelShake() {
        ...
    }
```

Then remove imports that are only used by the deleted method. Keep animation imports that are still used by `flashBackground` or other panel effects.

- [ ] **Step 4: Verify no shake references remain**

Run:

```powershell
rg -n "animatePanelShake|shakeX|shakeY|Shake" app/src/main/java/com/example/carchat/ui/floatpanel/FloatingVehiclePanel.java
```

Expected: no output.

- [ ] **Step 5: Compile**

Run:

```powershell
.\gradlew.bat assembleRelease
```

Expected: `BUILD SUCCESSFUL`.

### Task 9: Wire FloatingChatViewModel Lifecycle Context

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/FloatingChatViewModel.java`
- Modify: `app/src/test/java/com/example/carchat/ui/floatpanel/FloatingChatViewModelTest.java`

- [ ] **Step 1: Add failing tests for begin/end context**

In `FloatingChatViewModelTest.java`, add mock field:

```java
    @Mock
    private WindowOverlayManager windowOverlayManager;
```

Update `setup()` constructor call:

```java
        viewModel = new FloatingChatViewModel(context, functionCallUseCase, vehicleState, voiceKitManager, windowOverlayManager);
```

Add tests:

```java
    @Test
    public void sendText_startsAndEndsAutoShowContextOnComplete() {
        viewModel.init();
        when(vehicleState.getNavigationChangeVersion()).thenReturn(1);
        viewModel.sendText("打开空调");

        ArgumentCaptor<FunctionCallUseCase.FunctionCallCallback> callbackCaptor =
            ArgumentCaptor.forClass(FunctionCallUseCase.FunctionCallCallback.class);
        verify(functionCallUseCase).execute(
            anyString(), nullable(String.class), eq("打开空调"), eq("text"), eq(false), callbackCaptor.capture());

        verify(windowOverlayManager).beginAutoShowVehicleChanges();

        Message fullMessage = new Message(
            "assistant-1", "session-1", "assistant", "text", "已打开空调", null, System.currentTimeMillis());
        callbackCaptor.getValue().onComplete(fullMessage);

        verify(windowOverlayManager).endAutoShowVehicleChanges();
    }

    @Test
    public void sendText_endsAutoShowContextOnError() {
        viewModel.init();
        when(vehicleState.getNavigationChangeVersion()).thenReturn(1);
        viewModel.sendText("打开空调");

        ArgumentCaptor<FunctionCallUseCase.FunctionCallCallback> callbackCaptor =
            ArgumentCaptor.forClass(FunctionCallUseCase.FunctionCallCallback.class);
        verify(functionCallUseCase).execute(
            anyString(), nullable(String.class), eq("打开空调"), eq("text"), eq(false), callbackCaptor.capture());

        callbackCaptor.getValue().onError("network error");

        verify(windowOverlayManager).endAutoShowVehicleChanges();
    }

    @Test
    public void sendText_endsAutoShowContextOnLlmVideoSearch() {
        viewModel.init();
        when(vehicleState.getNavigationChangeVersion()).thenReturn(1);
        viewModel.sendText("空调滤芯怎么换");

        ArgumentCaptor<FunctionCallUseCase.FunctionCallCallback> callbackCaptor =
            ArgumentCaptor.forClass(FunctionCallUseCase.FunctionCallCallback.class);
        verify(functionCallUseCase).execute(
            anyString(), nullable(String.class), eq("空调滤芯怎么换"), eq("text"), eq(false), callbackCaptor.capture());

        callbackCaptor.getValue().onVideoSearch("空调滤芯更换");

        verify(windowOverlayManager).endAutoShowVehicleChanges();
    }
```

- [ ] **Step 2: Run ViewModel tests to observe expected failure**

Run:

```powershell
.\gradlew.bat testDebugUnitTest --tests "com.example.carchat.ui.floatpanel.FloatingChatViewModelTest"
```

Expected:
- Preferred red result: constructor mismatch or wanted-but-not-invoked verification for `beginAutoShowVehicleChanges`.
- If the known pre-existing `ControlExecutorsTest` compile blocker appears first, record it and continue.

- [ ] **Step 3: Inject WindowOverlayManager**

In `FloatingChatViewModel.java`, add field:

```java
    private final WindowOverlayManager windowOverlayManager;
```

Change constructor signature and body:

```java
    @Inject
    public FloatingChatViewModel(@ApplicationContext android.content.Context appContext,
                                 FunctionCallUseCase functionCallUseCase,
                                 VehicleState vehicleState,
                                 VoiceKitManager voiceKitManager,
                                 WindowOverlayManager windowOverlayManager) {
        this.appContext = appContext;
        this.functionCallUseCase = functionCallUseCase;
        this.vehicleState = vehicleState;
        this.mVoiceKitManager = voiceKitManager;
        this.windowOverlayManager = windowOverlayManager;
    }
```

- [ ] **Step 4: Begin context only for remote LLM path**

In `sendText(String text)`, after API key check passes and before `functionCallUseCase.execute(...)`, add:

```java
        windowOverlayManager.beginAutoShowVehicleChanges();
```

Do not add this call to the local video-search fast path or missing-API-key path.

- [ ] **Step 5: End context on all callback termination paths**

In `onComplete`, before or immediately after `isSending.set(false);`, add:

```java
                    windowOverlayManager.endAutoShowVehicleChanges();
```

In `onError`, before or immediately after `isSending.set(false);`, add:

```java
                    windowOverlayManager.endAutoShowVehicleChanges();
```

In `onVideoSearch`, before or immediately after `isSending.set(false);`, add:

```java
                    windowOverlayManager.endAutoShowVehicleChanges();
```

- [ ] **Step 6: Re-run ViewModel tests**

Run:

```powershell
.\gradlew.bat testDebugUnitTest --tests "com.example.carchat.ui.floatpanel.FloatingChatViewModelTest"
```

Expected:
- Preferred green result: `BUILD SUCCESSFUL`.
- If the same unrelated test compile blocker appears, proceed to final `assembleRelease`.

### Task 10: Final Verification, Manual Checklist, and Commit

**Files:**
- Review all changed files from Tasks 1-9.

- [ ] **Step 1: Check git diff**

Run:

```powershell
git status --short
git diff -- app/src/main/java/com/example/carchat/ui/floatpanel app/src/test/java/com/example/carchat/ui/floatpanel
```

Expected:
- New files: `VehicleControlFieldMapper.java`, `VehicleChangeAutoShowCoordinator.java`, `VehicleControlHighlightAnimator.java`, and two test files.
- Modified files: `WindowOverlayManager.java`, `FloatingChatViewModel.java`, `FloatingChatViewModelTest.java`, `VehicleControlSheet.java`, `PowerTabView.java`, `ComfortTabView.java`, `LightsTabView.java`, `FloatingVehiclePanel.java`.
- No changes to Ark Responses API endpoint code.

- [ ] **Step 2: Required release build**

Run:

```powershell
.\gradlew.bat assembleRelease
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 3: Optional unit-test attempt**

Run:

```powershell
.\gradlew.bat testDebugUnitTest --tests "com.example.carchat.ui.floatpanel.VehicleControlFieldMapperTest" --tests "com.example.carchat.ui.floatpanel.VehicleChangeAutoShowCoordinatorTest" --tests "com.example.carchat.ui.floatpanel.FloatingChatViewModelTest"
```

Expected:
- If unrelated obsolete executor tests are fixed in the branch: `BUILD SUCCESSFUL`.
- If Gradle compiles all unit-test sources and fails in `ControlExecutorsTest`, report that as a pre-existing test-source blocker and include the exact failing class name in the final note. Do not claim unit tests pass unless this command exits 0.

- [ ] **Step 4: Manual verification checklist**

Use a device/emulator with overlay permission:

```text
1. 打开浮窗聊天。
2. 输入“打开空调并调到 22 度”。
3. 观察底部中控面板只弹出一次。
4. 观察舒适区空调开关和温度位置出现浅主色发光与轻微回弹。
5. 不触摸面板，约 3 秒后自动收起。
6. 再次触发车控变化后触摸面板内容，确认 3 秒后不自动收起。
7. 让同一轮回复触发多个车控修改，确认 400ms 合并后只弹一次并高亮多个字段。
8. 在主聊天页面触发同类车控修改，确认不会自动弹出浮窗中控面板。
9. 确认小浮窗仪表盘不再抖动。
```

- [ ] **Step 5: Ask user before commit**

Because `AGENTS.md` requires commit confirmation, ask:

```text
assembleRelease 已通过。是否提交本次车控面板自动弹出实现？
```

- [ ] **Step 6: Commit with Chinese message after user confirms**

Run:

```powershell
git add app/src/main/java/com/example/carchat/ui/floatpanel/VehicleControlFieldMapper.java app/src/main/java/com/example/carchat/ui/floatpanel/VehicleChangeAutoShowCoordinator.java app/src/main/java/com/example/carchat/ui/floatpanel/VehicleControlHighlightAnimator.java app/src/main/java/com/example/carchat/ui/floatpanel/WindowOverlayManager.java app/src/main/java/com/example/carchat/ui/floatpanel/FloatingChatViewModel.java app/src/main/java/com/example/carchat/ui/floatpanel/VehicleControlSheet.java app/src/main/java/com/example/carchat/ui/floatpanel/PowerTabView.java app/src/main/java/com/example/carchat/ui/floatpanel/ComfortTabView.java app/src/main/java/com/example/carchat/ui/floatpanel/LightsTabView.java app/src/main/java/com/example/carchat/ui/floatpanel/FloatingVehiclePanel.java app/src/test/java/com/example/carchat/ui/floatpanel/VehicleControlFieldMapperTest.java app/src/test/java/com/example/carchat/ui/floatpanel/VehicleChangeAutoShowCoordinatorTest.java app/src/test/java/com/example/carchat/ui/floatpanel/FloatingChatViewModelTest.java
git commit -m "实现浮窗车控面板自动弹出反馈"
```

Expected: commit succeeds with a Chinese commit message.

## Self-Review Checklist

- Spec coverage:
  - 浮窗 LLM 上下文：Task 3 + Task 9。
  - 主聊天不触发：Task 9 只在 `FloatingChatViewModel` 管理上下文。
  - 实际修改才弹出：Task 3 只监听 `VehicleState.lastChangedFields`，Task 1 过滤可见字段。
  - 多修改合并一次：Task 2 的 400ms `MERGE_DELAY_MS`。
  - 已打开面板不重复弹出：Task 2 `isSheetShowing()` 分支。
  - 3 秒自动收起与触摸取消：Task 2 + Task 3 + Task 4。
  - 变更项发光和轻微回弹：Task 5 + Task 6 + Task 7。
  - 去掉仪表盘抖动：Task 8。
  - `assembleRelease` 提交前验证：Task 10。
- Placeholder scan:
  - 计划中没有未定义实现内容、空泛异常处理要求或跨任务省略说明。
  - Known unrelated unit-test blocker is explicitly named and does not replace the required release build.
- Type/signature consistency:
  - `VehicleControlSheet.highlightChangedFields(List<String>)` matches tab methods.
  - `WindowOverlayManager.beginAutoShowVehicleChanges()` / `endAutoShowVehicleChanges()` matches `FloatingChatViewModel` calls.
  - Coordinator `Scheduler`, `Cancellable`, and `Actions` signatures match tests and Android wiring.
