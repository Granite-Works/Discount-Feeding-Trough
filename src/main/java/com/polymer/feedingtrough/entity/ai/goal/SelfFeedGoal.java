package com.polymer.feedingtrough.entity.ai.goal;

import com.polymer.feedingtrough.block.entity.FeedingTroughBlockEntity;
import com.polymer.feedingtrough.util.TroughDistanceHelper;
import net.minecraft.entity.ai.goal.MoveToTargetPosGoal;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;

import java.util.function.Predicate;

public class SelfFeedGoal extends MoveToTargetPosGoal {
    private final AnimalEntity animal;
    private final Predicate<ItemStack> foodPredicate;
    private final World world;
    private FeedingTroughBlockEntity feeder;

    public SelfFeedGoal(AnimalEntity animal, double speed, int range, Predicate<ItemStack> foodPredicate, World world) {
        super(animal, speed, range);
        this.animal = animal;
        this.foodPredicate = foodPredicate;
        this.world = world;
    }

    @Override
    public double getDesiredDistanceToTarget() {
        return 2.0;
    }

    @Override
    public boolean canStart() {
        return this.animal.canEat() && this.animal.getBreedingAge() == 0 && !this.animal.isBaby() && super.canStart();
    }

    @Override
    public boolean shouldContinue() {
        return super.shouldContinue() && this.feeder != null
                && this.animal.canEat() && this.animal.getBreedingAge() == 0 && !this.animal.isBaby();
    }

    @Override
    protected boolean isTargetPos(WorldView world, BlockPos pos) {
        if (!(world.getBlockEntity(pos) instanceof FeedingTroughBlockEntity trough)) {
            return false;
        }
        if (!trough.isTroughEnabled()) {
            return false;
        }
        if (!(this.world instanceof ServerWorld sw)) {
            return false;
        }
        long tick = FeedingTroughBlockEntity.getServerTick(sw.getServer());
        if (!trough.canAnimalFeedFromTrough(this.animal, tick)) {
            return false;
        }
        if (!TroughDistanceHelper.isWithinHorizontalRange(this.animal, pos, trough.getDetectionRange(), TroughDistanceHelper.DEFAULT_VERTICAL_TOLERANCE)) {
            return false;
        }
        for (int i = 0; i < trough.size(); i++) {
            ItemStack stack = trough.getStack(i);
            if (!stack.isEmpty() && this.foodPredicate.test(stack)) {
                this.feeder = trough;
                return true;
            }
        }
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isClient() || this.feeder == null || !this.animal.canEat() || this.animal.isBaby()) return;

        if (!(this.world instanceof ServerWorld sw)) return;
        long serverTick = FeedingTroughBlockEntity.getServerTick(sw.getServer());

        if (!this.feeder.isTroughEnabled() || !this.feeder.canAnimalFeedFromTrough(this.animal, serverTick)) {
            this.feeder = null;
            return;
        }

        int feedSlot = findFoodSlot();
        if (feedSlot == -1) {
            this.feeder = null;
            return;
        }

        this.animal.getLookControl().lookAt(
                this.targetPos.getX() + 0.5, this.targetPos.getY(),
                this.targetPos.getZ() + 0.5, 10.0F,
                (float) this.animal.getMaxLookPitchChange());

        if (this.hasReached()) {
            this.feeder.getStack(feedSlot).decrement(1);
            this.feeder.recordMobFed(this.animal, serverTick);
            this.feeder.markDirty();
            this.animal.lovePlayer(null);
            this.feeder = null;
        }
    }

    @Override
    public void stop() {
        super.stop();
        this.feeder = null;
    }

    private int findFoodSlot() {
        if (this.feeder == null) return -1;
        for (int i = 0; i < this.feeder.size(); i++) {
            ItemStack stack = this.feeder.getStack(i);
            if (!stack.isEmpty() && this.foodPredicate.test(stack)) {
                return i;
            }
        }
        return -1;
    }
}
