package com.polymer.feedingtrough.entity.ai.sensor;

import com.google.common.collect.ImmutableSet;
import com.polymer.feedingtrough.DiscountFeedingTroughMod;
import com.polymer.feedingtrough.block.entity.FeedingTroughBlockEntity;
import com.polymer.feedingtrough.util.TroughDistanceHelper;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ai.brain.Brain;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.sensor.Sensor;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public class FeedingTroughSensor extends Sensor<PathAwareEntity> {
    private static final int MAX_SEARCH_RADIUS = 16;
    private final Predicate<ItemStack> temptations;

    public FeedingTroughSensor(Predicate<ItemStack> predicate) {
        this.temptations = predicate;
    }

    @Override
    protected void sense(ServerWorld world, PathAwareEntity entity) {
        Brain<?> brain = entity.getBrain();
        MemoryModuleType<FeedingTroughBlockEntity> memoryModule = DiscountFeedingTroughMod.FEEDING_TROUGH_MEMORY;

        BlockPos mobPos = entity.getBlockPos();
        BlockPos minPos = mobPos.add(-MAX_SEARCH_RADIUS, -MAX_SEARCH_RADIUS, -MAX_SEARCH_RADIUS);
        BlockPos maxPos = mobPos.add(MAX_SEARCH_RADIUS, MAX_SEARCH_RADIUS, MAX_SEARCH_RADIUS);

        long serverTick = FeedingTroughBlockEntity.getServerTick(world.getServer());

        List<FeedingTroughBlockEntity> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.iterate(minPos, maxPos)) {
            BlockEntity blockEntity = world.getBlockEntity(pos);
            if (blockEntity instanceof FeedingTroughBlockEntity trough) {
                found.add(trough);
            }
        }

        List<FeedingTroughBlockEntity> valid = found.stream()
                .filter(trough -> {
                    if (!trough.isTroughEnabled()) return false;
                    if (!(entity instanceof AnimalEntity animal)) return false;
                    if (!trough.canAnimalFeedFromTrough(animal, serverTick)) return false;
                    if (!TroughDistanceHelper.isWithinHorizontalRange(entity, trough.getPos(), trough.getDetectionRange(),
                            TroughDistanceHelper.DEFAULT_VERTICAL_TOLERANCE)) {
                        return false;
                    }
                    for (int i = 0; i < trough.size(); i++) {
                        ItemStack stack = trough.getStack(i);
                        if (!stack.isEmpty() && temptations.test(stack)) return true;
                    }
                    return false;
                })
                .sorted(Comparator.comparingDouble(t ->
                        entity.squaredDistanceTo(
                                t.getPos().getX() + 0.5,
                                t.getPos().getY() + 0.5,
                                t.getPos().getZ() + 0.5)))
                .toList();

        if (!valid.isEmpty()) {
            brain.remember(memoryModule, valid.get(0));
        } else {
            brain.forget(memoryModule);
        }
    }

    @Override
    public Set<MemoryModuleType<?>> getOutputMemoryModules() {
        return ImmutableSet.of(DiscountFeedingTroughMod.FEEDING_TROUGH_MEMORY);
    }
}
