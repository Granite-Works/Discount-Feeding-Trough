package com.polymer.feedingtrough.client;

import com.polymer.feedingtrough.DiscountFeedingTroughMod;
import com.polymer.feedingtrough.network.TroughPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

// Custom payload codecs: register only in TroughNetworking (ModInitializer). Re-registering here crashes.
public final class TroughClientNetworking {
    private TroughClientNetworking() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(TroughPayloads.SYNC_ID, (payload, context) ->
                context.client().execute(() -> {
                    DiscountFeedingTroughMod.LOGGER.info(
                            "[feeding trough] Received config sync for {}, opening screen",
                            payload.pos());
                    context.client().setScreen(new TroughConfigScreen(
                            payload.pos(),
                            payload.enabled(),
                            payload.rangeBlocks(),
                            payload.cooldownSeconds()));
                }));
    }
}
