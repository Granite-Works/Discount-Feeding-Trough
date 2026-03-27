package com.polymer.feedingtrough.mixin;

import net.minecraft.entity.ai.goal.TemptGoal;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.function.Predicate;

@Mixin(TemptGoal.class)
public interface TemptGoalAccessor {
    @Accessor("speed")
    double getSpeed();

    @Accessor("temptItemPredicate")
    Predicate<ItemStack> getTemptItemPredicate();
}
