# 充电自主规划

**日期**: 2026-06-04
**状态**: 设计中

---

## 1. 目标

用户查询电量或发起导航时，电量 < 25% 自动执行：GPS 定位 → 高德 POI 搜最近充电站 → 切换 ECO 模式 → 生成导航卡片引导用户前往充电站。

---

## 2. 推理链

```
用户: "还剩多少电量" 或 "导航去XXX"
  │
  ├─ LLM 调用 query_battery_status → 电量 15%
  │
  ├─ LLM 判断 15% < 25%，自动执行:
  │   ├─ query_location → GPS 坐标 + 最近充电站
  │   ├─ set_drive_mode(mode="eco") → 切换 ECO
  │   └─ navigation(start, 充电站 lat/lon) → 导航卡片
  │
  └─ LLM 回复 + 导航卡片 + 悬浮窗 TTS
```

---

## 3. 新增组件

### 3.1 VehicleState.ecoMode
- 布尔字段，默认 false
- getEcoMode() / setEcoMode(boolean)
- 通知变更

### 3.2 LocationProvider (Hilt @Singleton)
- 封装 `LocationManager.getLastKnownLocation(GPS_PROVIDER)`
- 返回 WGS-84 (lng, lat)
- GPS 未就绪返回 null + 提示

### 3.3 AmapApiService (Hilt @Singleton)
- OkHttp 封装高德 POI 周边搜索
- 接口: `GET https://restapi.amap.com/v3/place/around?key={key}&location={lng},{lat}&types=011900&radius=50000&coordsys=gps&sortrule=distance`
- 返回最近充电站信息

### 3.4 query_location 工具
- 调用 LocationProvider + AmapApiService
- 返回: "坐标 {lng},{lat} · 最近充电站: {name} · {distance}m · {address}"
- 各项失败返回对应错误

### 3.5 set_drive_mode 工具
- 参数: `mode` (eco/normal/sport)
- Executor 写 VehicleState.ecoMode
- 幂等处理

### 3.6 ApiKeyManager + 设置页
- 新增 `KEY_AMAP_API_KEY` 存储高德 Key
- 设置页新增输入框

---

## 4. 提示词规则

```
【充电规划规则】
当用户查询电量或发起导航时，如果电量低于25%，你必须：
1. 调用 query_location 获取当前位置和最近充电站
2. 调用 set_drive_mode(mode="eco") 切换为ECO模式
3. 如果找到充电站，调用 navigation 工具规划到充电站的路线
4. 汇总回复用户：电量、位置、充电站距离、已切换ECO
```

---

## 5. 边界与容错

| 场景 | 处理 |
|---|---|
| GPS 无信号 | query_location 返回错误，LLM 告知用户 |
| 高德 Key 未配置 | query_location 返回"未配置高德Key" |
| 周边无充电站 | 返回"周边无充电站"，LLM 提醒电量低 |
| ECO 已开启 | set_drive_mode 返回"已在ECO模式" |
| mode 参数非法 | 返回错误信息 |

---

## 6. 权限

- `ACCESS_FINE_LOCATION` — Manifest 声明 + 运行时检查

---

## 7. 不改什么

- TTS — 悬浮窗已有
- 导航卡片 — 复用 navi_confirm
- 旧充电提醒规则 — 废弃
