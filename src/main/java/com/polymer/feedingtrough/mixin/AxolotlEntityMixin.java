package com.polymer.feedingtrough.mixin;

import com.google.common.collect.ImmutableList;
import com.polymer.feedingtrough.DiscountFeedingTroughMod;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.sensor.Sensor;
import net.minecraft.entity.ai.brain.sensor.SensorType;
import net.minecraft.entity.passive.AxolotlEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AxolotlEntity.class)
public class AxolotlEntityMixin {
    @Mutable @Shadow @Final
    private static ImmutableList<SensorType<? extends Sensor<? super AxolotlEntity>>> SENSORS;

    @Mutable @Shadow @Final
    private static ImmutableList<MemoryModuleType<?>> MEMORY_MODULES;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void addFeedingTroughSensorAndMemory(CallbackInfo ci) {
        SENSORS = ImmutableList.<SensorType<? extends Sensor<? super AxolotlEntity>>>builder()
                .addAll(SENSORS)
                .add(DiscountFeedingTroughMod.AXOLOTL_TROUGH_SENSOR)
                .build();
        MEMORY_MODULES = ImmutableList.<MemoryModuleType<?>>builder()
                .addAll(MEMORY_MODULES)
                .add(DiscountFeedingTroughMod.FEEDING_TROUGH_MEMORY)
                .build();
    }
}
