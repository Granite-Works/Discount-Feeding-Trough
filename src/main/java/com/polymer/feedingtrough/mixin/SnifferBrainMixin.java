package com.polymer.feedingtrough.mixin;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import com.polymer.feedingtrough.DiscountFeedingTroughMod;
import com.polymer.feedingtrough.entity.ai.behavior.SelfFeedBehavior;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.sensor.Sensor;
import net.minecraft.entity.ai.brain.sensor.SensorType;
import net.minecraft.entity.ai.brain.task.Task;
import net.minecraft.entity.passive.SnifferBrain;
import net.minecraft.entity.passive.SnifferEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(SnifferBrain.class)
public class SnifferBrainMixin {
    @Mutable @Shadow @Final
    private static List<SensorType<? extends Sensor<? super SnifferEntity>>> SENSORS;

    @Mutable @Shadow @Final
    private static List<MemoryModuleType<?>> MEMORY_MODULES;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void addFeedingTroughSensorAndMemory(CallbackInfo ci) {
        SENSORS = new ArrayList<>(SENSORS);
        SENSORS.add(DiscountFeedingTroughMod.SNIFFER_TROUGH_SENSOR);

        MEMORY_MODULES = new ArrayList<>(MEMORY_MODULES);
        MEMORY_MODULES.add(DiscountFeedingTroughMod.FEEDING_TROUGH_MEMORY);
    }

    @ModifyArg(method = "addIdleActivities",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/entity/ai/brain/Brain;setTaskList(Lnet/minecraft/entity/ai/brain/Activity;Lcom/google/common/collect/ImmutableList;)V"),
            index = 1)
    private static ImmutableList<Pair<Integer, ? extends Task<? super SnifferEntity>>> addSelfFeedBehavior(
            ImmutableList<Pair<Integer, ? extends Task<? super SnifferEntity>>> originalList) {
        return ImmutableList.<Pair<Integer, ? extends Task<? super SnifferEntity>>>builder()
                .addAll(originalList)
                .add(Pair.of(2, new SelfFeedBehavior(entity -> 1.25F)))
                .build();
    }
}
