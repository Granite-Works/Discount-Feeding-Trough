package com.polymer.feedingtrough.mixin;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import com.polymer.feedingtrough.DiscountFeedingTroughMod;
import com.polymer.feedingtrough.entity.ai.behavior.SelfFeedBehavior;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.sensor.Sensor;
import net.minecraft.entity.ai.brain.sensor.SensorType;
import net.minecraft.entity.ai.brain.task.Task;
import net.minecraft.entity.passive.CamelBrain;
import net.minecraft.entity.passive.CamelEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CamelBrain.class)
public class CamelBrainMixin {
    @Mutable @Shadow @Final
    private static ImmutableList<SensorType<? extends Sensor<? super CamelEntity>>> SENSORS;

    @Mutable @Shadow @Final
    private static ImmutableList<MemoryModuleType<?>> MEMORY_MODULES;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void addFeedingTroughSensorAndMemory(CallbackInfo ci) {
        SENSORS = ImmutableList.<SensorType<? extends Sensor<? super CamelEntity>>>builder()
                .addAll(SENSORS)
                .add(DiscountFeedingTroughMod.CAMEL_TROUGH_SENSOR)
                .build();
        MEMORY_MODULES = ImmutableList.<MemoryModuleType<?>>builder()
                .addAll(MEMORY_MODULES)
                .add(DiscountFeedingTroughMod.FEEDING_TROUGH_MEMORY)
                .build();
    }

    @ModifyArg(method = "addIdleActivities",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/entity/ai/brain/Brain;setTaskList(Lnet/minecraft/entity/ai/brain/Activity;Lcom/google/common/collect/ImmutableList;)V"),
            index = 1)
    private static ImmutableList<Pair<Integer, ? extends Task<? super CamelEntity>>> addSelfFeedBehavior(
            ImmutableList<Pair<Integer, ? extends Task<? super CamelEntity>>> originalList) {
        return ImmutableList.<Pair<Integer, ? extends Task<? super CamelEntity>>>builder()
                .addAll(originalList)
                .add(Pair.of(2, new SelfFeedBehavior(entity -> 1.25F, entity -> entity.isBaby() ? 1.0 : 2.0)))
                .build();
    }
}
