package com.polymer.feedingtrough.network;

import com.polymer.feedingtrough.DiscountFeedingTroughMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class TroughPayloads {
    public static final CustomPayload.Id<HandshakePayload> HANDSHAKE_ID =
            new CustomPayload.Id<>(Identifier.of(DiscountFeedingTroughMod.MOD_ID, "handshake"));
    public static final PacketCodec<RegistryByteBuf, HandshakePayload> HANDSHAKE_CODEC =
            PacketCodec.unit(new HandshakePayload());

    public static final CustomPayload.Id<RequestTroughConfigPayload> REQUEST_ID =
            new CustomPayload.Id<>(Identifier.of(DiscountFeedingTroughMod.MOD_ID, "request_trough_config"));
    public static final PacketCodec<RegistryByteBuf, RequestTroughConfigPayload> REQUEST_CODEC =
            PacketCodec.tuple(BlockPos.PACKET_CODEC, RequestTroughConfigPayload::pos, RequestTroughConfigPayload::new);

    public static final CustomPayload.Id<ApplyTroughConfigPayload> APPLY_ID =
            new CustomPayload.Id<>(Identifier.of(DiscountFeedingTroughMod.MOD_ID, "apply_trough_config"));
    public static final PacketCodec<RegistryByteBuf, ApplyTroughConfigPayload> APPLY_CODEC = PacketCodec.tuple(
            BlockPos.PACKET_CODEC, ApplyTroughConfigPayload::pos,
            PacketCodecs.VAR_INT, p -> p.enabled() ? 1 : 0,
            PacketCodecs.VAR_INT, ApplyTroughConfigPayload::rangeBlocks,
            PacketCodecs.VAR_INT, ApplyTroughConfigPayload::cooldownSeconds,
            (pos, en, r, c) -> new ApplyTroughConfigPayload(pos, en != 0, r, c));

    public static final CustomPayload.Id<TroughConfigSyncPayload> SYNC_ID =
            new CustomPayload.Id<>(Identifier.of(DiscountFeedingTroughMod.MOD_ID, "trough_config_sync"));
    public static final PacketCodec<RegistryByteBuf, TroughConfigSyncPayload> SYNC_CODEC = PacketCodec.tuple(
            BlockPos.PACKET_CODEC, TroughConfigSyncPayload::pos,
            PacketCodecs.VAR_INT, p -> p.enabled() ? 1 : 0,
            PacketCodecs.VAR_INT, TroughConfigSyncPayload::rangeBlocks,
            PacketCodecs.VAR_INT, TroughConfigSyncPayload::cooldownSeconds,
            (pos, en, r, c) -> new TroughConfigSyncPayload(pos, en != 0, r, c));

    public record HandshakePayload() implements CustomPayload {
        @Override
        public Id<? extends CustomPayload> getId() {
            return HANDSHAKE_ID;
        }
    }

    public record RequestTroughConfigPayload(BlockPos pos) implements CustomPayload {
        @Override
        public Id<? extends CustomPayload> getId() {
            return REQUEST_ID;
        }
    }

    public record ApplyTroughConfigPayload(BlockPos pos, boolean enabled, int rangeBlocks, int cooldownSeconds) implements CustomPayload {
        @Override
        public Id<? extends CustomPayload> getId() {
            return APPLY_ID;
        }
    }

    public record TroughConfigSyncPayload(BlockPos pos, boolean enabled, int rangeBlocks, int cooldownSeconds) implements CustomPayload {
        @Override
        public Id<? extends CustomPayload> getId() {
            return SYNC_ID;
        }
    }

    private TroughPayloads() {
    }
}
