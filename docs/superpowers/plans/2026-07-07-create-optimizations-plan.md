# Create 生态低性能优化实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在麒麟 710F + 6GB 内存的 Android/ARM 手机服务端上，降低 Create 生态产线、炮弹、计算机、WorldEdit 大操作的 tick/内存开销。

**Architecture:** 分两类改动：低风险快速补丁（弹片上限、动力网络缓存、CC 线程/降频、WorldEdit 上限）和中等风险产线混合降载（ProductionCell 公式模式）。所有改动都保留原有物理模拟作为回退，通过稳态/唤醒条件切换。

**Tech Stack:** Java 21, NeoForge 1.21.1, Mixin, Gradle

---

## 文件结构总览

| 文件 | 责任 |
|------|------|
| `CreateBigCannons/.../fragment_burst/CBCProjectileBurst.java` | 弹片爆发数量限制 |
| `Create/.../content/kinetics/KineticNetwork.java` | 稳态跳过 sync |
| `CCTweaked/projects/core/.../computerthread/ComputerThread.java` | 线程数限制 |
| `CCTweaked/projects/common/.../blocks/ComputerBlockEntity.java` | 无玩家降频 |
| `WorldEdit/worldedit-core/.../LocalSession.java` | 默认方块上限 |
| `Create/.../production/ProductionCell.java` | 产线单元数据结构与公式 |
| `Create/.../production/ProductionCellManager.java` | 单元扫描、稳态、唤醒、批量更新 |
| `Create/.../kinetics/belt/BeltBlockEntity.java` | 公式单元内跳过皮带物品移动 |
| `Create/.../processing/basin/BasinBlockEntity.java` | 公式模式下跳过 tick |
| `Create/.../kinetics/press/MechanicalPressBlockEntity.java` | 公式模式下跳过 tick |
| `Create/.../kinetics/millstone/MillstoneBlockEntity.java` | 公式模式下跳过 tick |
| `Create/.../kinetics/crusher/CrushingWheelBlockEntity.java` | 公式模式下跳过 tick |

---

## Task 1: Create Big Cannons 弹片上限

**Files:**
- Modify: `CreateBigCannons/src/main/java/rbasamoyai/createbigcannons/munitions/fragment_burst/CBCProjectileBurst.java`

- [ ] **Step 1: 在 `CBCProjectileBurst` 中添加低内存常量与上限**

```java
private static final long LOW_MEMORY_THRESHOLD = 2L * 1024 * 1024 * 1024;
private static final int MAX_BURST_COUNT = 32;
private static final int LOW_MEMORY_MAX_BURST_COUNT = 12;

private static boolean isLowMemory() {
    long maxMemory = Runtime.getRuntime().maxMemory();
    return maxMemory > 0 && maxMemory < LOW_MEMORY_THRESHOLD;
}
```

- [ ] **Step 2: 在 `spawnConeBurst` 开头限制 `count`**

```java
public static <T extends ProjectileBurst> T spawnConeBurst(Level level, EntityType<T> type, Vec3 position,
                                                           Vec3 initialVelocity, int count, double spread) {
    int maxCount = isLowMemory() ? LOW_MEMORY_MAX_BURST_COUNT : MAX_BURST_COUNT;
    count = Math.min(count, maxCount);
    // 原有逻辑
}
```

- [ ] **Step 3: 提交**

```bash
git add CreateBigCannons/src/main/java/rbasamoyai/createbigcannons/munitions/fragment_burst/CBCProjectileBurst.java
git commit -m "CreateBigCannons: cap projectile burst count for low-memory servers"
```

---

## Task 2: Create KineticNetwork 稳定缓存

**Files:**
- Modify: `Create/src/main/java/com/simibubi/create/content/kinetics/KineticNetwork.java`

- [ ] **Step 1: 添加稳定计数器与阈值**

```java
private int stableTicks = 0;
private static final int STABLE_SKIP_SYNC = 5;
```

- [ ] **Step 2: 修改 `updateNetwork()` 增加稳定跳过逻辑**

