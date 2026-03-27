package com.polymer.feedingtrough.mixin;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import com.polymer.feedingtrough.entity.ai.behavior.SelfFeedAxolotlBehavior;
import net.minecraft.entity.ai.brain.task.Task;
import net.minecraft.entity.passive.AxolotlBrain;
import net.minecraft.entity.passive.AxolotlEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(AxolotlBrain.class)
public class AxolotlBrainMixin {
    @ModifyArg(method = "addIdleActivities",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/entity/ai/brain/Brain;setTaskList(Lnet/minecraft/entity/ai/brain/Activity;Lcom/google/common/collect/ImmutableList;)V"),
            index = 1)
    private static ImmutableList<Pair<Integer, ? extends Task<? super AxolotlEntity>>> addSelfFeedBehavior(
            ImmutableList<Pair<Integer, ? extends Task<? super AxolotlEntity>>> originalList) {
        return ImmutableList.<Pair<Integer, ? extends Task<? super AxolotlEntity>>>builder()
                .addAll(originalList)
                .add(Pair.of(2, new SelfFeedAxolotlBehavior(entity -> entity.isBaby() ? 1.0F : 0.5F)))
                .build();
    }
}
