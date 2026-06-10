# 车辆控制中心扁平化改造设计

## 目标

将车辆控制中心从 4 Tab 切换模式改为单屏 3 区段平铺滚动模式，精简交互选项，统一 UI 风格为分段按钮（segment button）。

## 变更概览

| 类别 | 改动 |
|------|------|
| UI 布局 | TabLayout 切换 → ScrollView 平铺 3 区段 |
| 门窗 Tab | 删除，对应 SET 工具移除，QUERY 工具保留 |
| 选项精简 | 所有子栏目最多 3 选项，统一用分段按钮 |
| 座椅 | 删除位置移动 UI 和控制能力，保留加热 |

---

## 一、UI 布局结构

`sheet_vehicle_control.xml` 重构：

- 去掉 `TabLayout` + `FrameLayout` 容器
- 改为 `ScrollView` → 垂直 `LinearLayout`
- 三个区段依次排列，用分割线分隔
- 每个区段 = **标题 (14sp bold)** + 子栏目行集合
- 每行 = **标签 (weight=1)** + 2~3 个分段按钮

分段按钮样式复用 `bg_toggle_active` / `bg_toggle_inactive`（白色文字/灰色文字）。

---

## 二、各区段详细设计

### 动力区

| 子栏目 | 形式 | 说明 |
|--------|------|------|
| 电池仪表盘 | `VehicleGaugeView` (56dp) | 只读，缩小适配平铺 |
| 续航里程 | 文字 | 只读 |
| 胎压 | 文字 | 只读 |
| 驾驶模式 | ECO / 标准 (segment) | 2 选项 |

### 舒适区

| 子栏目 | 选项 | 形式 |
|--------|------|------|
| 空调开关 | 关 / 开 | segment (原 Switch) |
| 温度 | - / 数值°C / + | 保留加减按钮 |
| 模式 | 自动 / 制冷 / 制热 | segment (原 Spinner，去掉通风) |
| 风量 | 低(1) / 中(4) / 高(7) | segment (原 +/-，3 档) |
| 主驾加热 | 关(0) / 低(1) / 高(3) | segment (原 +/-，3 档) |
| 副驾加热 | 关(0) / 低(1) / 高(3) | segment (原 +/-，3 档) |
| 后排 | 只读文字 | 不变 |
| 吸顶屏 | 关 / 开 | segment (原 Switch) |
| 音效 | 关闭 / 白噪音 / 海浪 | segment (原 Spinner，3 项) |

已删除项：主驾位置、副驾位置。

### 灯光区

| 子栏目 | 选项 | 形式 |
|--------|------|------|
| 近光 | 关 / 开 | segment |
| 远光 | 关 / 开 | segment |
| 雾灯 | 关 / 开 | segment |
| 示宽灯 | 关 / 开 | segment |
| 车内灯 | 关 / 开 | segment |
| 双闪 | 关 / 开 | segment |
| 氛围灯·颜色 | 关闭 / 红 / 蓝 | segment (原 7 色，减至 3) |
| 氛围灯·模式 | 静态 / 呼吸 / 渐变 | segment (不变) |

---

## 三、Java 文件变更

### 修改

| 文件 | 改动内容 |
|------|----------|
| `VehicleControlSheet.java` | 去掉 TabLayout 逻辑，改为 ScrollView + 3 区段直接渲染；移除 DoorsTabView 引用 |
| `PowerTabView.java` | 缩小仪表盘尺寸 (80→56dp)，适应平铺布局 |
| `ComfortTabView.java` | 所有 Switch/Spinner/+/- 替换为分段按钮；温度保留 +/-；删除位置行；音效选项改为 3 项 |
| `LightsTabView.java` | 氛围灯颜色从 7 选项减为 3 选项 (关闭/红/蓝) |
| `ToolModule.java` | 取消 `door_control`、`window_control`、`wiper_control`、`mirror_control` 注册及构造函数参数注入；修改 `seat_control` schema 移除 `move_forward`/`move_back`/`flatten`/`restore` |
| `SeatControlExecutor.java` | 移除位置移动相关 action 处理逻辑 |
| `FloatingVehiclePanel.java` | 删除车门状态行（tvDoor）相关代码 |

### 删除

| 文件 | 原因 |
|------|------|
| `DoorsTabView.java` | 门窗 Tab 已删除 |
| `DoorControlExecutor.java` | SET 工具移除 |
| `WindowControlExecutor.java` | SET 工具移除 |
| `WiperControlExecutor.java` | SET 工具移除 |
| `MirrorControlExecutor.java` | SET 工具移除 |

### 保留

- 所有 QUERY 工具执行器：`QueryDoorStatusExecutor`、`QueryWindowStatusExecutor`、`QueryWiperStatusExecutor`、`QueryMirrorStatusExecutor`
- `VehicleState.java` — 车门/车窗状态数据仍在内存中

---

## 四、资源文件变更

| 文件 | 操作 |
|------|------|
| `sheet_vehicle_control.xml` | 重写：ScrollView + 3 区段 |
| `sheet_tab_doors.xml` | 删除 |
| `sheet_tab_power.xml` | 修改：缩小仪表盘 |
| `sheet_tab_comfort.xml` | 重写：全部 segment 按钮 + 温度 +/- |
| `sheet_tab_lights.xml` | 修改：氛围灯颜色 7→3 |
| `float_vehicle_panel.xml` | 删除车门状态行 |
| `strings.xml` | 不需要修改（现有字符串继续使用） |

---

## 五、不变部分

- 现有颜色系统、主题
- 所有 QUERY 工具注册
- `VehicleState` 状态模型
- 浮动面板其余部分（电池、空调、音乐、导航）
- API 通信、消息流

---

## 六、编译验证

完成所有代码变更后，运行 `.\gradlew.bat assembleRelease` 验证编译通过。