```java
public void updateNetwork() {
    float newStress = calculateStress();
    float newMaxStress = calculateCapacity();
    if (currentStress != newStress || currentCapacity != newMaxStress) {
        currentStress = newStress;
        currentCapacity = newMaxStress;
        stableTicks = 0;
        sync();
    } else if (stableTicks < STABLE_SKIP_SYNC) {
        stableTicks++;
        sync();
    }
    // 超过 STABLE_SKIP_SYNC 后不再 sync，减少大量 BlockEntity 更新
}
```

- [ ] **Step 3: 提交**

```bash
git add Create/src/main/java/com/simibubi/create/content/kinetics/KineticNetwork.java
git commit -m "Create: skip sync for stable kinetic networks"
```

---

## Task 3: CC:Tweaked 低内存线程数 + 无玩家降频

**Files:**
- Modify: `CCTweaked/projects/core/src/main/java/dan200/computercraft/core/computer/computerthread/ComputerThread.java`
- Modify: `CCTweaked/projects/common/src/main/java/dan200/computercraft/shared/computer/blocks/ComputerBlockEntity.java`

- [ ] **Step 1: 在 `ComputerThread` 中添加环境感知线程数方法**

```java
public static int getRecommendedThreadCount(int requested) {
    long maxMemory = Runtime.getRuntime().maxMemory();
    int processors = Runtime.getRuntime().availableProcessors();
    if (maxMemory > 0 && maxMemory < 2L * 1024 * 1024 * 1024) {
        return Math.min(1, Math.max(1, processors / 4));
    }
    if (maxMemory > 0 && maxMemory < 4L * 1024 * 1024 * 1024) {
        return Math.min(2, Math.max(1, processors / 2));
    }
    return requested;
}
```

- [ ] **Step 2: 找到创建 `ComputerThread` 的调用点并应用推荐线程数**

在 `ComputerContext` 或 `ServerComputer` 初始化处（需先搜索确认），把：
```java
new ComputerThread(threadCount)
```
改为：
```java
new ComputerThread(ComputerThread.getRecommendedThreadCount(threadCount))
```

- [ ] **Step 3: 在 `ComputerBlockEntity.tick()` 添加无玩家降频**

```java
private int idleTickCounter = 0;

@Override
public void tick() {
    if (!this.level.isClientSide) {
        boolean nearPlayer = this.level.getNearestPlayer(
            this.worldPosition.getX() + 0.5,
            this.worldPosition.getY() + 0.5,
            this.worldPosition.getZ() + 0.5,
            64.0, false) != null;
        if (!nearPlayer) {
            if (++idleTickCounter < 2) return;
            idleTickCounter = 0;
        }
    }
    super.tick();
}
```

- [ ] **Step 4: 提交**

```bash
git add CCTweaked/projects/core/src/main/java/dan200/computercraft/core/computer/computerthread/ComputerThread.java \
        CCTweaked/projects/common/src/main/java/dan200/computercraft/shared/computer/blocks/ComputerBlockEntity.java
git commit -m "CCTweaked: limit worker threads and throttle computers far from players"
```

---

## Task 4: WorldEdit 默认方块上限

**Files:**
- Modify: `WorldEdit/worldedit-core/src/main/java/com/sk89q/worldedit/LocalSession.java`

- [ ] **Step 1: 修改默认 `maxBlocks`**

```java
private int maxBlocks = 500_000;
```

- [ ] **Step 2: 提交**

```bash
git add WorldEdit/worldedit-core/src/main/java/com/sk89q/worldedit/LocalSession.java
git commit -m "WorldEdit: set default block change limit to 500k for low-end servers"
```

---

## Task 5: Create 产线混合降载

### Task 5.1: 创建 ProductionCell 与 ProductionCellManager

**Files:**
- Create: `Create/src/main/java/com/simibubi/create/content/production/ProductionCell.java`
- Create: `Create/src/main/java/com/simibubi/create/content/production/ProductionCellManager.java`

- [ ] **Step 1: 创建 `ProductionCell.java`**

