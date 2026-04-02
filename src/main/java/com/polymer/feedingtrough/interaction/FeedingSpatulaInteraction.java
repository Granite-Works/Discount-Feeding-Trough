package com.polymer.feedingtrough.interaction;

import com.polymer.feedingtrough.DiscountFeedingTroughMod;
import com.polymer.feedingtrough.block.entity.FeedingTroughBlockEntity;
import com.polymer.feedingtrough.ui.TroughBedrockForm;
import com.polymer.feedingtrough.util.BedrockPlayerHelper;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Sneak + left-click: cycle which setting is active (enabled / range / cooldown / reset).
 * Right-click: change that setting (toggle, step, or apply reset). Bedrock players get a form instead.
 */
public final class FeedingSpatulaInteraction {
    private static final ConcurrentHashMap<java.util.UUID, Session> SESSIONS = new ConcurrentHashMap<>();

    private FeedingSpatulaInteraction() {
    }

    public static void removeSession(java.util.UUID playerId) {
        SESSIONS.remove(playerId);
    }

    public static void register() {
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (world.isClient() || player.isSpectator() || !player.isSneaking() || !(player instanceof ServerPlayerEntity sp)) {
                return ActionResult.PASS;
            }
            if (BedrockPlayerHelper.isBedrockPlayer(sp.getUuid())) {
                return ActionResult.PASS;
            }
            if (!holdingFeedingSpatula(player)) {
                return ActionResult.PASS;
            }
            if (!world.getBlockState(pos).getBlock().equals(DiscountFeedingTroughMod.FEEDING_TROUGH_BLOCK)) {
                return ActionResult.PASS;
            }
            if (!(world.getBlockEntity(pos) instanceof FeedingTroughBlockEntity trough)) {
                return ActionResult.PASS;
            }
            if (!canReach(sp, trough)) {
                return ActionResult.PASS;
            }
            onAttackCycleField(sp, trough);
            return ActionResult.SUCCESS;
        });
    }

    /**
     * Right-click trough with spatula: Bedrock gets a form; Java uses sneak+attack field + apply.
     *
     * @return true if handled (caller should not open inventory GUI)
     */
    public static boolean tryUseSpatulaOnTrough(ServerPlayerEntity player, FeedingTroughBlockEntity trough) {
        if (!holdingFeedingSpatula(player)) {
            return false;
        }
        if (!canReach(player, trough)) {
            return false;
        }
        if (BedrockPlayerHelper.isBedrockPlayer(player.getUuid())) {
            TroughBedrockForm.open(player, trough);
            return true;
        }
        onUseApplyValue(player, trough);
        return true;
    }

    public static boolean holdingFeedingSpatula(PlayerEntity player) {
        return player.getMainHandStack().isOf(DiscountFeedingTroughMod.FEEDING_SPATULA_ITEM)
                || player.getOffHandStack().isOf(DiscountFeedingTroughMod.FEEDING_SPATULA_ITEM);
    }

    private static boolean canReach(ServerPlayerEntity player, FeedingTroughBlockEntity trough) {
        return player.squaredDistanceTo(
                trough.getPos().getX() + 0.5,
                trough.getPos().getY() + 0.5,
                trough.getPos().getZ() + 0.5) <= 64;
    }

    private static void onAttackCycleField(ServerPlayerEntity player, FeedingTroughBlockEntity trough) {
        Session s = Session.getOrCreate(player.getUuid(), trough.getPos());
        s.field = s.field.next();
        sendStatus(player, trough, s.field);
    }

    private static void onUseApplyValue(ServerPlayerEntity player, FeedingTroughBlockEntity trough) {
        Session s = Session.getOrCreate(player.getUuid(), trough.getPos());
        switch (s.field) {
            case ENABLED -> trough.setTroughEnabled(!trough.isTroughEnabled());
            case RANGE -> {
                int next = trough.getDetectionRange() + 1;
                if (next > FeedingTroughBlockEntity.MAX_DETECTION_RANGE) {
                    next = FeedingTroughBlockEntity.MIN_DETECTION_RANGE;
                }
                trough.setDetectionRange(next);
            }
            case COOLDOWN -> {
                int next = trough.getFeedCooldownSeconds() + 20;
                if (next > FeedingTroughBlockEntity.MAX_FEED_COOLDOWN_SECONDS) {
                    next = FeedingTroughBlockEntity.MIN_FEED_COOLDOWN_SECONDS;
                }
                trough.setFeedCooldownSeconds(next);
            }
            case RESET -> trough.resetSettingsToDefaults();
        }
        sendStatus(player, trough, s.field);
    }

    private static void sendStatus(ServerPlayerEntity player, FeedingTroughBlockEntity trough, Field field) {
        Text line = switch (field) {
            case ENABLED -> Text.translatable(
                    "discount_feeding_trough.spatula.status.enabled",
                    Text.translatable(trough.isTroughEnabled() ? "discount_feeding_trough.spatula.on" : "discount_feeding_trough.spatula.off"));
            case RANGE -> Text.translatable("discount_feeding_trough.spatula.status.range", trough.getDetectionRange());
            case COOLDOWN -> Text.translatable("discount_feeding_trough.spatula.status.cooldown", trough.getFeedCooldownSeconds());
            case RESET -> Text.translatable("discount_feeding_trough.spatula.status.reset");
        };
        Text hint = Text.translatable("discount_feeding_trough.spatula.hint");
        player.sendMessage(Text.translatable("discount_feeding_trough.spatula.bar", line, hint), true);
    }

    private enum Field {
        ENABLED,
        RANGE,
        COOLDOWN,
        RESET;

        Field next() {
            return switch (this) {
                case ENABLED -> RANGE;
                case RANGE -> COOLDOWN;
                case COOLDOWN -> RESET;
                case RESET -> ENABLED;
            };
        }
    }

    private static final class Session {
        BlockPos troughPos;
        Field field = Field.ENABLED;

        Session(BlockPos troughPos) {
            this.troughPos = troughPos.toImmutable();
        }

        static Session getOrCreate(java.util.UUID uuid, BlockPos pos) {
            return SESSIONS.compute(uuid, (k, existing) -> {
                if (existing == null || !existing.troughPos.equals(pos)) {
                    return new Session(pos);
                }
                return existing;
            });
        }
    }
}
