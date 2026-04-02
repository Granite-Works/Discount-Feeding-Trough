package com.polymer.feedingtrough.network;

import net.minecraft.server.network.ServerPlayerEntity;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks players whose client has this mod installed (handshake packet received).
 */
public final class ServerClientModState {
    private static final ConcurrentHashMap<UUID, Boolean> HAS_MOD = new ConcurrentHashMap<>();

    private ServerClientModState() {
    }

    public static boolean hasModClient(ServerPlayerEntity player) {
        return Boolean.TRUE.equals(HAS_MOD.get(player.getUuid()));
    }

    public static void setHasMod(ServerPlayerEntity player, boolean value) {
        if (value) {
            HAS_MOD.put(player.getUuid(), true);
        } else {
            HAS_MOD.remove(player.getUuid());
        }
    }

    public static void remove(UUID playerId) {
        HAS_MOD.remove(playerId);
    }
}