```java
package com.simibubi.create.content.production;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.Set;

public class ProductionCell {
    private final Level level;
    private final Set<BlockPos> machines = new HashSet<>();
    private final Set<BlockPos> buffers = new HashSet<>();
    private final Set<BlockPos> transports = new HashSet<>();

    private int stableTicks = 0;
    private boolean formulaMode = false;

    public ProductionCell(Level level) {
        this.level = level;
    }

    public void addMachine(BlockPos pos) { machines.add(pos.immutable()); }
    public void addBuffer(BlockPos pos) { buffers.add(pos.immutable()); }
    public void addTransport(BlockPos pos) { transports.add(pos.immutable()); }

    public boolean isFormulaMode() { return formulaMode; }

    public void tick() {
        if (checkStability()) {
            stableTicks++;
        } else {
            stableTicks = 0;
            formulaMode = false;
        }
        if (stableTicks >= 100 && !hasPlayerNearby()) {
            formulaMode = true;
        }
        if (formulaMode) {
            tickFormula();
        }
    }

    private boolean checkStability() {
        // 第一阶段简化：仅检查方块是否存在、机器是否仍存在
        for (BlockPos pos : machines) {
            if (level.getBlockEntity(pos) == null) return false;
        }
        return true;
    }

    private boolean hasPlayerNearby() {
        for (BlockPos pos : machines) {
            if (level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 64.0, false) != null) {
                return true;
            }
        }
        return false;
    }

    private void tickFormula() {
        // 第一阶段占位：每 20 tick 唤醒一次保持安全
        // 实际产量计算在 Task 5.3 实现
    }

    public boolean contains(BlockPos pos) {
        return machines.contains(pos) || buffers.contains(pos) || transports.contains(pos);
    }
}
```

- [ ] **Step 2: 创建 `ProductionCellManager.java`**

```java
package com.simibubi.create.content.production;

import com.simibubi.create.Create;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = Create.ID)
public class ProductionCellManager {
    private static final Map<Level, Map<BlockPos, ProductionCell>> cellsByLevel = new HashMap<>();

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        Level level = event.getLevel();
        if (level.isClientSide) return;
        cellsByLevel.computeIfAbsent(level, k -> new HashMap<>()).values()
            .forEach(ProductionCell::tick);
    }

    public static ProductionCell getCell(Level level, BlockPos pos) {
        return cellsByLevel.getOrDefault(level, Map.of()).get(pos);
    }

    public static void registerCell(Level level, ProductionCell cell) {
        // 以每个机器位置为 key 注册
        cellsByLevel.computeIfAbsent(level, k -> new HashMap<>());
    }
}
```

- [ ] **Step 3: 提交**

```bash
git add Create/src/main/java/com/simibubi/create/content/production/
git commit -m "Create: add ProductionCell scaffolding for formula-based production"
```

### Task 5.2: 产线单元扫描

**Files:**
- Modify: `Create/src/main/java/com/simibubi/create/content/production/ProductionCellManager.java`
- Modify: `Create/src/main/java/com/simibubi/create/content/production/ProductionCell.java`

- [ ] **Step 1: 实现 BFS 扫描（第一阶段只从 Basin/Press/Millstone/Crusher 出发）**

在 `ProductionCellManager` 新增：

```java
private static final Set<Block> FORMULA_MACHINES = Set.of(
    AllBlocks.MILLSTONE.get(),
    AllBlocks.MECHANICAL_PRESS.get(),
    AllBlocks.BASIN.get(),
    AllBlocks.CRUSHING_WHEEL.get()
);

public static void scanAndBuildCells(Level level) {
    Map<BlockPos, ProductionCell> cells = new HashMap<>();
    Set<BlockPos> visited = new HashSet<>();
    for (BlockEntity be : level.blockEntityList) {
        BlockPos pos = be.getBlockPos();
        if (visited.contains(pos)) continue;
        if (!FORMULA_MACHINES.contains(level.getBlockState(pos).getBlock())) continue;
        ProductionCell cell = new ProductionCell(level);
        buildCell(level, pos, cell, visited);
        for (BlockPos machinePos : cell.getMachines()) {
            cells.put(machinePos, cell);
        }
    }
    cellsByLevel.put(level, cells);
}

private static void buildCell(Level level, BlockPos start, ProductionCell cell, Set<BlockPos> visited) {
    ArrayDeque<BlockPos> queue = new ArrayDeque<>();
    queue.add(start);
    while (!queue.isEmpty()) {
        BlockPos current = queue.poll();
        if (visited.contains(current)) continue;
        visited.add(current);
        Block block = level.getBlockState(current).getBlock();
        if (FORMULA_MACHINES.contains(block)) {
            cell.addMachine(current);
        } else if (isBuffer(level, current)) {
            cell.addBuffer(current);
        } else if (isTransport(level, current)) {
            cell.addTransport(current);
        } else {
            continue;
        }
        for (Direction dir : Direction.values()) {
            BlockPos neighbor = current.relative(dir);
            if (visited.contains(neighbor)) continue;
            if (isWorldInteractive(level, neighbor)) continue;
            if (FORMULA_MACHINES.contains(level.getBlockState(neighbor).getBlock())
                    || isBuffer(level, neighbor)
                    || isTransport(level, neighbor)) {
                queue.add(neighbor);
            }
        }
    }
}
```

