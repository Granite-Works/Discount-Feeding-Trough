package com.polymer.feedingtrough.item;

import com.polymer.feedingtrough.DiscountFeedingTroughMod;
import eu.pb4.polymer.core.api.item.PolymerBlockItem;
import eu.pb4.polymer.core.api.item.PolymerItemUtils;
import net.minecraft.block.Block;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

public class FeedingTroughPolymerItem extends PolymerBlockItem {
    private static final Identifier ITEM_MODEL = Identifier.of(DiscountFeedingTroughMod.MOD_ID, "feeding_trough");

    public FeedingTroughPolymerItem(Block block, Settings settings) {
        super(block, settings, Items.COMPOSTER);
    }

    @Override
    public ItemStack getPolymerItemStack(ItemStack itemStack, TooltipType tooltipType, PacketContext context) {
        ItemStack out = PolymerItemUtils.createItemStack(itemStack, tooltipType, context);
        out.set(DataComponentTypes.ITEM_NAME, Text.literal("Discount's Feeding Trough"));
        return out;
    }

    @Override
    @Nullable
    public Identifier getPolymerItemModel(ItemStack stack, PacketContext context) {
        return ITEM_MODEL;
    }
}
