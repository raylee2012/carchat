# 音乐播放与导航工具设计

**日期**: 2026-05-27  
**主题**: 新增播放音乐和导航两个车辆工具，浮窗结构化展示

---

## 1. 背景

现有车控面板覆盖了动力、门窗、舒适、灯光四类控制，但缺少车载娱乐和导航相关的工具。本次新增两个结构化工具，信息仅在浮窗展示，不进入底部控制面板。

---

## 2. 数据模型

在 `VehicleState` 中新增字段：

### 2.1 音乐

| 字段 | 类型 | 默认 | 说明 |
|------|------|------|------|
| `songName` | String | `null` | 歌曲名，为空时默认 "晴天" |
| `artist` | String | `null` | 歌手，为空时默认 "周杰伦" |
| `isPlaying` | boolean | `false` | 播放中 |

```java
public boolean hasMusic() {
    return isPlaying;
}

public String getMusicText() {
    String song = (songName != null && !songName.isEmpty()) ? songName : "晴天";
    String art = (artist != null && !artist.isEmpty()) ? artist : "周杰伦";
    return "🎵 " + song + " — " + art;
}
```

### 2.2 导航

| 字段 | 类型 | 默认 | 说明 |
|------|------|------|------|
| `destination` | String | `null` | 目的地 |
| `distance` | String | `null` | 距离，为空时默认 "5.8km" |
| `eta` | String | `null` | 预计时长，为空时默认 "15min" |

```java
public boolean hasNavi() {
    return destination != null && !destination.isEmpty();
}

public String getNaviText() {
    String dist = (distance != null && !distance.isEmpty()) ? distance : "5.8km";
    String time = (eta != null && !eta.isEmpty()) ? eta : "15min";
    return "🧭 " + destination + " · " + dist + " · " + time;
}
```

所有 setter 均调用 `markChanged()` + `notifyStateChanged()`。

---

## 3. 工具定义

### 3.1 `play_music`

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `action` | `"play"` / `"stop"` | 是 | 播放或停止 |
| `song_name` | string | 否 | 歌曲名，为空默认 "晴天" |
| `artist` | string | 否 | 歌手，为空默认 "周杰伦" |

Sensitivity: LOW, Mode: SILENT

### 3.2 `navigation`

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `action` | `"start"` / `"stop"` | 是 | 开始或停止导航 |
| `destination` | string | start 时必填 | 目的地 |
| `distance` | string | 否 | 静 `5.8km`，为空默认 "5.8km" |
| `eta` | string | 否 | 预计时长，为空默认 "15min" |

Sensitivity: LOW, Mode: SILENT

---

## 4. 浮窗展示

浮窗右侧文本区从 3 行扩展为最多 5 行（音乐和导航行默认 `GONE`）：

```
┌──────────────────────────────┐
│  车辆状态                  ✕  │
├──────────────────────────────┤
│  [🔋78%]  续航 320km          │
│          空调 关闭             │
│          车门 全部已锁         │
│          🎵 晴天 — 周杰伦      │  ← hasMusic() 时显示
│          🧭 天安门 · 5.2km · 12min │ ← hasNavi() 时显示
├──────────────────────────────┤
│  [展开控制 ▼]                 │
└──────────────────────────────┘
```

| 条件 | 行为 |
|------|------|
| `hasMusic() == false` | `tvMusic.setVisibility(GONE)` |
| `hasMusic() == true` | 显示 `getMusicText()`（用默认值补齐缺失字段） |
| `hasNavi() == false` | `tvNavi.setVisibility(GONE)` |
| `hasNavi() == true` | 显示 `getNaviText()`（用默认值补齐缺失字段） |

**导航展示示例**：

| AI 传入 | 浮窗 |
|---------|------|
| dest=天安门, dist=5.2km, eta=12min | `🧭 天安门 · 5.2km · 12min` |
| dest=天安门 | `🧭 天安门 · 5.8km · 15min` |
| dest=天安门, dist=8km | `🧭 天安门 · 8km · 15min` |
| action=stop | `hasNavi()=false`，隐藏 |

**音乐展示示例**：

| AI 传入 | 浮窗 |
|---------|------|
| song=晴天, artist=周杰伦 | `🎵 晴天 — 周杰伦` |
| song=吻别, artist=张学友 | `🎵 吻别 — 张学友` |
| song=null, artist=张学友 | `🎵 晴天 — 张学友` |
| song=吻别, artist=null | `🎵 吻别 — 周杰伦` |
| song=null, artist=null | `🎵 晴天 — 周杰伦` |

- CardView 高度改为 `wrap_content` 自适应
- 音乐行和导航行复用跑马灯效果（`singleLine` + `ellipsize="marquee"` + `setSelected(true)`）
- 音乐/导航信息不进入底部控制面板

---

## 5. 文件清单

| 文件 | 操作 | 说明 |
|------|------|------|
| `domain/model/VehicleState.java` | 修改 | 新增 6 个字段 + getter/setter + `hasMusic()`/`hasNavi()` |
| `usecase/executors/PlayMusicExecutor.java` | 新建 | 实现 ToolExecutor，解析 action 参数 |
| `usecase/executors/NavigationExecutor.java` | 新建 | 实现 ToolExecutor，解析 action 参数 |
| `di/ToolModule.java` | 修改 | 注册两个新工具，注入 Executor |
| `res/layout/float_vehicle_panel.xml` | 修改 | 新增 tvMusic、tvNavi，高度改 wrap_content |
| `ui/floatpanel/FloatingVehiclePanel.java` | 修改 | bindViews + bindData 控制显隐 |

---

## 6. 数据流

```
用户说 "播放周杰伦的晴天"
  → API 返回 play_music function_call { action: "play", song_name: "晴天", artist: "周杰伦" }
  → PlayMusicExecutor.execute()
  → vehicleState.setSongName("晴天"), setArtist("周杰伦"), setPlaying(true)
  → notifyStateChanged()
  → FloatingVehiclePanel.bindData()
  → tvMusic.setVisibility(VISIBLE)
  → tvMusic.setText("🎵 晴天 — 周杰伦")

用户说 "停止播放"
  → PlayMusicExecutor.execute({ action: "stop" })
  → vehicleState.setPlaying(false)
  → notifyStateChanged()
  → FloatingVehiclePanel.bindData()
  → tvMusic.setVisibility(GONE)
```
