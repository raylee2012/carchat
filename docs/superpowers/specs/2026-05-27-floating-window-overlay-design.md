# 悬浮窗改为系统级 Overlay 设计

**日期**: 2026-05-27  
**主题**: 将车控悬浮窗从 Activity 内 View 改为独立系统悬浮窗，后台仍可见

---

## 1. 背景

当前 `FloatingVehiclePanel` 是 MainActivity 布局内的一个 View，跟随 Activity 生命周期。当 app 退到后台时悬浮窗消失。

需求：悬浮窗改为系统级 Overlay（WindowManager），脱离 Activity 生命周期，后台依然可见。抽屉 `VehicleControlSheet` 同步改造。

---

## 2. 设计决策

| 要点 | 决定 |
|------|------|
| 显示方式 | `WindowManager.addView()` 系统级叠加，`TYPE_APPLICATION_OVERLAY` |
| 小窗/抽屉关系 | 互斥切换：展开时关小窗显抽屉，关抽屉恢复小窗 |
| 初始化 | App 启动时初始化，默认隐藏，车图标切换显隐 |
| 保活策略 | `WindowOverlayService`（`START_STICKY`），无前台通知 |
| 抽屉实现 | 自定义 View + `TranslationY` 动画，取消 `BottomSheetDialogFragment` |

---

## 3. 架构与生命周期

```
App启动
  └→ CarChatApp.onCreate()
       └→ startService(WindowOverlayService)
            └→ onCreate() → WindowOverlayManager.init()
                 ├→ WindowManager.addView(小窗) — GONE
                 ├→ WindowManager.addView(遮罩) — GONE
                 ├→ WindowManager.addView(抽屉) — GONE
                 └→ 注册 VehicleState 监听器

车图标点击 → MainActivity.toggleCarPanel()
  └→ overlayManager.togglePanel()
       ├→ State.HIDDEN → PANEL_SHOWN (小窗 VISIBLE)
       └→ State.PANEL_SHOWN → HIDDEN (小窗 GONE)

展开控制 → overlayManager.showSheet()
  ├→ 小窗 GONE
  ├→ 遮罩 VISIBLE
  └→ 抽屉 animateIn (TranslationY → 0)

关闭抽屉 → overlayManager.hideSheet()
  ├→ 抽屉 animateOut → GONE
  ├→ 遮罩 GONE
  └→ 小窗 VISIBLE

App退出
  └→ Service.onDestroy() → overlayManager.release()
       ├→ WindowManager.removeView(小窗/遮罩/抽屉)
       └→ VehicleState 移除监听器
```

### WindowOverlayManager 状态机

```
         togglePanel()
HIDDEN ────────────────→ PANEL_SHOWN
  ↑                           │
  │ togglePanel()             │ showSheet()
  │                           ↓
  └────────────────────── SHEET_SHOWN
              hideSheet()
```

---

## 4. 文件清单

| 文件 | 操作 | 说明 |
|------|------|------|
| `ui/floatpanel/WindowOverlayManager.java` | **新建** | 管理小窗+抽屉两个 View 的状态切换 |
| `ui/floatpanel/WindowOverlayService.java` | **新建** | Service，管理 WindowManager 生命周期 |
| `ui/floatpanel/FloatingVehiclePanel.java` | **重写** | 改为纯 View 创建+数据绑定，不管理显隐 |
| `ui/floatpanel/VehicleControlSheet.java` | **重写** | 取消 BottomSheetDialogFragment，改为自定义 View |
| `ui/MainActivity.java` | **修改** | toggleCarPanel 简化为调用 Manager |
| `CarChatApp.java` | **修改** | 启动时发 startService |
| `AndroidManifest.xml` | **修改** | 新增 SYSTEM_ALERT_WINDOW 权限 + Service 注册 |

---

## 5. WindowOverlayManager 接口

```java
@Singleton
public class WindowOverlayManager {
    enum State { HIDDEN, PANEL_SHOWN, SHEET_SHOWN }

    void init(Context context);
    void release();
    void togglePanel();
    void showSheet();
    void hideSheet();
    void updateData();
    boolean isPanelShowing();
    State getState();
}
```

