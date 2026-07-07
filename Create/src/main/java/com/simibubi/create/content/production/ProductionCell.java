package com.simibubi.create.content.production;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.Set;

/**
 * Create 产线单元。
 * 代表一组由纯配方机器、运输边、缓冲容器组成的稳定生产子图。
 * 进入 formula mode 后，机器和运输 tick 可被跳过，由 ProductionCellManager 批量维护。
 */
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

    public void addMachine(BlockPos pos) {
        machines.add(pos.immutable());
    }

    public void addBuffer(BlockPos pos) {
        buffers.add(pos.immutable());
    }

    public void addTransport(BlockPos pos) {
        transports.add(pos.immutable());
    }

    public Set<BlockPos> getMachines() {
        return machines;
    }

    public boolean isFormulaMode() {
        return formulaMode;
    }

    public void tick() {
        if (checkStability()) {
            stableTicks++;
        } else {
            stableTicks = 0;
            formulaMode = false;
        }

        if (stableTicks >= 100 && !hasPlayerNearby(64.0)) {
            formulaMode = true;
        }

        if (formulaMode) {
            tickFormula();
        }
    }

    /**
     * 第一阶段简化稳定性检查：单元内方块与 BlockEntity 仍然存在。
     * 后续可加入库存变化率、配方变化等更细粒度检查。
     */
    private boolean checkStability() {
        for (BlockPos pos : machines) {
            if (!level.isLoaded(pos) || level.getBlockEntity(pos) == null) {
                return false;
            }
        }
        return true;
    }

    private boolean hasPlayerNearby(double range) {
        for (BlockPos pos : machines) {
            if (level.getNearestPlayer(
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                range, false) != null) {
                return true;
            }
        }
        return false;
    }

    /**
     * 公式模式批量更新。
     * 第一阶段仅保持单元处于稳定状态，实际产量计算在后续迭代中实现。
     */
    private void tickFormula() {
        // TODO: 根据瓶颈机器速率和输入库存直接更新输出库存
    }

    public boolean contains(BlockPos pos) {
        return machines.contains(pos) || buffers.contains(pos) || transports.contains(pos);
    }
}
