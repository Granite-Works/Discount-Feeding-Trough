package com.polymer.feedingtrough.network;

import com.polymer.feedingtrough.DiscountFeedingTroughMod;
import com.polymer.feedingtrough.block.entity.FeedingTroughBlockEntity;
import com.polymer.feedingtrough.util.BedrockPlayerHelper;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public final class TroughNetworking {
    private TroughNetworking() {
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(TroughPayloads.HANDSHAKE_ID, TroughPayloads.HANDSHAKE_CODEC);
        PayloadTypeRegistry.playC2S().register(TroughPayloads.REQUEST_ID, TroughPayloads.REQUEST_CODEC);
        PayloadTypeRegistry.playC2S().register(TroughPayloads.APPLY_ID, TroughPayloads.APPLY_CODEC);
        PayloadTypeRegistry.playS2C().register(TroughPayloads.SYNC_ID, TroughPayloads.SYNC_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(TroughPayloads.HANDSHAKE_ID, (payload, context) ->
                context.server().execute(() -> {
                    var player = context.player();
                    ServerClientModState.setHasMod(player, true);
                    DiscountFeedingTroughMod.LOGGER.info("[feeding trough] Mod client handshake from {}", player.getName().getString());
                }));

        ServerPlayNetworking.registerGlobalReceiver(TroughPayloads.REQUEST_ID, (payload, context) ->
                context.server().execute(() -> handleRequest(context.player(), payload.pos())));

        ServerPlayNetworking.registerGlobalReceiver(TroughPayloads.APPLY_ID, (payload, context) ->
                context.server().execute(() -> handleApply(context.player(), payload)));
    }

    private static void handleRequest(ServerPlayerEntity player, BlockPos pos) {
        if (BedrockPlayerHelper.isBedrockPlayer(player.getUuid())) {
            DiscountFeedingTroughMod.LOGGER.debug("[feeding trough] Ignored config request at {} (Bedrock player)", pos);
            return;
        }
        if (!ServerClientModState.hasModClient(player)) {
            DiscountFeedingTroughMod.LOGGER.debug(
                    "[feeding trough] Ignored config request at {} (no mod handshake yet for {})",
                    pos,
                    player.getName().getString());
            return;
        }
        if (!(player.getEntityWorld().getBlockEntity(pos) instanceof FeedingTroughBlockEntity trough)) {
            DiscountFeedingTroughMod.LOGGER.debug("[feeding trough] Ignored config request at {} (no trough block entity)", pos);
            return;
        }
        if (!canInteract(player, trough)) {
            DiscountFeedingTroughMod.LOGGER.debug("[feeding trough] Ignored config request at {} (cannot interact / reach)", pos);
            return;
        }
        sendTroughConfigSync(player, trough);
    }

    /**
     * Opens the Java config screen on the client (same packet as a successful {@code request_trough_config}).
     * Used when the server handles spatula + trough so clients are not required to recognize the block under Polymer’s
     * composter disguise.
     */
    public static void sendTroughConfigSync(ServerPlayerEntity player, FeedingTroughBlockEntity trough) {
        BlockPos pos = trough.getPos();
        DiscountFeedingTroughMod.LOGGER.info("[feeding trough] Sending trough config sync for {} to {}", pos, player.getName().getString());
        ServerPlayNetworking.send(player, new TroughPayloads.TroughConfigSyncPayload(
                pos,
                trough.isTroughEnabled(),
                trough.getDetectionRange(),
                trough.getFeedCooldownSeconds()));
    }

    /** @return true if the sync packet was sent */
    public static boolean trySendTroughConfigUi(ServerPlayerEntity player, FeedingTroughBlockEntity trough) {
        if (BedrockPlayerHelper.isBedrockPlayer(player.getUuid())) {
            return false;
        }
        if (!ServerClientModState.hasModClient(player)) {
            return false;
        }
        if (!canInteract(player, trough)) {
            return false;
        }
        sendTroughConfigSync(player, trough);
        return true;
    }

    private static void handleApply(ServerPlayerEntity player, TroughPayloads.ApplyTroughConfigPayload payload) {
        if (BedrockPlayerHelper.isBedrockPlayer(player.getUuid())) {
            DiscountFeedingTroughMod.LOGGER.debug("[feeding trough] Ignored apply at {} (Bedrock player)", payload.pos());
            return;
        }
        if (!ServerClientModState.hasModClient(player)) {
            DiscountFeedingTroughMod.LOGGER.debug("[feeding trough] Ignored apply (no mod handshake for {})", player.getName().getString());
            return;
        }
        BlockPos pos = payload.pos();
        if (!(player.getEntityWorld().getBlockEntity(pos) instanceof FeedingTroughBlockEntity trough)) {
            DiscountFeedingTroughMod.LOGGER.debug("[feeding trough] Ignored apply at {} (no trough block entity)", pos);
            return;
        }
        if (!canInteract(player, trough)) {
            DiscountFeedingTroughMod.LOGGER.debug("[feeding trough] Ignored apply at {} (cannot interact / reach)", pos);
            return;
        }
        trough.setTroughEnabled(payload.enabled());
        trough.setDetectionRange(payload.rangeBlocks());
        trough.setFeedCooldownSeconds(payload.cooldownSeconds());
        DiscountFeedingTroughMod.LOGGER.info(
                "[feeding trough] Applied config at {} (enabled={}, range={}, cooldown={}s) for {}",
                pos,
                payload.enabled(),
                payload.rangeBlocks(),
                payload.cooldownSeconds(),
                player.getName().getString());
    }

    private static boolean canInteract(ServerPlayerEntity player, FeedingTroughBlockEntity trough) {
        if (player.getEntityWorld() != trough.getWorld()) {
            return false;
        }
        if (player.squaredDistanceTo(
                trough.getPos().getX() + 0.5,
                trough.getPos().getY() + 0.5,
                trough.getPos().getZ() + 0.5) > 64) {
            return false;
        }
        BlockEntity be = player.getEntityWorld().getBlockEntity(trough.getPos());
        return be == trough;
    }
}
