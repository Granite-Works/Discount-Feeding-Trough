package com.polymer.feedingtrough;

import com.polymer.feedingtrough.block.FeedingTroughBlock;
import com.polymer.feedingtrough.block.entity.FeedingTroughBlockEntity;
import com.polymer.feedingtrough.command.FeedingTroughCommands;
import com.polymer.feedingtrough.network.ServerClientModState;
import com.polymer.feedingtrough.network.TroughNetworking;
import com.polymer.feedingtrough.entity.ai.sensor.FeedingTroughSensor;
import com.polymer.feedingtrough.interaction.FeedingSpatulaInteraction;
import com.polymer.feedingtrough.item.FeedingSpatulaItem;
import com.polymer.feedingtrough.item.FeedingTroughPolymerItem;
import eu.pb4.polymer.core.api.block.PolymerBlockUtils;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import eu.pb4.polymer.rsm.api.RegistrySyncUtils;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.sensor.SensorType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

public class DiscountFeedingTroughMod implements ModInitializer {
    public static final String MOD_ID = "discount_feeding_trough";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final Identifier FEEDING_TROUGH_ID = Identifier.of(MOD_ID, "feeding_trough");

    public static final Identifier FEEDING_SPATULA_ID = Identifier.of(MOD_ID, "feeding_spatula");

    public static final Block FEEDING_TROUGH_BLOCK = new FeedingTroughBlock(
            AbstractBlock.Settings.create()
                    .strength(0.2f)
                    .sounds(BlockSoundGroup.WOOD)
                    .nonOpaque()
                    .burnable()
                    .registryKey(RegistryKey.of(RegistryKeys.BLOCK, FEEDING_TROUGH_ID))
    );

    public static final Item FEEDING_TROUGH_ITEM = new FeedingTroughPolymerItem(
            FEEDING_TROUGH_BLOCK,
            new Item.Settings()
                    .registryKey(RegistryKey.of(RegistryKeys.ITEM, FEEDING_TROUGH_ID))
                    .useBlockPrefixedTranslationKey()
    );

    public static final Item FEEDING_SPATULA_ITEM = new FeedingSpatulaItem(
            new Item.Settings()
                    .registryKey(RegistryKey.of(RegistryKeys.ITEM, FEEDING_SPATULA_ID))
    );

    @SuppressWarnings("deprecation")
    public static final BlockEntityType<FeedingTroughBlockEntity> FEEDING_TROUGH_BLOCK_ENTITY =
            FabricBlockEntityTypeBuilder.create(FeedingTroughBlockEntity::new, FEEDING_TROUGH_BLOCK).build();

    public static final MemoryModuleType<FeedingTroughBlockEntity> FEEDING_TROUGH_MEMORY =
            new MemoryModuleType<>(Optional.empty());

    public static final SensorType<FeedingTroughSensor> AXOLOTL_TROUGH_SENSOR =
            new SensorType<>(() -> new FeedingTroughSensor(stack -> stack.isOf(Items.TROPICAL_FISH)));

    public static final SensorType<FeedingTroughSensor> GOAT_TROUGH_SENSOR =
            new SensorType<>(() -> new FeedingTroughSensor(stack -> stack.isIn(ItemTags.GOAT_FOOD)));

    public static final SensorType<FeedingTroughSensor> FROG_TROUGH_SENSOR =
            new SensorType<>(() -> new FeedingTroughSensor(stack -> stack.isIn(ItemTags.FROG_FOOD)));

    public static final SensorType<FeedingTroughSensor> CAMEL_TROUGH_SENSOR =
            new SensorType<>(() -> new FeedingTroughSensor(stack -> stack.isIn(ItemTags.CAMEL_FOOD)));

    public static final SensorType<FeedingTroughSensor> ARMADILLO_TROUGH_SENSOR =
            new SensorType<>(() -> new FeedingTroughSensor(stack -> stack.isIn(ItemTags.ARMADILLO_FOOD)));

    public static final SensorType<FeedingTroughSensor> SNIFFER_TROUGH_SENSOR =
            new SensorType<>(() -> new FeedingTroughSensor(stack -> stack.isIn(ItemTags.SNIFFER_FOOD)));

