package com.polymer.feedingtrough.screen;

import com.polymer.feedingtrough.block.entity.FeedingTroughBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;

public class FeedingTroughScreenHandler extends ScreenHandler {
    private static final int FOOD_SLOTS = 5;
    private final Inventory troughInventory;

    public FeedingTroughScreenHandler(int syncId, PlayerInventory playerInventory, Inventory troughInventory) {
        super(ScreenHandlerType.HOPPER, syncId);
        this.troughInventory = troughInventory;
        if (!(troughInventory instanceof FeedingTroughBlockEntity be)) {
            throw new IllegalArgumentException("Expected FeedingTroughBlockEntity");
        }
        troughInventory.onOpen(playerInventory.player);

        for (int i = 0; i < FOOD_SLOTS; i++) {
            this.addSlot(new FoodOnlySlot(troughInventory, i, 44 + i * 18, 20));
        }

        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 51 + row * 18));
            }
        }
        for (int col = 0; col < 9; ++col) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 109));
        }
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot.hasStack()) {
            ItemStack originalStack = slot.getStack();
            newStack = originalStack.copy();
            if (slotIndex < FOOD_SLOTS) {
                if (!this.insertItem(originalStack, FOOD_SLOTS, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!this.insertItem(originalStack, 0, FOOD_SLOTS, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (originalStack.isEmpty()) {
                slot.setStack(ItemStack.EMPTY);
            } else {
                slot.markDirty();
            }
        }
        return newStack;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return this.troughInventory.canPlayerUse(player);
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        this.troughInventory.onClose(player);
    }

    private static class FoodOnlySlot extends Slot {
        public FoodOnlySlot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean canInsert(ItemStack stack) {
            return FeedingTroughBlockEntity.isAnimalFood(stack);
        }
    }
}