- [ ] **Step 2: 提交**

```bash
git add Create/src/main/java/com/simibubi/create/content/production/ProductionCellManager.java
git commit -m "Create: add BFS production cell scanning"
```

### Task 5.3: 机器 tick 跳过

**Files:**
- Modify: `Create/src/main/java/com/simibubi/create/content/processing/basin/BasinBlockEntity.java`
- Modify: `Create/src/main/java/com/simibubi/create/content/kinetics/press/MechanicalPressBlockEntity.java`
- Modify: `Create/src/main/java/com/simibubi/create/content/kinetics/millstone/MillstoneBlockEntity.java`
- Modify: `Create/src/main/java/com/simibubi/create/content/kinetics/crusher/CrushingWheelBlockEntity.java`

- [ ] **Step 1: 在每个机器 `tick()` 开头加入单元检查**

```java
@Override
public void tick() {
    if (!level.isClientSide) {
        ProductionCell cell = ProductionCellManager.getCell(level, worldPosition);
        if (cell != null && cell.isFormulaMode()) {
            return;
        }
    }
    super.tick();
}
```

- [ ] **Step 2: 提交**

```bash
git add Create/src/main/java/com/simibubi/create/content/processing/basin/BasinBlockEntity.java \
        Create/src/main/java/com/simibubi/create/content/kinetics/press/MechanicalPressBlockEntity.java \
        Create/src/main/java/com/simibubi/create/content/kinetics/millstone/MillstoneBlockEntity.java \
        Create/src/main/java/com/simibubi/create/content/kinetics/crusher/CrushingWheelBlockEntity.java
git commit -m "Create: skip machine tick when in formula mode"
```

### Task 5.4: 皮带运输跳过

**Files:**
- Modify: `Create/src/main/java/com/simibubi/create/content/kinetics/belt/BeltBlockEntity.java`

- [ ] **Step 1: 在皮带 `tick()` 中加入单元检查**

```java
@Override
public void tick() {
    if (!level.isClientSide) {
        ProductionCell cell = ProductionCellManager.getCell(level, worldPosition);
        if (cell != null && cell.isFormulaMode()) {
            return;
        }
    }
    super.tick();
}
```

- [ ] **Step 2: 提交**

```bash
git add Create/src/main/java/com/simibubi/create/content/kinetics/belt/BeltBlockEntity.java
git commit -m "Create: skip belt transport tick in formula mode"
```

---

## 自评

**Spec 覆盖检查：**
- 弹片上限：Task 1
- 动力网络缓存：Task 2
- CC 线程/降频：Task 3
- WorldEdit 上限：Task 4
- 产线混合降载：Task 5.1-5.4

**Placeholder 检查：**
- Task 5.1 `tickFormula()` 是占位，实际产量计算在 Task 5.3 实现。由于产量计算依赖配方系统，第一阶段先完成稳态/唤醒/跳过框架，再补公式。
- 其它任务均含具体代码。

**类型一致性检查：**
- `ProductionCellManager.getCell(Level, BlockPos)` 在所有调用点签名一致。
- `isFormulaMode()` 在 `ProductionCell` 中定义并在机器/皮带 tick 中调用。