    @Override
    public void onInitialize() {
        invalidateResourcePackIfVersionChanged();

        PolymerResourcePackUtils.addModAssets(MOD_ID);
        // Do not markAsRequired(): Bedrock via Geyser is prompted to download that Java-only pack, which often
        // shows as 0 MB and never delivers Bedrock .lang files. Modded Java clients load assets from the JAR.

        Registry.register(Registries.BLOCK, FEEDING_TROUGH_ID, FEEDING_TROUGH_BLOCK);
        RegistrySyncUtils.setServerEntry(Registries.BLOCK, FEEDING_TROUGH_ID);
        Registry.register(Registries.ITEM, FEEDING_TROUGH_ID, FEEDING_TROUGH_ITEM);
        RegistrySyncUtils.setServerEntry(Registries.ITEM, FEEDING_TROUGH_ID);
        Registry.register(Registries.ITEM, FEEDING_SPATULA_ID, FEEDING_SPATULA_ITEM);
        RegistrySyncUtils.setServerEntry(Registries.ITEM, FEEDING_SPATULA_ID);
        Registry.register(Registries.BLOCK_ENTITY_TYPE, FEEDING_TROUGH_ID, FEEDING_TROUGH_BLOCK_ENTITY);

        PolymerBlockUtils.registerBlockEntity(FEEDING_TROUGH_BLOCK_ENTITY);

        Registry.register(Registries.MEMORY_MODULE_TYPE, FEEDING_TROUGH_ID, FEEDING_TROUGH_MEMORY);
        RegistrySyncUtils.setServerEntry(Registries.MEMORY_MODULE_TYPE, FEEDING_TROUGH_ID);

        Registry.register(Registries.SENSOR_TYPE, Identifier.of(MOD_ID, "axolotl_temptations"), AXOLOTL_TROUGH_SENSOR);
        Registry.register(Registries.SENSOR_TYPE, Identifier.of(MOD_ID, "goat_temptations"), GOAT_TROUGH_SENSOR);
        Registry.register(Registries.SENSOR_TYPE, Identifier.of(MOD_ID, "frog_temptations"), FROG_TROUGH_SENSOR);
        Registry.register(Registries.SENSOR_TYPE, Identifier.of(MOD_ID, "camel_temptations"), CAMEL_TROUGH_SENSOR);
        Registry.register(Registries.SENSOR_TYPE, Identifier.of(MOD_ID, "armadillo_temptations"), ARMADILLO_TROUGH_SENSOR);
        Registry.register(Registries.SENSOR_TYPE, Identifier.of(MOD_ID, "sniffer_temptations"), SNIFFER_TROUGH_SENSOR);
        RegistrySyncUtils.setServerEntry(Registries.SENSOR_TYPE, Identifier.of(MOD_ID, "axolotl_temptations"));
        RegistrySyncUtils.setServerEntry(Registries.SENSOR_TYPE, Identifier.of(MOD_ID, "goat_temptations"));
        RegistrySyncUtils.setServerEntry(Registries.SENSOR_TYPE, Identifier.of(MOD_ID, "frog_temptations"));
        RegistrySyncUtils.setServerEntry(Registries.SENSOR_TYPE, Identifier.of(MOD_ID, "camel_temptations"));
        RegistrySyncUtils.setServerEntry(Registries.SENSOR_TYPE, Identifier.of(MOD_ID, "armadillo_temptations"));
        RegistrySyncUtils.setServerEntry(Registries.SENSOR_TYPE, Identifier.of(MOD_ID, "sniffer_temptations"));

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(entries -> {
            entries.add(FEEDING_TROUGH_ITEM);
            entries.add(FEEDING_SPATULA_ITEM);
        });

        TroughNetworking.register();

        FeedingSpatulaInteraction.register();

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            FeedingSpatulaInteraction.removeSession(handler.getPlayer().getUuid());
            ServerClientModState.remove(handler.getPlayer().getUuid());
        });

        CommandRegistrationCallback.EVENT.register(FeedingTroughCommands::register);

        LOGGER.info("Discount Feeding Trough (Polymer) initialized");
    }

    private void invalidateResourcePackIfVersionChanged() {
        String currentVersion = FabricLoader.getInstance()
                .getModContainer(MOD_ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");

        Path versionFile = FabricLoader.getInstance().getConfigDir()
                .resolve(MOD_ID + "/last_version.txt");

        String lastVersion = "";
        try {
            if (Files.exists(versionFile)) {
                lastVersion = Files.readString(versionFile).trim();
            }
        } catch (IOException e) {
            LOGGER.warn("Could not read version file", e);
        }

        if (!currentVersion.equals(lastVersion)) {
            Path resourcePack = Path.of("polymer/resource_pack.zip");
            if (Files.exists(resourcePack)) {
                try {
                    Files.delete(resourcePack);
                    LOGGER.info("Mod version changed ({} -> {}), cleared resource pack cache",
                            lastVersion.isEmpty() ? "fresh install" : lastVersion, currentVersion);
                } catch (IOException e) {
                    LOGGER.warn("Failed to delete stale resource pack", e);
                }
            }

            try {
                Files.createDirectories(versionFile.getParent());
                Files.writeString(versionFile, currentVersion);
            } catch (IOException e) {
                LOGGER.warn("Could not write version file", e);
            }
        }
    }
}
