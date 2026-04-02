package com.polymer.feedingtrough.item;

import com.polymer.feedingtrough.DiscountFeedingTroughMod;
import com.polymer.feedingtrough.block.FeedingTroughBlock;
import com.polymer.feedingtrough.block.entity.FeedingTroughBlockEntity;
import com.polymer.feedingtrough.interaction.FeedingSpatulaInteraction;
import eu.pb4.polymer.core.api.item.PolymerItem;
import eu.pb4.polymer.core.api.item.PolymerItemUtils;
import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

import java.util.function.Consumer;

public class FeedingSpatulaItem extends Item implements PolymerItem {
    private static final Identifier SPATULA_MODEL = Identifier.of(DiscountFeedingTroughMod.MOD_ID, "feeding_spatula");

    /** Set from the client entrypoint only. Item {@code useOnBlock} runs before block-use callbacks for this interaction. */
    @Nullable
    private static Consumer<BlockPos> clientOpenTroughConfig;

    public FeedingSpatulaItem(Settings settings) {
        super(settings);
    }

    public static void setClientOpenTroughConfigHandler(@Nullable Consumer<BlockPos> handler) {
        clientOpenTroughConfig = handler;
    }

    @Nullable
    public static Consumer<BlockPos> getClientOpenTroughConfigHandler() {
        return clientOpenTroughConfig;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        if (world.isClient()) {
            Consumer<BlockPos> handler = clientOpenTroughConfig;
            if (handler != null) {
                PlayerEntity player = context.getPlayer();
                if (player != null && FeedingSpatulaInteraction.holdingFeedingSpatula(player)) {
                    boolean isTrough = world.getBlockState(pos).isOf(DiscountFeedingTroughMod.FEEDING_TROUGH_BLOCK)
                            || world.getBlockEntity(pos) instanceof FeedingTroughBlockEntity;
                    if (isTrough) {
                        handler.accept(pos);
                        return ActionResult.SUCCESS;
                    }
                }
            }
        }
        return super.useOnBlock(context);
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
        return Items.IRON_HOE;
    }

    @Override
    public ItemStack getPolymerItemStack(ItemStack itemStack, TooltipType tooltipType, PacketContext context) {
        ItemStack out = PolymerItemUtils.createItemStack(itemStack, tooltipType, context);
        out.set(DataComponentTypes.ITEM_NAME, Text.literal("Discount's Feeding Spatula"));
        return out;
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
        return state.getBlock() == DiscountFeedingTroughMod.FEEDING_TROUGH_BLOCK;
    }
}
