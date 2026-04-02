package com.polymer.feedingtrough.mixin;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import com.polymer.feedingtrough.DiscountFeedingTroughMod;
import com.polymer.feedingtrough.entity.ai.behavior.SelfFeedBehavior;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.sensor.Sensor;
import net.minecraft.entity.ai.brain.sensor.SensorType;
import net.minecraft.entity.ai.brain.task.Task;
import net.minecraft.entity.passive.ArmadilloBrain;
import net.minecraft.entity.passive.ArmadilloEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ArmadilloBrain.class)
public class ArmadilloBrainMixin {
    @Mutable @Shadow @Final
    private static ImmutableList<SensorType<? extends Sensor<? super ArmadilloEntity>>> SENSOR_TYPES;

    @Mutable @Shadow @Final
    private static ImmutableList<MemoryModuleType<?>> MEMORY_MODULE_TYPES;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void addFeedingTroughSensorAndMemory(CallbackInfo ci) {
        SENSOR_TYPES = ImmutableList.<SensorType<? extends Sensor<? super ArmadilloEntity>>>builder()
                .addAll(SENSOR_TYPES)
                .add(DiscountFeedingTroughMod.ARMADILLO_TROUGH_SENSOR)
                .build();
        MEMORY_MODULE_TYPES = ImmutableList.<MemoryModuleType<?>>builder()
                .addAll(MEMORY_MODULE_TYPES)
                .add(DiscountFeedingTroughMod.FEEDING_TROUGH_MEMORY)
                .build();
    }

    @ModifyArg(method = "addIdleActivities",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/entity/ai/brain/Brain;setTaskList(Lnet/minecraft/entity/ai/brain/Activity;Lcom/google/common/collect/ImmutableList;)V"),
            index = 1)
    private static ImmutableList<Pair<Integer, ? extends Task<? super ArmadilloEntity>>> addSelfFeedBehavior(
            ImmutableList<Pair<Integer, ? extends Task<? super ArmadilloEntity>>> originalList) {
        return ImmutableList.<Pair<Integer, ? extends Task<? super ArmadilloEntity>>>builder()
                .addAll(originalList)
                .add(Pair.of(2, new SelfFeedBehavior(entity -> 1.25F, entity -> entity.isBaby() ? 1.0 : 2.0)))
                .build();
    }
}
