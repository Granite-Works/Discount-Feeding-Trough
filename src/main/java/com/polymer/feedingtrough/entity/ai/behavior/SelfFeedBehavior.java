package com.polymer.feedingtrough.entity.ai.behavior;

import com.google.common.collect.ImmutableMap;
import com.polymer.feedingtrough.DiscountFeedingTroughMod;
import com.polymer.feedingtrough.block.entity.FeedingTroughBlockEntity;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.ai.brain.task.MultiTickTask;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.function.Function;

public class SelfFeedBehavior extends MultiTickTask<AnimalEntity> {
    public static final int TEMPTATION_COOLDOWN = 100;
    public static final double DEFAULT_CLOSE_ENOUGH_DIST = 2.5;
    private final Function<AnimalEntity, Float> speedModifier;
    private final Function<AnimalEntity, Double> closeEnoughDistance;

    public SelfFeedBehavior(Function<AnimalEntity, Float> speedModifier) {
        this(speedModifier, entity -> DEFAULT_CLOSE_ENOUGH_DIST);
    }

    public SelfFeedBehavior(Function<AnimalEntity, Float> speedModifier,
                            Function<AnimalEntity, Double> closeEnoughDistance) {
        super(ImmutableMap.<MemoryModuleType<?>, MemoryModuleState>builder()
                .put(MemoryModuleType.LOOK_TARGET, MemoryModuleState.REGISTERED)
                .put(MemoryModuleType.WALK_TARGET, MemoryModuleState.REGISTERED)
                .put(MemoryModuleType.TEMPTATION_COOLDOWN_TICKS, MemoryModuleState.VALUE_ABSENT)
                .put(MemoryModuleType.IS_TEMPTED, MemoryModuleState.VALUE_ABSENT)
                .put(DiscountFeedingTroughMod.FEEDING_TROUGH_MEMORY, MemoryModuleState.VALUE_PRESENT)
                .put(MemoryModuleType.BREED_TARGET, MemoryModuleState.VALUE_ABSENT)
                .put(MemoryModuleType.IS_PANICKING, MemoryModuleState.VALUE_ABSENT)
                .build());
        this.speedModifier = speedModifier;
        this.closeEnoughDistance = closeEnoughDistance;
    }

    protected float getSpeedModifier(AnimalEntity animal) {
        return this.speedModifier.apply(animal);
    }

    protected Optional<FeedingTroughBlockEntity> getFeedingTrough(AnimalEntity animal) {
        return animal.getBrain().getOptionalRegisteredMemory(DiscountFeedingTroughMod.FEEDING_TROUGH_MEMORY);
    }

    @Override
    protected boolean isTimeLimitExceeded(long time) {
        return false;
    }

    @Override
    protected boolean shouldKeepRunning(ServerWorld world, AnimalEntity animal, long time) {
        return this.getFeedingTrough(animal).isPresent()
                && animal.canEat()
                && animal.getBreedingAge() == 0
                && !animal.isBaby()
                && !animal.getBrain().hasMemoryModule(MemoryModuleType.BREED_TARGET)
                && !animal.getBrain().hasMemoryModule(MemoryModuleType.IS_PANICKING);
    }

    @Override
    protected void run(ServerWorld world, AnimalEntity animal, long time) {
        animal.getBrain().remember(MemoryModuleType.IS_TEMPTED, true);
    }

    @Override
    protected void finishRunning(ServerWorld world, AnimalEntity animal, long time) {
        Brain<?> brain = animal.getBrain();
        brain.remember(MemoryModuleType.TEMPTATION_COOLDOWN_TICKS, TEMPTATION_COOLDOWN);
        brain.forget(MemoryModuleType.IS_TEMPTED);
        brain.forget(MemoryModuleType.WALK_TARGET);
        brain.forget(MemoryModuleType.LOOK_TARGET);
    }

    @Override
    protected void keepRunning(ServerWorld world, AnimalEntity animal, long time) {
        Optional<FeedingTroughBlockEntity> opt = this.getFeedingTrough(animal);
        if (opt.isEmpty()) return;

        FeedingTroughBlockEntity trough = opt.get();
        if (!trough.isTroughEnabled()) {
            animal.getBrain().forget(DiscountFeedingTroughMod.FEEDING_TROUGH_MEMORY);
            return;
        }

        long serverTick = FeedingTroughBlockEntity.getServerTick(world.getServer());
        if (!trough.canAnimalFeedFromTrough(animal, serverTick)) {
            animal.getBrain().forget(DiscountFeedingTroughMod.FEEDING_TROUGH_MEMORY);
            return;
        }

        int feedSlot = findFoodSlot(animal, trough);
        if (feedSlot == -1) {
            animal.getBrain().forget(DiscountFeedingTroughMod.FEEDING_TROUGH_MEMORY);
            return;
        }

        Brain<?> brain = animal.getBrain();
        BlockPos blockPos = trough.getPos();
        BlockPosLookTarget tracker = new BlockPosLookTarget(blockPos);

        brain.remember(MemoryModuleType.LOOK_TARGET, tracker);
        double d = this.closeEnoughDistance.apply(animal);
        if (animal.squaredDistanceTo(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5) < d * d
                && animal.canEat()) {
            brain.forget(MemoryModuleType.WALK_TARGET);
            trough.getStack(feedSlot).decrement(1);
            trough.recordMobFed(animal, serverTick);
            trough.markDirty();
            animal.lovePlayer(null);
        } else {
            WalkTarget walkTarget = new WalkTarget(tracker, this.getSpeedModifier(animal), 2);
            brain.remember(MemoryModuleType.WALK_TARGET, walkTarget);
        }
    }

    private static int findFoodSlot(AnimalEntity animal, FeedingTroughBlockEntity trough) {
        for (int i = 0; i < trough.size(); i++) {
            ItemStack stack = trough.getStack(i);
            if (!stack.isEmpty() && animal.isBreedingItem(stack)) {
                return i;
            }
        }
        return -1;
    }
}