- `init()` 创建 3 个 View 并 addView，默认全部 GONE
- `release()` removeView + 清理监听器
- `showSheet()` 和 `hideSheet()` 通过 ObjectAnimator 做抽屉 Y 轴位移（250ms）
- 遮罩全屏 `#80000000`，点击触发 `hideSheet()`
- 抽屉容器 `MATCH_PARENT × 65%屏高`，`gravity=BOTTOM`

---

## 6. FloatingVehiclePanel 改造

删除 `init(ViewGroup parent)` 和相关显隐方法，改为：

```java
FloatingVehiclePanel(Context, VehicleState)
View createView();                  // inflate + 返回 View
void attach();                      // 注册 VehicleState 监听器
void detach();                      // 清理
void bindData();                    // 不变
void setOnExpandListener(Runnable);
void setOnCloseListener(Runnable);
```

- 拖拽边界检测改用屏幕尺寸（不再依赖 parentLayout）
- bindData/flashView/animateTextChange 逻辑不变
- `show()/hide()/toggle()` 删除，由 Manager 统一管理 visibility

---

## 7. VehicleControlSheet 改造

取消 `BottomSheetDialogFragment`：

```java
public class VehicleControlSheet {
    View createView();                        // inflate sheet_vehicle_control
    void attach(VehicleState state);          // 注册监听器
    void detach();
    void setOnDismissListener(Runnable);
    void animateIn();                         // TranslationY → 0
    void animateOut(Runnable onEnd);          // TranslationY → 屏高
}
```

布局结构（由 Manager 管理，非 inflate 产出）：
```
WindowManager
  ├── 遮罩 (MATCH_PARENT × MATCH_PARENT, #80000000, GONE)
  └── Sheet Container (MATCH_PARENT × 65%屏高, BOTTOM, GONE)
       └── createView() 产出
            ├── 标题栏 "车辆控制中心" + ✕
            ├── TabLayout (动力/门窗/舒适/灯光)
            └── FrameLayout (4 个 TabView)
```

4 个 TabView 完全复用，不需要改动。

---

## 8. Service 与 Manifest

### WindowOverlayService
```java
@AndroidEntryPoint
public class WindowOverlayService extends Service {
    @Inject WindowOverlayManager manager;

    @Override public void onCreate() { manager.init(this); }
    @Override public int onStartCommand(Intent, int, int) { return START_STICKY; }
    @Override public IBinder onBind(Intent) { return null; }
    @Override public void onDestroy() { manager.release(); }
}
```

### Manifest 新增
```xml
<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />
<service android:name=".ui.floatpanel.WindowOverlayService"
    android:exported="false" />
```

### 权限处理
- `WindowOverlayManager.init()` 检测 `Settings.canDrawOverlays()`
- 未授权时不创建悬浮窗
- 首次点击车图标检测权限，未授权则跳转 `ACTION_MANAGE_OVERLAY_PERMISSION`

---

## 9. MainActivity & CarChatApp

### MainActivity 简化
删除 `FloatingVehiclePanel vehiclePanel` 字段和所有 panel 创建/初始化代码：
```java
@Inject WindowOverlayManager overlayManager;

public void toggleCarPanel() {
    if (!Settings.canDrawOverlays(this)) {
        startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:" + getPackageName())));
        return;
    }
    overlayManager.togglePanel();
}
```

### CarChatApp
```java
@Override public void onCreate() {
    super.onCreate();
    startService(new Intent(this, WindowOverlayService.class));
}
```

---

## 10. 边界与测试

| 场景 | 处理 |
|------|------|
| 悬浮窗权限未授予 | init 不创建 View，车图标点击引导授权 |
| Service 被 kill 自动重启 | START_STICKY + CarChatApp.onCreate 重发 |
| 抽屉展开时收到 togglePanel | 关闭抽屉，不显示小窗 |
| 抽屉动画中重复点击 | isAnimating flag 忽略 |
| 超出屏幕边界 | drag clamp 到 DisplayMetrics |
| 配置变化（语言/主题） | onConfigurationChanged 中刷新颜色 |

测试：状态机单元测试 + compile Release 验证 + 手动权限/切换/后台/动画场景。

---

*设计完成。*
