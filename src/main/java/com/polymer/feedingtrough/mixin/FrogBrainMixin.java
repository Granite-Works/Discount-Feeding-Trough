package com.polymer.feedingtrough.mixin;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import com.polymer.feedingtrough.entity.ai.behavior.SelfFeedBehavior;
import net.minecraft.entity.ai.brain.task.Task;
import net.minecraft.entity.passive.FrogBrain;
import net.minecraft.entity.passive.FrogEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(FrogBrain.class)
public class FrogBrainMixin {
    @ModifyArg(method = "addSwimActivities",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/entity/ai/brain/Brain;setTaskList(Lnet/minecraft/entity/ai/brain/Activity;Lcom/google/common/collect/ImmutableList;Ljava/util/Set;)V"),
            index = 1)
    private static ImmutableList<Pair<Integer, ? extends Task<? super FrogEntity>>> addSwimSelfFeedBehavior(
            ImmutableList<Pair<Integer, ? extends Task<? super FrogEntity>>> originalList) {
        return ImmutableList.<Pair<Integer, ? extends Task<? super FrogEntity>>>builder()
                .addAll(originalList)
                .add(Pair.of(1, new SelfFeedBehavior(entity -> 1.25F)))
                .build();
    }

    @ModifyArg(method = "addIdleActivities",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/entity/ai/brain/Brain;setTaskList(Lnet/minecraft/entity/ai/brain/Activity;Lcom/google/common/collect/ImmutableList;Ljava/util/Set;)V"),
            index = 1)
    private static ImmutableList<Pair<Integer, ? extends Task<? super FrogEntity>>> addIdleSelfFeedBehavior(
            ImmutableList<Pair<Integer, ? extends Task<? super FrogEntity>>> originalList) {
        return ImmutableList.<Pair<Integer, ? extends Task<? super FrogEntity>>>builder()
                .addAll(originalList)
                .add(Pair.of(1, new SelfFeedBehavior(entity -> 1.25F)))
                .build();
    }
}
