package com.simibubi.create.content.production;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.logistics.chute.ChuteBlock;
import com.simibubi.create.content.logistics.depot.DepotBlock;
import com.simibubi.create.content.logistics.funnel.FunnelBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.*;

/**
 * Create 产线单元管理器。
 * 负责扫描世界中的纯配方产线单元、维护稳态、并在公式模式下批量更新。
 */
@EventBusSubscriber(modid = Create.ID)
public class ProductionCellManager {
    // 产线公式化尚未完成（tickFormula 为空），暂时禁用扫描和公式模式，避免引入额外开销和潜在 bug
    private static final boolean ENABLED = false;

    private static final Map<Level, Map<BlockPos, ProductionCell>> cellsByLevel = new WeakHashMap<>();
    private static final Map<Level, Integer> scanCounters = new WeakHashMap<>();
    private static final int SCAN_INTERVAL = 200; // 每 200 tick 重新扫描一次

    private static final Set<Block> FORMULA_MACHINES;
    private static final Set<Block> TRANSPORTS;
    private static final Set<Block> WORLD_INTERACTIVE;

    static {
        Set<Block> formula = new HashSet<>();
        addBlock(formula, AllBlocks.MILLSTONE);
        addBlock(formula, AllBlocks.MECHANICAL_PRESS);
        addBlock(formula, AllBlocks.MECHANICAL_MIXER);
        addBlock(formula, AllBlocks.BASIN);
        addBlock(formula, AllBlocks.CRUSHING_WHEEL);
        FORMULA_MACHINES = Collections.unmodifiableSet(formula);

        Set<Block> transports = new HashSet<>();
        addBlockClass(transports, BeltBlock.class);
        addBlockClass(transports, FunnelBlock.class);
        addBlockClass(transports, ChuteBlock.class);
        addBlockClass(transports, DepotBlock.class);
        TRANSPORTS = Collections.unmodifiableSet(transports);

        Set<Block> worldInteractive = new HashSet<>();
        addBlock(worldInteractive, AllBlocks.MECHANICAL_DRILL);
        addBlock(worldInteractive, AllBlocks.MECHANICAL_SAW);
        addBlock(worldInteractive, AllBlocks.DEPLOYER);
        addBlock(worldInteractive, AllBlocks.MECHANICAL_HARVESTER);
        addBlock(worldInteractive, AllBlocks.HOSE_PULLEY);
        addBlock(worldInteractive, AllBlocks.MECHANICAL_PLOUGH);
        addBlock(worldInteractive, AllBlocks.PORTABLE_STORAGE_INTERFACE);
        WORLD_INTERACTIVE = Collections.unmodifiableSet(worldInteractive);
    }

    private static void addBlock(Set<Block> set, Object blockEntry) {
        // AllBlocks entries are BlockEntry<? extends Block> which implement Supplier<Block>
        try {
            var block = ((java.util.function.Supplier<?>) blockEntry).get();
            if (block instanceof Block b) set.add(b);
        } catch (Exception ignored) {
        }
    }

    private static void addBlockClass(Set<Block> set, Class<? extends Block> clazz) {
        // 运行时收集已注册方块中是指定类的实例
        // 由于 AllBlocks 注册表在静态初始化时未必全部可用，这里先留空，实际判断用 instanceof
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!ENABLED) return;

        Level level = event.getLevel();
        if (level.isClientSide) return;

        int counter = scanCounters.getOrDefault(level, 0) + 1;
        scanCounters.put(level, counter);
        if (counter >= SCAN_INTERVAL) {
            scanAndBuildCells(level);
            scanCounters.put(level, 0);
        }

        Map<BlockPos, ProductionCell> cells = cellsByLevel.get(level);
        if (cells != null) {
            for (ProductionCell cell : new HashSet<>(cells.values())) {
                cell.tick();
            }
        }
    }

    public static ProductionCell getCell(Level level, BlockPos pos) {
        if (!ENABLED) return null;
        Map<BlockPos, ProductionCell> cells = cellsByLevel.get(level);
        return cells == null ? null : cells.get(pos);
    }

    public static void scanAndBuildCells(Level level) {
        if (!ENABLED) return;
        Map<BlockPos, ProductionCell> newCells = new HashMap<>();
        Set<BlockPos> visited = new HashSet<>();

        for (BlockEntity be : level.blockEntityList) {
            BlockPos pos = be.getBlockPos();
            if (visited.contains(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (!FORMULA_MACHINES.contains(state.getBlock())) continue;

            ProductionCell cell = new ProductionCell(level);
            buildCell(level, pos, cell, visited);
            if (!cell.getMachines().isEmpty()) {
                for (BlockPos machinePos : cell.getMachines()) {
                    newCells.put(machinePos, cell);
                }
            }
        }

        cellsByLevel.put(level, newCells);
    }

    private static void buildCell(Level level, BlockPos start, ProductionCell cell, Set<BlockPos> visited) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);

        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            if (visited.contains(current)) continue;
            visited.add(current);

            BlockState state = level.getBlockState(current);
            Block block = state.getBlock();
            BlockEntity be = level.getBlockEntity(current);

            if (FORMULA_MACHINES.contains(block)) {
                cell.addMachine(current);
            } else if (isTransport(block)) {
                cell.addTransport(current);
            } else if (be instanceof Container) {
                cell.addBuffer(current);
            } else {
                continue;
            }

            for (Direction dir : Direction.values()) {
                BlockPos neighbor = current.relative(dir);
                if (visited.contains(neighbor)) continue;
                if (isWorldInteractive(level, neighbor)) continue;

                BlockState neighborState = level.getBlockState(neighbor);
                Block neighborBlock = neighborState.getBlock();
                if (FORMULA_MACHINES.contains(neighborBlock)
                        || isTransport(neighborBlock)
                        || level.getBlockEntity(neighbor) instanceof Container) {
                    queue.add(neighbor);
                }
            }
        }
    }

    private static boolean isWorldInteractive(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (WORLD_INTERACTIVE.contains(state.getBlock())) return true;
        // 也拒绝任何 contraption/移动结构相关方块
        String name = state.getBlock().getClass().getName().toLowerCase();
        return name.contains("contraption") || name.contains("cartassembler") || name.contains("bearing");
    }

    private static boolean isTransport(Block block) {
        if (TRANSPORTS.contains(block)) return true;
        return block instanceof BeltBlock
                || block instanceof FunnelBlock
                || block instanceof ChuteBlock
                || block instanceof DepotBlock;
    }
}
