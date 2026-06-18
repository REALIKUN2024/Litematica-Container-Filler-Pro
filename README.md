<div align="center">
  <img src="src/main/resources/assets/litematica_container_filler/icon.png" width="128" height="128" alt="Mod Icon">
  <h1>投影容器填充机（Litematica Container Filler）</h1>
  <h3>v0.9.4</h3>
</div>

一个围绕投影原理图（Litematica）设计的容器填充辅助模组，用于将原理图中的容器内容还原到实际世界中。

---

## 运行依赖

| 模组 | 要求 |
|------|------|
| Minecraft | 1.21.3 ~ 1.21.4 |
| Fabric Loader | >= 0.15.11 |
| Fabric API | 0.119.4+ |
| MaLiLib | 1.21.4-0.23.5+ |
| Litematica | 1.21.4-0.21.6+ |
| Java | >= 21 |

### 可选前置

| 模组 | 作用 |
|------|------|
| **Chest Tracker** | 箱子追踪库存（v0.9.4 新增功能依赖） |
| **Where Is It** | Chest Tracker 搜索 API，随 Chest Tracker 自动安装 |
| QuickShulker | 从潜影盒快速提取物品 |
| ModMenu | 在 ModMenu 中显示配置界面 |

---

## 核心功能

- **基于投影的容器填充**——根据原理图中记录的容器内容，对实际容器进行逐槽位填充。
- **准星模式 / 范围模式**——可针对单个容器或批量处理区域内容器；支持手动触发和持续填充。
- **材料列表生成**——可生成当前投影所需的容器填充材料列表。
- **材料替换**——支持自定义替换规则（如 `minecraft:stick#name1 -> minecraft:glass#name2`），实现统一材料替代填充。
- **可视化辅助**——高亮显示容器填充状态（未填充/部分/已满/错误）。
- **背包满处理**——支持"背包满时停止"或"丢弃多余物品为掉落物"两种处理方式。

---

## 新增功能（v0.9.4）：箱子追踪集成

将 Litematica 选区内的容器物品**批量记录**到 Chest Tracker 数据库，支持**远程搜索并取出物品**。

### 配置项

打开配置界面（默认 `L,C`）：

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| **enableChestTracker** | `false` | 箱子追踪集成总开关 |
| **cloudInventory** | `false` | 允许远程交互容器 |
| **autoInventory** | `false` | 加入服务器时自动检测远程交互能力 |
| **inventoryList** | `["minecraft:chest"]` | 库存白名单——只记录这些方块类型 |
| **storeOrderly** | `false` | 取出的物品用完后自动归还 |

### 热键（需自行绑定）

| 热键 | 功能 |
|------|------|
| **添加填充器库存** | 扫描 Litematica 选区内所有白名单容器并记录 |
| **清空填充器库存** | 删除所有已记录的库存数据 |
| **容器内容同步** | 将看向的容器内容复制到选区内所有同类型容器 |
| **上一个/下一个/删除** | Chest Tracker 界面内翻页和删除条目（仅 GUI 上下文） |

---

## 功能详解

### 1. 添加填充器库存

1. 加载 Litematica 投影，确保已创建选区
2. 在 `inventoryList` 设置要记录的容器类型（支持标签如 `#minecraft:shulker_boxes`，支持逗号分隔多个类型）
3. 开启 `enableChestTracker`
4. 按下**"添加填充器库存"**热键
5. 模组自动逐个打开选区内容器并记录物品 → 完成后提示"填充器库存添加完成"
6. 打开 Chest Tracker 界面可查看名为 `{服务器名}-filler` 的库存

### 2. 远程搜索并取用物品

当填充器缺少物品时自动流程：
```
缺物品 → 搜索填充器库存 → 找到匹配 → 远程打开容器 → 取出物品 → 完成填充 → 归还剩余
```

- 单人游戏自动可用；服务器需 Servux 或 OP 权限
- 打开 `cloudInventory` 后生效
- 开启 `autoInventory` 可自动检测服务器是否支持

### 3. 管理库存

- **清空全部**：按"清空填充器库存"热键
- **删除单个**：在 Chest Tracker UI 中按"删除"热键
- **破坏方块时自动清理**：若 Chest Tracker 设置中开启"破坏时移除"

### 4. 容器内容同步

1. 看向一个作为模板的容器，按"容器内容同步"热键
2. 模组扫描选区内所有同类型容器
3. 逐个打开，按模板调整物品摆放
4. 再按热键可取消，完成后显示"同步完成"

---

## Chest Tracker 界面增强

- **拼音搜索**：输入拼音匹配中文物品名（如 `xiangmu` → "橡木"）
- **潜影盒嵌套搜索**：搜索物品时自动匹配潜影盒内部存储
- **E 键关闭**：按背包键直接关闭 Chest Tracker 界面

---

## 常见问题

**Q: 按"添加填充器库存"没反应？**
→ 检查是否加载了投影且有选区、`enableChestTracker` 是否开启、`inventoryList` 方块名是否正确。

**Q: 远程开容器失败？**
→ 服务器可能没有 Servux 且你不是 OP；单人游戏中应正常。

**Q: 库存数据丢失？**
→ 数据存于 `.minecraft/config/chesttracker/`，异常退出可能未保存。

**Q: 如何只记录箱子？**
→ `inventoryList` 中只保留 `minecraft:chest`。

---

## 适用场景

- 单物品/多物品分类器搭建
- 编码全物品仓库
- 大规模仓储系统复制
- 高速熔炉阵列清理
- 需要精确控制容器内容结构的红石装置

---

<div align="center">Made by MimicEnzymes</div>
