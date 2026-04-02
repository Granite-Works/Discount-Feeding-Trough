package com.polymer.feedingtrough.block.entity;

import com.polymer.feedingtrough.DiscountFeedingTroughMod;
import com.polymer.feedingtrough.block.FeedingTroughBlock;
import com.polymer.feedingtrough.screen.FeedingTroughScreenHandler;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.List;
import java.util.UUID;

public class FeedingTroughBlockEntity extends BlockEntity implements Inventory, NamedScreenHandlerFactory {
    public static final int INVENTORY_SIZE = 5;
    public static final int MIN_DETECTION_RANGE = 3;
    public static final int MAX_DETECTION_RANGE = 16;
    public static final int DEFAULT_DETECTION_RANGE = 8;
    public static final int MIN_FEED_COOLDOWN_SECONDS = 300;
    public static final int MAX_FEED_COOLDOWN_SECONDS = 600;
    public static final int DEFAULT_FEED_COOLDOWN_SECONDS = 300;

    private static final String NBT_STORED_EXP = "StoredExp";
    private static final String NBT_ENABLED = "TroughEnabled";
    private static final String NBT_DETECTION_RANGE = "DetectionRange";
    private static final String NBT_FEED_COOLDOWN = "FeedCooldownSeconds";
    private static final String NBT_LAST_FED = "LastFedByMob";

    private final DefaultedList<ItemStack> inventory = DefaultedList.ofSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private int storedExp = 0;

    private boolean enabled = true;
    private int detectionRange = DEFAULT_DETECTION_RANGE;
    private int feedCooldownSeconds = DEFAULT_FEED_COOLDOWN_SECONDS;
    private final Object2LongOpenHashMap<UUID> lastFedByMob = new Object2LongOpenHashMap<>();

    public FeedingTroughBlockEntity(BlockPos pos, BlockState state) {
        super(DiscountFeedingTroughMod.FEEDING_TROUGH_BLOCK_ENTITY, pos, state);
    }

    public static void tick(World world, BlockPos pos, BlockState state, FeedingTroughBlockEntity be) {
        if (world.isClient()) return;

        int totalCount = 0;
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            ItemStack stack = be.inventory.get(i);
            if (!stack.isEmpty()) totalCount += stack.getCount();
        }
        int newLevel = totalCount == 0 ? 0 : Math.min((totalCount - 1) / 80 + 1, 4);

        int currentLevel = state.get(FeedingTroughBlock.LEVEL);
        if (currentLevel != newLevel) {
            world.setBlockState(pos, state.with(FeedingTroughBlock.LEVEL, newLevel), Block.NOTIFY_ALL);
        }

