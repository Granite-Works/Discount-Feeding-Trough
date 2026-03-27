package com.polymer.feedingtrough.mixin;

import com.polymer.feedingtrough.entity.ai.goal.SelfFeedGoal;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.GoalSelector;
import net.minecraft.entity.ai.goal.PrioritizedGoal;
import net.minecraft.entity.ai.goal.TemptGoal;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Predicate;

@Mixin(AnimalEntity.class)
public abstract class AnimalEntityMixin extends PassiveEntity {

    protected AnimalEntityMixin(EntityType<? extends PassiveEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void afterInit(EntityType<?> type, World world, CallbackInfo ci) {
        AnimalEntity self = (AnimalEntity) (Object) this;
        GoalSelector goalSelector = ((MobEntityAccessor) this).getGoalSelector();
        var goals = ((GoalSelectorAccessor) goalSelector).getGoals();

        for (PrioritizedGoal prioritizedGoal : goals.toArray(new PrioritizedGoal[0])) {
            if (prioritizedGoal.getGoal() instanceof TemptGoal temptGoal) {
                TemptGoalAccessor accessor = (TemptGoalAccessor) temptGoal;
                double speed = accessor.getSpeed();
                Predicate<ItemStack> foodPredicate = accessor.getTemptItemPredicate();

                if (foodPredicate.test(new ItemStack(Items.CARROT_ON_A_STICK))
                        || foodPredicate.test(new ItemStack(Items.WARPED_FUNGUS_ON_A_STICK))) {
                    continue;
                }

                goalSelector.add(prioritizedGoal.getPriority() + 1,
                        new SelfFeedGoal(self, speed, 16, foodPredicate, world));
            }
        }
    }
}
