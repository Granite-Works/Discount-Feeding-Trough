package com.polymer.feedingtrough.entity.ai.behavior;

import com.polymer.feedingtrough.block.entity.FeedingTroughBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.function.Function;

public class SelfFeedAxolotlBehavior extends SelfFeedBehavior {
    public SelfFeedAxolotlBehavior(Function<AnimalEntity, Float> speedModifier) {
        super(speedModifier, entity -> DEFAULT_CLOSE_ENOUGH_DIST);
    }

    @Override
    protected boolean shouldKeepRunning(ServerWorld world, AnimalEntity animal, long time) {
        Optional<FeedingTroughBlockEntity> feedingTrough = this.getFeedingTrough(animal);
        if (feedingTrough.isEmpty()) return false;

        BlockPos blockPos = feedingTrough.get().getPos();
        BlockState blockState = world.getBlockState(blockPos);
        boolean isWaterlogged = blockState.contains(Properties.WATERLOGGED)
                && blockState.get(Properties.WATERLOGGED);

        return isWaterlogged
                && animal.canEat()
                && animal.getBreedingAge() == 0
                && !animal.getBrain().hasMemoryModule(MemoryModuleType.BREED_TARGET)
                && !animal.getBrain().hasMemoryModule(MemoryModuleType.IS_PANICKING);
    }
}
