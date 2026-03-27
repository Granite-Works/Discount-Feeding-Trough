package com.polymer.feedingtrough.item;

import com.polymer.feedingtrough.AnimalFeedingTroughMod;
import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.block.BlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

public class FeedingSpatulaItem extends Item implements PolymerItem {
    private static final Identifier SPATULA_MODEL = Identifier.of(AnimalFeedingTroughMod.MOD_ID, "feeding_spatula");

    public FeedingSpatulaItem(Settings settings) {
        super(settings);
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
        return Items.WOODEN_HOE;
    }

    @Override
    @Nullable
    public Identifier getPolymerItemModel(ItemStack stack, PacketContext context) {
        return SPATULA_MODEL;
    }

    @Override
    public boolean isPolymerBlockInteraction(BlockState state, ServerPlayerEntity player, Hand hand,
                                              ItemStack stack, ServerWorld world,
                                              BlockHitResult blockHitResult, ActionResult actionResult) {
        return state.getBlock() == AnimalFeedingTroughMod.FEEDING_TROUGH_BLOCK;
    }
}