        be.gatherExperienceOrbs(world, pos);
        if (world.getServer() != null && world.getServer().getTicks() % 100 == 0) {
            be.pruneStaleFedEntries(world.getServer().getTicks());
        }
    }

    private void pruneStaleFedEntries(long serverTick) {
        long maxAgeTicks = (long) MAX_FEED_COOLDOWN_SECONDS * 20L * 2L;
        lastFedByMob.object2LongEntrySet().removeIf(e -> serverTick - e.getLongValue() > maxAgeTicks);
    }

    public boolean isTroughEnabled() {
        return enabled;
    }

    public void setTroughEnabled(boolean enabled) {
        this.enabled = enabled;
        markDirty();
    }

    public int getDetectionRange() {
        return detectionRange;
    }

    public void setDetectionRange(int detectionRange) {
        this.detectionRange = clamp(detectionRange, MIN_DETECTION_RANGE, MAX_DETECTION_RANGE);
        markDirty();
    }

    public int getFeedCooldownSeconds() {
        return feedCooldownSeconds;
    }

    public void setFeedCooldownSeconds(int seconds) {
        this.feedCooldownSeconds = clamp(seconds, MIN_FEED_COOLDOWN_SECONDS, MAX_FEED_COOLDOWN_SECONDS);
        markDirty();
    }

    public void resetSettingsToDefaults() {
        this.enabled = true;
        this.detectionRange = DEFAULT_DETECTION_RANGE;
        this.feedCooldownSeconds = DEFAULT_FEED_COOLDOWN_SECONDS;
        this.lastFedByMob.clear();
        markDirty();
    }

    public boolean canAnimalFeedFromTrough(AnimalEntity animal, long serverTick) {
        if (!enabled) return false;
        if (animal.isBaby()) return false;
        if (!animal.canEat()) return false;
        long last = lastFedByMob.getOrDefault(animal.getUuid(), -1L);
        if (last < 0) return true;
        long cooldownTicks = (long) feedCooldownSeconds * 20L;
        return serverTick - last >= cooldownTicks;
    }

    public void recordMobFed(AnimalEntity animal, long serverTick) {
        if (lastFedByMob.size() > 256) {
            pruneStaleFedEntries(serverTick);
        }
        lastFedByMob.put(animal.getUuid(), serverTick);
        markDirty();
    }

    public static long getServerTick(MinecraftServer server) {
        return server.getTicks();
    }

    private static int clamp(int v, int min, int max) {
        return Math.min(max, Math.max(min, v));
    }

    private boolean playersAround(World world, BlockPos pos) {
        Box area = new Box(
                pos.getX() - 5, pos.getY() - 2, pos.getZ() - 5,
                pos.getX() + 5, pos.getY() + 2, pos.getZ() + 5
        );
        return !world.getEntitiesByClass(PlayerEntity.class, area, e -> true).isEmpty();
    }

    public void gatherExperienceOrbs(World world, BlockPos pos) {
        if (playersAround(world, pos)) return;

        Box area = new Box(
                pos.getX() - 2, pos.getY() - 2, pos.getZ() - 2,
                pos.getX() + 2, pos.getY() + 2, pos.getZ() + 2
        );
        List<ExperienceOrbEntity> orbs = world.getEntitiesByClass(ExperienceOrbEntity.class, area, e -> true);
        if (orbs.isEmpty()) return;

        orbs.forEach(orb -> {
            this.storedExp += orb.getValue();
            orb.discard();
        });
        markDirty();
    }

    public void dropStoredXp(World world, PlayerEntity player) {
        if (this.storedExp == 0) return;

        ExperienceOrbEntity entity = new ExperienceOrbEntity(
                world, player.getX(), player.getY() + 0.5, player.getZ(), this.storedExp
        );
        world.spawnEntity(entity);
        this.storedExp = 0;
        markDirty();
    }

    public DefaultedList<ItemStack> getItems() {
        return inventory;
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        Inventories.writeData(view, this.inventory);
        view.putInt(NBT_STORED_EXP, this.storedExp);
        view.putBoolean(NBT_ENABLED, this.enabled);
        view.putInt(NBT_DETECTION_RANGE, this.detectionRange);
        view.putInt(NBT_FEED_COOLDOWN, this.feedCooldownSeconds);
        view.putString(NBT_LAST_FED, serializeLastFed());
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        this.inventory.clear();
        Inventories.readData(view, this.inventory);
        this.storedExp = view.getInt(NBT_STORED_EXP, 0);
        this.enabled = view.getBoolean(NBT_ENABLED, true);
        this.detectionRange = clamp(view.getInt(NBT_DETECTION_RANGE, DEFAULT_DETECTION_RANGE), MIN_DETECTION_RANGE, MAX_DETECTION_RANGE);
        this.feedCooldownSeconds = clamp(view.getInt(NBT_FEED_COOLDOWN, DEFAULT_FEED_COOLDOWN_SECONDS), MIN_FEED_COOLDOWN_SECONDS, MAX_FEED_COOLDOWN_SECONDS);
        this.lastFedByMob.clear();
        deserializeLastFed(view.getString(NBT_LAST_FED, ""));
    }

    private String serializeLastFed() {
        if (lastFedByMob.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (var e : lastFedByMob.object2LongEntrySet()) {
            if (sb.length() > 0) sb.append(',');
            sb.append(e.getKey()).append(':').append(e.getLongValue());
        }
        return sb.toString();
    }

    private void deserializeLastFed(String s) {
        if (s.isEmpty()) return;
        for (String part : s.split(",")) {
            int idx = part.indexOf(':');
            if (idx <= 0) continue;
            try {
                UUID u = UUID.fromString(part.substring(0, idx));
                long tick = Long.parseLong(part.substring(idx + 1));
                lastFedByMob.put(u, tick);
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public int size() {
        return INVENTORY_SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            if (!inventory.get(i).isEmpty()) return false;
        }
        return true;
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        return isAnimalFood(stack);
    }

    public static boolean isAnimalFood(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.isIn(ItemTags.CHICKEN_FOOD)
                || stack.isIn(ItemTags.COW_FOOD)
                || stack.isIn(ItemTags.PIG_FOOD)
                || stack.isIn(ItemTags.SHEEP_FOOD)
                || stack.isIn(ItemTags.RABBIT_FOOD)
                || stack.isIn(ItemTags.HORSE_FOOD)
                || stack.isIn(ItemTags.GOAT_FOOD)
                || stack.isIn(ItemTags.FROG_FOOD)
                || stack.isIn(ItemTags.CAMEL_FOOD)
                || stack.isIn(ItemTags.ARMADILLO_FOOD)
                || stack.isIn(ItemTags.SNIFFER_FOOD)
                || stack.isIn(ItemTags.CAT_FOOD)
                || stack.isIn(ItemTags.WOLF_FOOD)
                || stack.isIn(ItemTags.OCELOT_FOOD)
                || stack.isIn(ItemTags.TURTLE_FOOD)
                || stack.isIn(ItemTags.PARROT_FOOD)
                || stack.isIn(ItemTags.FOX_FOOD)
                || stack.isIn(ItemTags.PANDA_FOOD)
                || stack.isIn(ItemTags.HOGLIN_FOOD)
                || stack.isIn(ItemTags.STRIDER_FOOD)
                || stack.isIn(ItemTags.AXOLOTL_FOOD)
                || stack.isOf(Items.TROPICAL_FISH);
    }

    @Override
    public ItemStack getStack(int slot) {
        return inventory.get(slot);
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        ItemStack result = Inventories.splitStack(this.inventory, slot, amount);
        if (!result.isEmpty()) markDirty();
        return result;
    }

    @Override
    public ItemStack removeStack(int slot) {
        return Inventories.removeStack(this.inventory, slot);
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        this.inventory.set(slot, stack);
        if (stack.getCount() > this.getMaxCountPerStack()) {
            stack.setCount(this.getMaxCountPerStack());
        }
        markDirty();
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return Inventory.canPlayerUse(this, player);
    }

    @Override
    public void clear() {
        this.inventory.clear();
        markDirty();
    }

    @Override
    public Text getDisplayName() {
        return Text.translatable("block.discount_feeding_trough.feeding_trough");
    }

    @Override
    public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new FeedingTroughScreenHandler(syncId, playerInventory, this);
    }
}
