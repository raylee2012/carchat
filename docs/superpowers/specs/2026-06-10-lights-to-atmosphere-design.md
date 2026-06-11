# 灯光Tab改为氛围Tab + 吸顶屏音效移动设计

## 目标

1. 删除灯光 Tab 中的 6 个灯光开关（近光/远光/雾灯/示宽灯/车内灯/双闪）
2. 将舒适 Tab 中的吸顶屏和音效移至灯光 Tab
3. 灯光 Tab 更名为"氛围"

---

## 一、氛围区内容

| 子栏目 | 选项 | 形式 |
|--------|------|------|
| 吸顶屏 | 关 / 开 | segment |
| 音效 | 关闭 / 白噪音 / 海浪 | segment |
| 氛围灯·颜色 | 关闭 / 红 / 蓝 | segment |
| 氛围灯·模式 | 静态 / 呼吸 / 渐变 | segment |

---

## 二、舒适区内容（变更后）

| 子栏目 | 选项 |
|--------|------|
| 空调开关 | 关 / 开 |
| 温度 | - / 数值 / + |
| 模式 | 自动 / 制冷 / 制热 |
| 风量 | 低 / 中 / 高 |
| 主驾加热 | 关 / 低 / 高 |
| 副驾加热 | 关 / 低 / 高 |

---

## 三、工具变更（与门窗一致：删 SET 保 QUERY）

| 操作 | 文件 |
|------|------|
| 删除 | `LightControlExecutor.java` |
| ToolModule | 取消 `light_control` 注册及构造函数参数注入 |
| 保留 | `query_light_status` 工具和 `QueryLightStatusExecutor` |
| 保留 | `ambient_light_control` 工具和 `AmbientLightControlExecutor` |

---

## 四、文件变更清单

| 文件 | 操作 |
|------|------|
| `LightsTabView.java` | 重写：去掉 6 灯，加入吸顶屏和音效 |
| `sheet_tab_lights.xml` | 重写布局 |
| `ComfortTabView.java` | 删除吸顶屏和音效相关代码 |
| `sheet_tab_comfort.xml` | 删除吸顶屏和音效行 |
| `sheet_vehicle_control.xml` | 第三列标题 `tvLightsTitle` text 改为"氛围" |
| `LightControlExecutor.java` | 删除 |
| `ToolModule.java` | 取消 `light_control` 注册 |

---

## 五、不变部分

- `VehicleState.java` — 灯光状态数据保留，query_light_status 仍可用
- 其余工具和 UI 不变
