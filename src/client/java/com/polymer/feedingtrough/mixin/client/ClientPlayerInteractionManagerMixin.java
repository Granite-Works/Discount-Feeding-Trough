package com.polymer.feedingtrough.mixin.client;

import com.polymer.feedingtrough.DiscountFeedingTroughMod;
import com.polymer.feedingtrough.block.entity.FeedingTroughBlockEntity;
import com.polymer.feedingtrough.item.FeedingSpatulaItem;
import eu.pb4.polymer.core.api.item.PolymerItemUtils;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class ClientPlayerInteractionManagerMixin {
    @Inject(method = "interactBlock", at = @At("HEAD"), cancellable = true)
    private void feedingtrough$spatulaOpenConfig(
            ClientPlayerEntity player,
            Hand hand,
            BlockHitResult hitResult,
            CallbackInfoReturnable<ActionResult> cir) {
        World world = player.getEntityWorld();
        if (!world.isClient()) {
            return;
        }
        ItemStack stack = player.getStackInHand(hand);
        if (!holdingSpatulaIncludingPolymerClient(stack, world)) {
            return;
        }
        Consumer<BlockPos> handler = FeedingSpatulaItem.getClientOpenTroughConfigHandler();
        if (handler == null) {
            return;
        }
        BlockPos pos = hitResult.getBlockPos();
        if (!isTroughOnClient(world, pos)) {
            return;
        }
        DiscountFeedingTroughMod.LOGGER.info("[feeding trough] Mixin detected spatula + trough at {}, invoking handler", pos);
        handler.accept(pos);
        cir.setReturnValue(ActionResult.SUCCESS);
    }

    private static boolean isTroughOnClient(World world, BlockPos pos) {
        if (world.getBlockState(pos).isOf(DiscountFeedingTroughMod.FEEDING_TROUGH_BLOCK)) {
            return true;
        }
        return world.getBlockEntity(pos) instanceof FeedingTroughBlockEntity;
    }

    private static boolean holdingSpatulaIncludingPolymerClient(ItemStack stack, World world) {
        if (stack.isOf(DiscountFeedingTroughMod.FEEDING_SPATULA_ITEM)) {
            return true;
        }
        ItemStack real = PolymerItemUtils.getRealItemStack(stack, world.getRegistryManager());
        if (real.isOf(DiscountFeedingTroughMod.FEEDING_SPATULA_ITEM)) {
            return true;
        }
        var serverId = PolymerItemUtils.getServerIdentifier(stack);
        return serverId != null && serverId.equals(DiscountFeedingTroughMod.FEEDING_SPATULA_ID);
    }
}
