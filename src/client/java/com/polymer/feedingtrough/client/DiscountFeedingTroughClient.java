package com.polymer.feedingtrough.client;

import com.polymer.feedingtrough.DiscountFeedingTroughMod;
import com.polymer.feedingtrough.item.FeedingSpatulaItem;
import com.polymer.feedingtrough.network.TroughPayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class DiscountFeedingTroughClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TroughClientNetworking.register();

        FeedingSpatulaItem.setClientOpenTroughConfigHandler(pos -> {
            ClientPlayNetworking.send(new TroughPayloads.RequestTroughConfigPayload(pos));
            DiscountFeedingTroughMod.LOGGER.info("[feeding trough] Requested trough config UI for {}", pos);
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            ClientPlayNetworking.send(new TroughPayloads.HandshakePayload());
            DiscountFeedingTroughMod.LOGGER.info("[feeding trough] Sent mod client handshake to server");
        });
    }
}
